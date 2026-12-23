import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;

/** One fixed source. Never resolve links or execute anything from the Markdown. */
final class CodexMemory {
    static final String NAME="Codex Memory";
    static final Path FILE=Path.of(System.getProperty("user.home"),".codex","memories_v2","memory_summary.md");
    static final int LIMIT=2*1024*1024;
    record Snapshot(MindGit tree, Map<String,String> dates, String text){}
    static Snapshot read(Snapshot previous)throws IOException{
        byte[] data;
        try(var stream=Files.newInputStream(FILE,LinkOption.NOFOLLOW_LINKS)){
            data=stream.readNBytes(LIMIT+1);
        }
        if(data.length>LIMIT)throw new IOException("摘要超过 2 MiB");
        var text=StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(data)).toString();
        return previous!=null&&previous.text.equals(text)?previous:parse(text);
    }
    static final Pattern ENTRY=Pattern.compile("^- +(?:`?rollout_summaries/[^ ]+?\\.md`? *[—–:-] *)?(.+)$");
    static String label(String title){
        String s=title.strip().replace('/','／');
        return s.length()>48?s.substring(0,47)+"…":s;
    }
    static Snapshot parse(String text)throws IOException{
        MindGit tree=new MindGit(NAME);
        Map<String,String> dates=new LinkedHashMap<>();
        boolean active=false,found=false,fenced=false;
        String topic="",date="";
        String[] rows=text.split("\\R");
        for(int i=0;i<rows.length;i++){
            String row=rows[i];
            if(row.stripLeading().startsWith("```")||row.stripLeading().startsWith("~~~")){fenced=!fenced;continue;}
            if(fenced)continue;
            if(row.startsWith("## ")){
                active=row.substring(3).strip().replace('’','\'').equalsIgnoreCase("What's in Memory");
                found|=active;topic="";date="";continue;
            }
            if(!active)continue;
            if(row.startsWith("### ")){topic=label(row.substring(4));date="";continue;}
            if(row.startsWith("#### ")){date=label(row.substring(5));continue;}
            var match=ENTRY.matcher(row);
            if(topic.isEmpty()||!match.matches())continue;
            String content=match.group(1).replaceFirst("\\s*thread_id=.*$","").strip();
            if(content.isEmpty())continue;
            String id="memory_summary.md:"+(i+1);
            int split=content.indexOf(" — ");
            String path=topic.equals("Older Memory Topics")?"历史主题/"+(date.isEmpty()?"未分类":date):topic;
            if(split>0&&split<=32)path+="/"+label(content.substring(0,split));
            var event=new MindGit.Event(id,content,List.of(path),"summary");
            tree.apply(event);dates.put(id,(date.isEmpty()?"":date+"  ·  ")+id);
        }
        if(!found)throw new IOException("未识别 Codex 摘要格式");
        return new Snapshot(tree,dates,text);
    }
}
