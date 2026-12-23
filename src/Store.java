import java.sql.*;
import java.util.*;
import java.nio.file.*;
import com.google.gson.Gson;

class Store implements AutoCloseable {
    final Connection db;
    final Gson gson=new Gson();
    Store(String file)throws SQLException{
        db=DriverManager.getConnection("jdbc:sqlite:"+file);
        try(var s=db.createStatement()){
            s.execute("PRAGMA busy_timeout=3000");
            s.execute("CREATE TABLE IF NOT EXISTS projects(name TEXT PRIMARY KEY, paused INTEGER DEFAULT 0)");
            s.execute("CREATE TABLE IF NOT EXISTS events(project TEXT,id TEXT,payload TEXT,created TEXT DEFAULT (datetime('now','localtime')),PRIMARY KEY(project,id))");
        }
    }
    int update(String sql,String... args)throws SQLException{
        try(var q=db.prepareStatement(sql)){
            for(int i=0;i<args.length;i++)q.setString(i+1,args[i]);
            return q.executeUpdate();
        }
    }
    List<String> projects()throws SQLException{
        var names=new ArrayList<String>();
        try(var s=db.createStatement();var r=s.executeQuery("SELECT name FROM projects ORDER BY rowid")){
            while(r.next())names.add(r.getString(1));
        }
        return names;
    }
    boolean paused(String project)throws SQLException{
        try(var s=db.prepareStatement("SELECT paused FROM projects WHERE name=?")){
            s.setString(1,project);
            try(var r=s.executeQuery()){return !r.next()||r.getBoolean(1);}
        }
    }
    int add(String project,MindGit.Event... events)throws SQLException{
        db.setAutoCommit(false);
        try{
            update("INSERT OR IGNORE INTO projects(name) VALUES(?)",project);
            int count=0;
            if(!paused(project))for(var e:events){
                if(MindGit.extract(e).isEmpty())continue;
                count+=update("INSERT OR IGNORE INTO events(project,id,payload) VALUES(?,?,?)",project,e.id(),gson.toJson(e));
            }
            db.commit();return count;
        }catch(Exception ex){db.rollback();throw ex;}
        finally{db.setAutoCommit(true);}
    }
    Map<String,String> sync(MindGit tree,Map<String,String> times)throws SQLException{
        var changes=new LinkedHashMap<String,String>();
        try(var q=db.prepareStatement("SELECT id,payload,created FROM events WHERE project=? ORDER BY rowid")){
            q.setString(1,tree.root.name);
            try(var r=q.executeQuery()){
                while(r.next())if(!tree.seen.contains(r.getString(1))){
                    changes.putAll(tree.apply(gson.fromJson(r.getString(2),MindGit.Event.class)));
                    times.put(r.getString(1),r.getString(3));
                }
            }
        }
        return changes;
    }
    public void close()throws SQLException{db.close();}
    public static void main(String[] args)throws Exception{
        try(var s=new Store("mindgit.db")){
            System.out.println("Inserted: "+s.add(args[0],MindGit.read(Path.of(args[1]))));
        }
    }
}
