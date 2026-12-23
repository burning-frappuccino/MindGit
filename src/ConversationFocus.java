import java.io.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;

/** Index only session headers for this workspace. */
final class ConversationFocus {
    record Signal(String session_id,String transcript_path,String cwd,String nonce){}
    final Path signal,workspace,sessions;
    String last="";
    ConversationFocus(Path workspace,Path sessions)throws IOException{
        this.workspace=workspace.toRealPath();
        this.sessions=sessions.toRealPath();
        signal=this.workspace.resolve(".mindgit/active.local");
    }
    final NavigableSet<Path> trees=new TreeSet<>(Comparator.comparing((Path p)->p.getFileName().toString()).thenComparing(Path::toString));
    final Set<Path> checked=new HashSet<>();
    boolean started;
    Path pending;
    boolean belongs(Path file,String id)throws IOException{
        if(!file.startsWith(sessions)||!file.toRealPath().equals(file))return false;
        try(var input=Files.newBufferedReader(file)){
            String line=input.readLine();
            if(line==null)throw new EOFException();
            var record=JsonParser.parseString(line).getAsJsonObject();
            var meta=record.getAsJsonObject("payload");
            return "session_meta".equals(SessionFeed.str(record,"type"))&&meta!=null&&
                id.equals(SessionFeed.str(meta,"id"))&&!meta.has("parent_session_id")&&
                !(meta.has("source")&&meta.get("source").isJsonObject()&&meta.getAsJsonObject("source").has("subagent"))&&
                workspace.equals(Path.of(SessionFeed.str(meta,"cwd")).toAbsolutePath().normalize());
        }
    }
    void discover(Path dir,int depth)throws IOException{
        if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))return;
        try(var paths=Files.find(dir,depth,(p,a)->a.isRegularFile()&&a.size()>0&&
                !checked.contains(p)&&p.getFileName().toString().matches("rollout-.*[a-fA-F0-9-]{36}\\.jsonl"))){
            paths.forEach(p->{
                String n=p.getFileName().toString();
                try{
                    if(belongs(p,n.substring(n.length()-42,n.length()-6))&&trees.add(p)
                        &&(pending==null||trees.comparator().compare(p,pending)>0))pending=p;
                    checked.add(p);
                }catch(IOException|RuntimeException incomplete){ /* retry incomplete headers */ }
            });
        }
    }
    Path current()throws IOException{
        if(!started)discover(sessions,4);
        else{
            discover(sessions,1);
            var today=java.time.LocalDate.now();
            for(var date:List.of(today,today.minusDays(1)))
                discover(sessions.resolve(date.toString().replace('-','/')),1);
        }
        Path selected=null;
        try{
            if(started||pending==null)selected=marker();
            else if(Files.isRegularFile(signal,LinkOption.NOFOLLOW_LINKS)&&Files.size(signal)<=8192)
                last=Files.readString(signal);
        }catch(IOException|RuntimeException bad){
            if(pending==null)throw bad;
        }
        started=true;
        if(selected!=null){trees.add(selected);pending=selected;}
        Path result=pending;
        pending=null;
        return result;
    }
    Path marker()throws IOException{
        if(!Files.isRegularFile(signal,LinkOption.NOFOLLOW_LINKS))return null;
        if(Files.size(signal)>8192)throw new IOException("无效的会话标记");
        String json=Files.readString(signal);
        if(last.equals(json))return null;
        Signal s=new Gson().fromJson(json,Signal.class);
        if(s==null||s.session_id==null||s.cwd==null||s.transcript_path==null||
           !s.session_id.matches("[a-fA-F0-9-]{36}")||!Path.of(s.cwd).toRealPath().equals(workspace))
            throw new IOException("会话标记不属于本项目");
        Path f=Path.of(s.transcript_path).toRealPath();
        if(!f.startsWith(sessions)||!f.getFileName().toString().endsWith("-"+s.session_id+".jsonl"))
            throw new IOException("会话路径不匹配");
        if(!belongs(f,s.session_id))throw new IOException("会话来源不匹配");
        last=json;
        return f;
    }
}
