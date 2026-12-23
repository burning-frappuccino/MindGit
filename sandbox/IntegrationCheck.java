import javax.swing.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.Gson;
public class IntegrationCheck {
    static DesktopApp app;
    static Path fixture;
    static String msg(String id,String role,String phase,String text){
        var payload=Map.of("type","message","id",id,"role",role,"phase",phase,
            "content",List.of(Map.of("type",role.equals("user")?"input_text":"output_text","text",text)));
        return new Gson().toJson(Map.of("timestamp","2026-12-23T00:00:00Z","type","response_item","payload",payload))+"\n";
    }
    static void ready(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        System.out.println("PASS "+label);
    }
    static void append(String text)throws Exception{Files.writeString(fixture,text,StandardOpenOption.APPEND);}
    static void step(int step)throws Exception{
        switch(step){
            case 0 -> {
                fixture=Files.createTempFile("mindgit-test-",".jsonl");
                append(msg("0","user","","开始整合")+msg("1","assistant","commentary","ignore")+msg("2","system","","ignore"));
                app=new DesktopApp(":memory:",false);app.showMode(0);app.connect(fixture);
                ready(app.tree.units.size()==1&&app.mode==0,"replay without assistant commentary or system messages");
                String entry=msg("3","user","","改进隐私和检索");
                append(entry.substring(0,entry.length()-1));
            }
            case 1 -> {
                ready(app.tree.units.size()==1,"partial line deferred");
                append("\n"+msg("3","user","","改进隐私和检索"));
            }
            case 2 -> {
                ready(app.mode==1&&app.tree.units.size()==2&&app.count==2,"one live message, two branches, duplicate ID ignored");
                app.showMode(3);
                ready(app.peek.rows.size()==2,"newest entry in anchored preview");
                app.pause();append(msg("4","user","","这条不应被采集"));
            }
            case 3 -> {
                ready(app.tree.units.size()==2,"pause");
                app.pause();app.showMode(0);app.lastNotice=0;
                append(msg("5","user","","检索加入排序")+msg("6","assistant","final_answer","加入自动生长"));
            }
            case 4 -> {
                ready(app.tree.units.size()==4&&!app.tree.seen.contains("4")&&app.mode==0,"resume skips paused message; enrichment and final answer quiet");
                ready(app.received==3,"live count");
                var old=app.session;app.load(app.localProject);
                ready(old.closed&&app.tree.units.isEmpty()&&app.store.projects().size()==1,"disconnect, no local DB import");
                Files.delete(fixture);
            }
        }
    }
    public static void main(String[] args){
        try{
            for(int i=0;i<=4;i++){
                int step=i;
                SwingUtilities.invokeAndWait(()->{try{step(step);}catch(Exception ex){throw new RuntimeException(ex);}});
                Thread.sleep(700);
            }
            System.exit(0);
        }catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
}
