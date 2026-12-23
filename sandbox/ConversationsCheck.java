import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import com.google.gson.Gson;

public class ConversationsCheck {
    static final Gson json=new Gson();
    static void ok(boolean value,String label){
        if(!value)throw new AssertionError(label);System.out.println("PASS "+label);
    }
    static String msg(int id,String text){return IntegrationCheck.msg(""+id,"user","",text);}
    static String metadata(String id,Path root){
        return json.toJson(Map.of("type","session_meta","payload",Map.of("id",id,"cwd",root.toString())))+"\n";
    }
    static void choose(ConversationFocus scope,Path f,String id)throws Exception{
        Files.writeString(scope.signal,json.toJson(new ConversationFocus.Signal(id,f.toString(),scope.workspace.toString(),UUID.randomUUID().toString())));
    }
    static void run()throws Exception{
        var home=Files.createTempDirectory("convo");
        Files.createDirectory(home.resolve(".mindgit"));
        var sessions=Files.createDirectory(home.resolve("sessions"));
        var scope=new ConversationFocus(home,sessions);
        String a=UUID.randomUUID().toString(),b=UUID.randomUUID().toString();
        Path first=sessions.resolve("rollout-2025-"+a+".jsonl"),second=sessions.resolve("rollout-2026-"+b+".jsonl");
        var log=new StringBuilder(metadata(a,home));
        log.append(msg(1,"SQLite 数据库"));
        log.append(IntegrationCheck.msg("reply","assistant","final_answer","例如可以讨论 Java、隐私、胶囊与延迟"));
        log.append(IntegrationCheck.msg("ignored","assistant","commentary","should not appear"));
        log.append("{\"type\":\"other\",\"data\":\"").append("x".repeat(1500000)).append("\"}\n");
        for(int i=2;i<=22;i++)log.append(msg(i,"SQLite 第"+i+"次更新"));
        Files.writeString(first,log);
        Files.writeString(second,metadata(b,home));
        var app=new DesktopApp(":memory:",false);
        app.startFollowing(scope);
        choose(scope,first,a);app.poll();
        var old=app.session;
        var original=app.tree;
        ok(app.tree.units.size()==23&&app.tree.root.children.size()==1&&app.tree.root.children.get("工程").children.size()==1,"A: first through last, over 1 MiB, 23 messages, no example branches");
        app.showMode(3);app.peek.readRow(app.peek.rows.get(0));
        choose(scope,second,b);app.poll();
        ok(old.closed&&app.tree.units.isEmpty()&&app.tree.root.children.isEmpty()&&app.peek.rows.isEmpty()&&app.peek.original.getText().isEmpty(),"B starts empty, previous preview and subscription cleared");
        Files.writeString(second,msg(1,"# Files mentioned by the user:\nexample.png\n## My request:\n胶囊"),StandardOpenOption.APPEND);
        app.receive(app.session.tail.read(),false);
        ok(app.tree.units.size()==1&&app.tree.units.get(0).content().equals("胶囊")&&app.tree.root.children.containsKey("桌面"),"same event ID in B, attachment envelope stripped");
        Files.writeString(first,msg(23,"SQLite 最终选型"),StandardOpenOption.APPEND);
        app.poll();
        ok(app.tree.units.size()==1,"background A cannot change B");
        choose(scope,first,a);app.poll();
        ok(app.tree.units.size()==24&&!app.tree.root.children.containsKey("桌面"),"return to A recovers only A");
        ok(app.tree==original,"same retained tree instance");
        Path day=Files.createDirectories(sessions.resolve(java.time.LocalDate.now().toString().replace('-','/')));
        String c=UUID.randomUUID().toString();
        Path third=day.resolve("rollout-2099-"+c+".jsonl");
        Files.writeString(third,metadata(c,sessions));
        app.poll();
        ok(app.tree==original,"other workspace ignored");
        String d=UUID.randomUUID().toString();
        Path fourth=day.resolve("rollout-2099-"+d+".jsonl");
        Files.writeString(fourth,metadata(d,home)+msg(1,"新窗口"));
        app.poll();
        ok(app.session.tail.file.equals(fourth)&&app.tree.units.size()==1&&scope.trees.size()==3,"new chat without hook");
        var popup=new JPopupMenu();app.treeMenu(popup);
        ok(((JMenu)popup.getComponent(0)).getItemCount()==3,"tree menu");
        app.connect(first);app.poll();
        ok(app.tree==original,"manual return sticks");
        var restarted=new ConversationFocus(home,sessions);
        ok(restarted.current().equals(fourth)&&restarted.trees.size()==3,"restart ignores stale hook");
        choose(scope,second,a);boolean rejected=false;
        try{app.poll();}catch(java.io.IOException ex){rejected=true;}
        ok(rejected&&app.tree.units.size()==24,"wrong session id rejected");
        app.disconnect();app.win.dispose();app.store.close();
    }
    public static void main(String[] args){
        try{SwingUtilities.invokeAndWait(()->{try{run();}catch(Exception e){throw new RuntimeException(e);}});System.exit(0);}
        catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
}
