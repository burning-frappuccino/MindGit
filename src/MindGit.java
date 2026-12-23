import java.util.*;
import java.nio.file.*;
import com.google.gson.Gson;

public class MindGit {
    record Event(String id,String text,List<String> paths,String role){}
    record Unit(Event source,String content,String type,List<String> paths){}
    static class Node {
        final String name;
        final Node parent;
        final Map<String,Node> children=new LinkedHashMap<>();
        final List<Unit> refs=new ArrayList<>();
        Node(String name,Node parent){this.name=name;this.parent=parent;}
        void print(String indent){
            System.out.println(indent+name+" ["+refs.size()+"]");
            children.values().forEach(n->n.print(indent+"  "));
        }
    }
    final Node root;
    final Set<String> seen=new HashSet<>();
    final List<Unit> units=new ArrayList<>();
    String last="";
    MindGit(String project){root=new Node(project,null);}
    static final String[][] rules={
        {"Semantic Engine/Java","\\bjava(?!script)|核心用java"},
        {"Integration/SQLite","sqlite|轻量数据库"},
        {"Semantic Engine/注入防御","注入|prompt injection"},
        {"Integration/Token 优化","token|上下文压缩"},
        {"Semantic Engine/隐私","隐私|privacy"},
        {"Semantic Engine/性能","性能|延迟"},
        {"Integration/Codex","codex"},
        {"Integration/Claude Code","claude"},
        {"Semantic Engine/语义提取","提取器|embedding|语义提取"},
        {"Integration/桌面交互","胶囊|托盘|悬浮窗"}
    };
    static List<Unit> extract(Event e){
        if(e.id==null||e.id.isBlank()||e.text==null||(e.paths==null&&e.text.length()>16000))throw new IllegalArgumentException("事件 ID 或长度不合法");
        List<Unit> result=new ArrayList<>();
        boolean fixed=e.paths!=null;
        for(String s:fixed?new String[]{e.text}:e.text.split("[，,。；;！\\n]|同时|以及|并且|与")){
            s=s.strip();
            if(s.isEmpty()||s.matches("你好|谢谢|好的?|收到|嗯|OK|ok|再见|明白了"))continue;
            List<String> paths=new ArrayList<>();
            if(fixed)paths.addAll(e.paths);
            else if(s.contains("：")||s.contains(":")){
                String p=s.split("[:：]",-1)[0].strip();
                paths.add(p);
            }else{
                for(var r:rules)if(s.matches("(?i).*("+r[1]+").*"))paths.add(r[0]);
                if(paths.isEmpty())paths.add("待确认/"+s.substring(0,Math.min(14,s.length())));
            }
            for(String path:paths)if(path==null||path.split("/",-1).length>6||
                Arrays.stream(path.split("/",-1)).anyMatch(p->p.isBlank()||p.length()>48))
                throw new IllegalArgumentException("主题每级 1–48 字，最多 6 级");
            String type="assistant".equals(e.role)?"助手建议":s.matches(".*[?？]$")?"问题":s.matches(".*(决定|采用|用 |确定).*")?"决策":"记录";
            if(!paths.isEmpty())result.add(new Unit(e,s,type,paths.stream().distinct().toList()));
        }
        return result;
    }
    Map<String,String> apply(Event e){return apply(e,false);}
    Map<String,String> apply(Event e,boolean keepDistinctTurns){
        var changes=new LinkedHashMap<String,String>();
        if(seen.contains(e.id))return changes;
        var batch=extract(e);
        seen.add(e.id);
        for(Unit u:batch){
            boolean used=false;
            for(String path:u.paths){
                Node n=root;
                boolean fresh=false;
                for(String part:path.split("/")){
                    Node parent=n;
                    fresh=!parent.children.containsKey(part);
                    n=parent.children.computeIfAbsent(part,k->new Node(k,parent));
                }
                if(!keepDistinctTurns&&n.refs.stream().anyMatch(old->old.content.equals(u.content)&&old.type.equals(u.type)))continue;
                n.refs.add(u);
                used=true;
                changes.put(path,fresh?(n.parent==root?"Branch":"Extend"):last.equals(path)?"Enrich":"Redirect");
                last=path;
            }
            if(used)units.add(u);
        }
        return changes;
    }
    static Event[] read(Path p)throws Exception{
        return new Gson().fromJson(Files.readString(p),Event[].class);
    }
    public static void main(String[] args)throws Exception{
        var tree=new MindGit("MindGit Project");
        for(Event e:read(Path.of(args.length>0?args[0]:"sample.json")))System.out.println(tree.apply(e));
        tree.root.print("");
    }
}

