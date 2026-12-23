import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.platform.launcher.core.*;
import org.junit.platform.launcher.listeners.*;
import static org.junit.platform.engine.discovery.DiscoverySelectors.*;

public class GrowthTest {
    MindGit a=new MindGit("A");
    MindGit.Event[] samples;
    GrowthTest()throws Exception{samples=MindGit.read(Path.of("sample.json"));}
    @Test void multi(){
        assertEquals(4,a.apply(samples[0]).size());
        assertTrue(a.apply(samples[0]).isEmpty());
        assertEquals(4,a.units.size());
        assertTrue(a.apply(new MindGit.Event("x","谢谢",null,null)).isEmpty());
    }
    @Test void shared(){
        a.apply(samples[1]);
        var m=a.root.children.get("Semantic Engine").children;
        assertSame(m.get("隐私").refs.getFirst(),m.get("性能").refs.getFirst());
        assertEquals(1,a.units.size());
    }
    @Test void redirect(){
        a.apply(samples[0]);
        assertEquals("Redirect",a.apply(samples[2]).get("Integration/SQLite"));
        assertEquals(2,a.root.children.get("Integration").children.size());
        assertEquals(4,new MindGit("B").apply(samples[0]).size());
    }
    @Test void acyclic(){
        a.apply(new MindGit.Event("a","测试",List.of("A/B/A"),null));
        var n=a.root;
        for(String k:List.of("A","B","A")){
            assertSame(n,n.children.get(k).parent); n=n.children.get(k);
            assertNotSame(a.root,n);
        }
        assertNull(a.root.parent);
    }
    public static void main(String[] args){
        var l=new SummaryGeneratingListener();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request().selectors(selectPackage("")).build(),l);
        var s=l.getSummary();var w=new java.io.PrintWriter(System.out,true);
        s.printTo(w);s.printFailuresTo(w);
        if(s.getTestsSucceededCount()<4||s.getTotalFailureCount()>0)System.exit(1);
    }
}
