import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.nio.file.*;

class StoreTest {
    @Test void restart(@org.junit.jupiter.api.io.TempDir Path dir)throws Exception{
        String file=dir.resolve("demo.db").toString();
        var events=MindGit.read(Path.of("sample.json"));
        try(var s=new Store(file)){
            assertEquals(3,s.add("A",events));
            assertEquals(0,s.add("A",events));
            assertThrows(IllegalArgumentException.class,()->s.add("B",events[0],new MindGit.Event(null,"bad",null,null)));
            assertEquals(List.of("A"),s.projects());
            s.update("UPDATE projects SET paused=1 WHERE name=?","A");
            assertEquals(0,s.add("A",new MindGit.Event("extra","Codex",null,null)));
        }
        try(var s=new Store(file)){
            var a=new MindGit("A");
            s.sync(a,new HashMap<>());
            assertEquals(6,a.units.size());
            assertTrue(s.sync(new MindGit("B"),new HashMap<>()).isEmpty());
            assertTrue(s.paused("A"));
        }
    }
}
