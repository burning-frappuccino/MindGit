import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.List;

class EdgeCheck {
    static DesktopApp a;
    static int failures;
    static void drag(int dx,int dy){
        var g=a.graph;
        int i=0;
        for(int id:new int[]{501,506,502}){
            int x=g.getWidth()/2+(i==0?0:dx),y=g.getHeight()/2+(i==0?0:dy);
            g.dispatchEvent(new MouseEvent(g,id,0,0,x,y,1,false,1));i++;
        }
    }
    static void frame(String label){
        a.win.validate();
        var g=a.graph;
        BufferedImage img=new BufferedImage(g.getWidth(),g.getHeight(),2);
        var pen=img.createGraphics();g.paint(pen);pen.dispose();
        int outside=0,ink=0;
        for(var r:g.hits.values())if(!g.getVisibleRect().contains(r))outside++;
        int w=img.getWidth(),h=img.getHeight();
        for(int i=0;i<w;i++)if((img.getRGB(i,0)|img.getRGB(i,h-1))!=0)ink++;
        for(int i=0;i<h;i++)if((img.getRGB(0,i)|img.getRGB(w-1,i))!=0)ink++;
        if(ink>0||outside>0||g.hits.size()!=g.points.size())failures++;
        System.out.printf("%s nodes=%d outside=%d clippedPixels=%d scale=%.2f offset=%.0f,%.0f%n",label,g.hits.size(),outside,ink,g.scale,g.dx,g.dy);
    }
    static void run()throws Exception{
        a=new DesktopApp(":memory:",false);a.win.validate();
        var g=a.graph;
        for(int i=0;i<8;i++)a.tree.apply(new MindGit.Event("e"+i,"example"+i,List.of("group"+(i/2)+"/test"+i),"user"));
        a.refresh();g.fit();
        System.out.printf("desktop=%dx%d window=%dx%d%n",a.desktop.width,a.desktop.height,a.win.getWidth(),a.win.getHeight());
        frame("initial");drag(-360,-90);frame("left360");
        for(int x:new int[]{-1,1})for(int y:new int[]{-1,1}){
            g.fit();drag(x*4000,y*4000);frame("corner("+x+","+y+")");
        }
        g.zoom(8,0,0);frame("zoom");
        a.tools(true);a.win.validate();frame("tools");
        a.details(a.tree.root);a.win.validate();frame("details");
        a.closeDetails();a.tools(false);a.win.validate();g.fit();drag(2000,2000);
        for(int i=8;i<28;i++)a.tree.apply(new MindGit.Event("e"+i,"new"+i,List.of("新增分支/子主题/新记忆"+i),"user"));
        a.refresh();frame("growth");
        g.find("新增分支/子主题/新记忆27");frame("locate");
        g.toggle(a.tree.root.children.get("新增分支"));frame("fold");
        g.born=0;frame("fold end");if(g.scale<.65)failures++;
        a.showMode(0);a.showMode(2);a.win.validate();frame("reopen");
        System.out.println("FAILURES="+failures);
    }
    public static void main(String[] args){
        try{
            SwingUtilities.invokeAndWait(()->{try{run();}catch(Exception e){throw new RuntimeException(e);}});
            System.exit(failures==0?0:1);
        }catch(Throwable t){t.printStackTrace();System.exit(2);}
    }
}

