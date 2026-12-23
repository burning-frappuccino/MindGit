import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

class Smoke {
    static DesktopApp a;
    static void shot(String name)throws Exception{
        var img=new BufferedImage(a.win.getWidth(),a.win.getHeight(),2);
        var g=img.createGraphics();
        g.setClip(a.win.getShape());
        a.shell.printAll(g);g.dispose();
        if(!name.equals("details")){
            if(a.win.isOpaque()||a.win.getShape()!=null||a.main.isOpaque()||a.shell.isOpaque())
                throw new AssertionError("opaque shell");
            int transparent=0,partial=0,opaque=0,dark=0;
            for(int y=0;y<img.getHeight();y++)for(int x=0;x<img.getWidth();x++){
                int argb=img.getRGB(x,y),alpha=argb>>>24;
                if(alpha==0)transparent++;
                else if(alpha==255)opaque++;
                else partial++;
                if(name.equals("pill")&&alpha>8&&((argb>>8)&255)<135)dark++;
            }
            System.out.printf("%s transparent=%d partial=%d opaque=%d dark=%d%n",name,transparent,partial,opaque,dark);
            if(partial==0||dark>0||img.getRGB(0,0)!=0||name.equals("expanded")&&transparent<img.getWidth()*img.getHeight()*.90)
                throw new AssertionError("alpha");
            var preview=new BufferedImage(img.getWidth(),img.getHeight(),1);
            var screen=preview.createGraphics();screen.setColor(new java.awt.Color(0x26292d));screen.fillRect(0,0,img.getWidth(),img.getHeight());
            screen.drawImage(img,0,0,null);screen.dispose();
            ImageIO.write(preview,"png",new File("out/"+name+"-contrast.png"));
        }
        ImageIO.write(img,"png",new File("out/"+name+".png"));
    }
    static void test(int stage)throws Exception{
        if(stage==0){a=new DesktopApp(":memory:",true);return;}
        a.win.validate();
        switch(stage){
            case 1 -> {shot("expanded");interact();a.input.setText("SQLite 开启事务");a.submit();
                if(a.tree.units.size()!=5)throw new AssertionError();a.showMode(0);}
            case 2 -> {shot("pill");a.store.add(a.name,new MindGit.Event("smoke","支持 Codex 与 Claude Code",null,"user"));a.poll();}
            case 3 -> {if(a.mode!=1||a.count!=2)throw new AssertionError();shot("growing");}
            case 4 -> {if(a.mode!=0)throw new AssertionError();a.notice(false);if(a.mode!=0)throw new AssertionError("enrich");
                a.showMode(3);}
            case 5 -> {if(a.mode!=3||a.peek.rows.size()!=3)throw new AssertionError("peek");
                if(a.peek.orbX()+a.win.getX()!=a.anchor.x||a.peek.orbY()+a.win.getY()!=a.anchor.y+27)throw new AssertionError("anchor");
                shot("peek");
                a.peek.dispatchEvent(new java.awt.event.MouseEvent(a.peek,502,0,0,a.peek.bx()+110,34,1,false,1));
                a.win.validate();
                if(a.mode!=3||!a.peek.reading.isShowing()||!a.peek.original.getText().equals(a.peek.rows.get(0).text()))throw new AssertionError("inline");
                shot("reader");
                a.peek.dispatchEvent(new java.awt.event.MouseEvent(a.peek,502,0,0,a.peek.bx()+20,30,1,false,1));
                if(a.peek.opened!=null)throw new AssertionError("back");
                System.out.println("PASS: inline source and back");
                a.notice(true);if(a.mode!=3)throw new AssertionError("interrupted");
                a.peek.dispatchEvent(new java.awt.event.MouseEvent(a.peek,502,0,0,a.peek.bx()+110,a.peek.foot()+15,1,false,1));
                if(a.mode!=2)throw new AssertionError("full tree");
                System.out.println("PASS: anchored peek, recent 3, quiet enrich, explicit full tree");
                System.out.println("PASS: expanded, input, dormant, background event, growing x2, auto collapse; tray="+(a.tray!=null));}
        }
    }
    static void interact()throws Exception{
        var g=a.graph;
        var branch=a.tree.root.children.get("Semantic Engine");
        if(a.header.isVisible()||a.bottom.isVisible())throw new AssertionError("chrome");
        a.tools(true);a.win.validate();if(!a.header.isShowing()||!a.compose.isShowing())throw new AssertionError("controls");
        a.tools(false);a.win.validate();
        double z=g.scale;
        g.zoom(1.2);if(g.scale<=z)throw new AssertionError("zoom");
        for(int id:new int[]{501,506,502}){
            int x=id==501?20:60;
            g.dispatchEvent(new java.awt.event.MouseEvent(g,id,0,0,x,30,1,false,1));
        }
        if(g.dx!=40)throw new AssertionError("pan");
        g.fit();g.toggle(branch);
        if(g.points.size()!=5)throw new AssertionError("fold");
        a.search.setText("Java");
        if(g.points.size()!=7||g.points.keySet().stream().noneMatch(g::match))throw new AssertionError("search");
        a.search.setText("");a.details(branch);a.win.validate();g.fit();shot("details");
        if(!a.drawer.isShowing())throw new AssertionError("drawer");
        a.closeDetails();a.win.validate();g.fit();
        System.out.println("PASS: zoom, pan, fold, search, details");
    }
    public static void main(String[] args)throws Exception{
        try{
            for(int i=0;i<6;i++){
                int stage=i;
                SwingUtilities.invokeAndWait(()->{try{test(stage);}catch(Exception e){throw new RuntimeException(e);}});
                Thread.sleep(i==3?3200:520);
            }
            System.exit(0);
        }catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
}




