import com.google.gson.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;

/** Read one explicitly selected Codex transcript. No recursive scan or writes. */
final class SessionFeed implements AutoCloseable {
    static final int MAX=32*1024*1024;
    static final class Tail {
        final Path file;
        long cursor;
        boolean drop;
        int oversized;
        ByteArrayOutputStream line=new ByteArrayOutputStream();
        Tail(Path f)throws Exception {
            file=f;cursor=0;
        }
        synchronized void skip()throws IOException{
            try(var ch=FileChannel.open(file,StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS)){
                cursor=ch.size();line.reset();drop=false;
                if(cursor>0){
                    var last=ByteBuffer.allocate(1);ch.position(cursor-1);
                    drop=ch.read(last)!=1||last.get(0)!=10;
                }
            }
        }
        synchronized List<Msg> read()throws IOException{
            var out=new ArrayList<Msg>();
            try(var ch=FileChannel.open(file,StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS)){
                if(ch.size()<cursor)throw new IOException("truncated");
                if(ch.size()==cursor)return out;
                ch.position(cursor);
                var buffer=ByteBuffer.allocate(32768);
                for(int k=0;k<16;k++){
                    buffer.clear();int count=ch.read(buffer);if(count<=0)break;
                    cursor+=count;
                    for(int i=0;i<count;i++){
                        byte b=buffer.get(i);
                        if(b==10){
                            if(!drop){
                                Msg msg=parse(line.toString(StandardCharsets.UTF_8));
                                if(msg!=null)out.add(msg);
                            }
                            drop=false;
                            if(line.size()>262144)line=new ByteArrayOutputStream();else line.reset();
                        }else if(!drop){
                            if(line.size()>=MAX){drop=true;oversized++;line=new ByteArrayOutputStream();}else line.write(b);
                        }
                    }
                }
            }
            return out;
        }
    }
    record Msg(String id,String role,String phase,String text,Instant time){}
    static String str(JsonObject o,String k){return o.has(k)&&o.get(k).isJsonPrimitive()?o.get(k).getAsString():"";}
    static Msg parse(String line){
        try{
            if(!line.contains("\"response_item\"")||!line.contains("\"message\""))return null;
            var o=JsonParser.parseString(line).getAsJsonObject();
            if(!str(o,"type").equals("response_item"))return null;
            var p=o.getAsJsonObject("payload");
            if(!str(p,"type").equals("message"))return null;
            String role=str(p,"role"),phase=str(p,"phase");
            boolean user=role.equals("user");
            if(!user&&!(role.equals("assistant")&&phase.equals("final_answer")))return null;
            StringJoiner join=new StringJoiner("\n");
            for(var item:p.getAsJsonArray("content")){
                var part=item.getAsJsonObject();
                if(str(part,"type").equals(user?"input_text":"output_text"))join.add(str(part,"text"));
            }
            String text=join.toString().strip();
            if(user){
                int marker=text.indexOf("## My request:");
                if(marker>=0&&(text.startsWith("# Files mentioned")||text.startsWith("# AGENTS.md")||text.startsWith("# Context from my IDE")))
                    text=text.substring(marker+14).strip();
                if(text.startsWith("<environment_context>")||text.startsWith("# AGENTS.md instructions")||
                   text.startsWith("<turn_aborted>")||text.startsWith("<permissions instructions>")||
                   text.startsWith("<send_user_message_question_reply>"))return null;
            }
            if(text.isBlank())return null;
            String id=str(p,"id");if(id.isBlank())id=str(o,"timestamp")+role;
            return new Msg(id,role,user?"user":phase,text,Instant.parse(str(o,"timestamp")));
        }catch(RuntimeException invalid){return null;}
    }
    static final String[][] tags={
        {"记忆/会话隔离","独立|隔离|串台|干净的树"},{"工程/功能整合","整合|集成|联调"},{"采集/沙箱","sandbox|沙箱"},{"采集/实时对话","实时|捕获|监听|对话|聊天"},
        {"记忆/自动生长","生长|分支|记忆树"},{"记忆/去重","去重|幂等|重复"},
        {"记忆/检索","搜索|检索|查找"},{"记忆/来源","追溯|原文|来源"},
        {"桌面/胶囊","胶囊|收起|展开"},{"桌面/暂停","暂停|恢复"},
        {"采集/延迟","延迟|毫秒|耗时"},{"采集/隐私","隐私|脱敏|敏感"},
        {"桌面/交互体验","浮窗|打扰|毛边|半透明|体验|效果|slide dive|skydive"},{"桌面/画布","缩放|画布|拖拽"},{"工程/SQLite","sqlite"},{"工程/Java","java"}
    };
    static List<String> paths(String text){
        Set<String> paths=new LinkedHashSet<>();
        for(var rule:tags)if(java.util.regex.Pattern.compile(rule[1],2).matcher(text).find())paths.add(rule[0]);
        for(var rule:MindGit.rules)if(paths.isEmpty()&&java.util.regex.Pattern.compile(rule[1],2).matcher(text).find())paths.add(rule[0]);
        if(paths.isEmpty()){
            String name=text.replace('/','／').replaceAll("\\s+"," ").strip();
            paths.add("待确认/"+name.substring(0,Math.min(12,name.length())));
        }
        return List.copyOf(paths);
    }
    final Tail tail;
    final List<Msg> initial;
    final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(task->{
        Thread t=new Thread(task,"mindgit-session");t.setDaemon(true);return t;
    });
    volatile long epoch;
    volatile boolean closed;
    SessionFeed(Path file)throws Exception{
        if(!file.getFileName().toString().endsWith(".jsonl")||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))
            throw new IOException("请指定会话 JSONL 文件");
        tail=new Tail(file);
        // Replay just this file, including earlier turns separated by long tool output.
        long until=Files.size(file);
        var history=new ArrayList<Msg>();
        while(tail.cursor<until){
            long before=tail.cursor;
            history.addAll(tail.read());
            if(tail.cursor==before)break;
        }
        initial=List.copyOf(history);
    }
    void start(java.util.function.Consumer<List<Msg>> receive,Runnable error){
        worker.scheduleWithFixedDelay(()->{
            long ticket=epoch;
            if(closed||ticket%2!=0)return;
            try{
                var batch=tail.read();
                if(!batch.isEmpty())SwingUtilities.invokeLater(()->{
                    if(!closed&&ticket==epoch)receive.accept(batch);
                });
            }catch(Exception ex){
                SwingUtilities.invokeLater(()->{
                    if(!closed&&ticket==epoch){close();error.run();}
                });
            }
        },250,250,TimeUnit.MILLISECONDS);
    }
    void pause(boolean paused)throws IOException{
        if(closed)throw new IOException("连接已关闭");
        if(paused==(epoch%2==1))return;
        if(!paused)tail.skip();
        epoch++;
    }
    public void close(){closed=true;worker.shutdownNow();}
}


