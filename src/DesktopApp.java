import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.nio.file.*;
import java.io.*;

public class DesktopApp {
    static final Color BG=c(0x101214),FG=c(0xe7ebe9),DIM=c(0xa2aca8),MINT=c(0x95cdb4),
        LINE=c(0x49534f),PANEL=c(0x1d2124),BLUE=c(0xb6bdd4);
    static int clamp(int x,int lo,int hi){return Math.max(lo,Math.min(x,hi));}
    static double clamp(double x,double lo,double hi){return Math.max(lo,Math.min(x,hi));}
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(x,hi));}
    static Color c(int rgb){return new Color(rgb);}
    static Font font(int size){return new Font("Microsoft YaHei UI",Font.PLAIN,size);}
    static void smooth(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    static void logo(Graphics2D g,int x,int y){
        smooth(g);g.setStroke(new BasicStroke(2));g.setColor(MINT);
        g.drawLine(x,y,x,y+14);g.drawArc(x-12,y-8,25,25,270,90);
        for(Point p:List.of(new Point(x,y+17),new Point(x+13,y+3))){
            g.setColor(BG);g.fillOval(p.x-3,p.y-3,6,6);g.setColor(MINT);g.drawOval(p.x-3,p.y-3,6,6);
        }
    }
    interface Task{void run()throws Exception;}
    void attempt(Task task){
        try{task.run();}catch(Exception e){JOptionPane.showMessageDialog(win,e.getMessage(),"MindGit",0);}
    }
    final JFrame win=new JFrame("MindGit");
    final JPanel main=new JPanel(new BorderLayout());
    final CardLayout cards=new CardLayout();
    final JPanel shell=new JPanel(cards);
    final Graph graph=new Graph();
    final JTextField input=field("写下新想法，按 Enter 记录…",25),search=field("搜索记忆",12);
    final JLabel info=new JLabel();
    final JPanel drawer=new JPanel(new BorderLayout(0,16)){
        protected void paintComponent(Graphics graphics){
            var g=(Graphics2D)graphics.create();smooth(g);
            g.setColor(PANEL);g.fillRoundRect(0,0,getWidth(),getHeight(),32,32);
            g.setColor(c(0x343a3d));g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,32,32);g.dispose();
        }
    };
    final JButton project=tool("folder","项目管理",this::projects);
    final JButton live=tool("live","暂停 / 恢复采集",this::pause);
    final Timer shrink=new Timer(2600,e->showMode(0));
    final Store store;
    final Map<String,String> times=new HashMap<>();
    MindGit tree;
    String name;
    boolean paused;
    int mode=2,count;
    TrayIcon tray;
    Point anchor;
    final Rectangle desktop=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
    JTextField field(String hint,int columns){
        var f=new JTextField(columns){
            protected void paintComponent(Graphics g){
                super.paintComponent(g);
                if(getText().isEmpty()){
                    g.setColor(c(0x899390));g.setFont(getFont());
                    g.drawString(hint,2,getHeight()/2+5);
                }
            }
        };
        f.setFont(font(15));f.setOpaque(false);f.setForeground(FG);f.setCaretColor(MINT);
        f.setBorder(new EmptyBorder(0,2,0,2));return f;
    }
    JButton tool(String kind,String tip,Task task){
        int width=kind.equals("live")?89:36;
        var b=new JButton(){
            protected void paintComponent(Graphics graphics){
                var g=(Graphics2D)graphics.create();smooth(g);
                boolean hover=getModel().isRollover(),down=getModel().isPressed();
                int w=getWidth(),h=getHeight(),x=w/2,y=h/2;
                if(kind.equals("live")){
                    Color color=paused?BLUE:MINT;
                    g.setColor(alpha(color,hover?41:19));g.fillRoundRect(1,2,w-2,h-4,h,h);
                    g.setColor(color);g.fillOval(paused?11:17,y-4,8,8);
                    g.setFont(face("Live",15,true));g.drawString(paused?"Paused":"Live",paused?25:34,y+5);
                }else if(kind.equals("send")){
                    g.setColor(paused?LINE:down?DIM:hover?c(0xc1f6df):MINT);g.fillOval(0,0,w,h);
                    g.setColor(BG);icon(g,kind,x,y);
                }else{
                    if(hover){g.setColor(alpha(FG,down?42:22));g.fillRoundRect(1,1,w-2,h-2,16,16);}
                    g.setColor(hover?FG:DIM);icon(g,kind,x,y);
                }
                g.dispose();
            }
        };
        b.setMaximumSize(new Dimension(width,36));b.setPreferredSize(b.getMaximumSize());
        b.setMinimumSize(b.getMaximumSize());b.setOpaque(false);b.setBorder(null);b.setFocusable(false);
        b.setToolTipText(tip);b.setCursor(Cursor.getPredefinedCursor(12));b.setRolloverEnabled(true);
        b.addActionListener(e->attempt(task));return b;
    }
    JPanel row(){var p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.X_AXIS));return p;}
    JPanel surface(int arc){
        var panel=new JPanel(){
            protected void paintComponent(Graphics graphics){
                var g=(Graphics2D)graphics.create();smooth(g);
                g.setColor(c(0x191d20));g.fillRoundRect(0,0,getWidth(),getHeight(),arc,arc);
                g.setColor(input.isFocusOwner()&&isAncestorOf(input)?alpha(MINT,116):c(0x32383b));
                g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,arc,arc);g.dispose();
            }
        };
        panel.setOpaque(false);panel.setLayout(new BoxLayout(panel,BoxLayout.X_AXIS));return panel;
    }
    Component gap(int w){return Box.createHorizontalStrut(w);}
    void closeDetails(){drawer.setVisible(false);graph.selected=null;main.revalidate();main.repaint();}
    void details(MindGit.Node n){
        graph.selected=n;drawer.removeAll();
        var units=new LinkedHashSet<MindGit.Unit>();collect(n,units);
        var title=row();var heading=new JLabel();
        heading.putClientProperty("html.disable",true);heading.setText(n.name);
        heading.setFont(face(n.name,18,true));heading.setForeground(FG);
        title.add(heading);title.add(Box.createHorizontalGlue());title.add(tool("close","关闭",this::closeDetails));
        drawer.add(title,"North");
        var body=new JTextPane();body.setEditable(false);body.setBackground(PANEL);
        body.setCaretColor(MINT);body.setMargin(new Insets(0,2,0,6));
        var doc=body.getStyledDocument();
        var newest=new ArrayList<>(tree.units);Collections.reverse(newest);
        for(var u:newest)if(units.contains(u)){
            var source=u.source();
            for(String[] part:new String[][]{{u.type()+"   ·   "+times.get(source.id())+"\n","12","95cdb4"},
                {u.content()+"\n","16","eef2f0"},{String.join("  ·  ",u.paths())+"\n\n","12","acb8c2"},
                {snapshot!=null?"":"原文  /  "+("assistant".equals(source.role())?"助手":"用户")+"\n"+source.text()+"\n\n\n","13","9fa8a6"}}){
                var style=new javax.swing.text.SimpleAttributeSet();
                javax.swing.text.StyleConstants.setFontFamily(style,"Microsoft YaHei UI");
                javax.swing.text.StyleConstants.setFontSize(style,Integer.parseInt(part[1]));
                javax.swing.text.StyleConstants.setForeground(style,c(Integer.parseInt(part[2],16)));
                try{doc.insertString(doc.getLength(),part[0],style);}catch(javax.swing.text.BadLocationException ex){throw new AssertionError(ex);}
            }
        }
        body.setCaretPosition(0);
        var pane=new JScrollPane(body);pane.setBorder(null);pane.getVerticalScrollBar().setPreferredSize(new Dimension(6,0));
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        drawer.add(pane);drawer.setVisible(true);main.revalidate();main.repaint();
    }
    void build(){
        main.setBackground(BG);main.setBorder(new EmptyBorder(17,25,21,25));
        header=row();
        JLabel brand=new JLabel("      mindgit"){
            protected void paintComponent(Graphics g){super.paintComponent(g);logo((Graphics2D)g,6,getHeight()/2-10);}
        };
        brand.setFont(face("mindgit",25,true));brand.setForeground(FG);
        header.add(brand);header.add(gap(14));header.add(project);header.add(Box.createHorizontalGlue());
        var searchbar=surface(30);searchbar.setMaximumSize(new Dimension(208,37));
        searchbar.add(tool("search","搜索  Ctrl+F",()->search.requestFocusInWindow()));searchbar.add(search);
        searchbar.add(gap(9));header.add(searchbar);header.add(gap(10));
        header.add(tool("history","全部记忆",()->details(tree.root)));header.add(gap(10));
        header.add(live);header.add(gap(12));header.add(tool("up","收起  Esc",()->showMode(0)));
        main.add(header,"North");
        drawer.setOpaque(false);drawer.setBackground(PANEL);drawer.setPreferredSize(new Dimension(292,400));
        drawer.setBorder(new EmptyBorder(16,18,12,12));drawer.setVisible(false);
        var center=new JPanel(new BorderLayout());center.setOpaque(false);center.setBorder(new EmptyBorder(12,0,10,0));
        center.add(graph);center.add(drawer,"East");main.add(center);
        bottom=new JPanel(new BorderLayout(0,14));bottom.setOpaque(false);
        var toolbar=row();var controls=surface(26);
        controls.setMaximumSize(new Dimension(116,38));controls.setBorder(new EmptyBorder(1,4,1,4));
        controls.add(tool("minus","缩小",()->graph.zoom(.84)));controls.add(tool("plus","放大",()->graph.zoom(1/.84)));
        controls.add(tool("fit","适应画布",graph::fit));toolbar.add(controls);
        info.setFont(font(13));info.setForeground(DIM);toolbar.add(Box.createHorizontalGlue());toolbar.add(info);toolbar.add(gap(5));
        bottom.add(toolbar,"North");
        compose=surface(38);compose.setBorder(new EmptyBorder(10,12,10,11));
        compose.add(tool("branch","指定分支：主题/子主题：内容",()->{
            if(readingCodex||paused)return;
            String path=graph.selected==null?"":graph.path(graph.selected);
            if(path.isEmpty())path=JOptionPane.showInputDialog(win,"输入主题路径，例如：产品/搜索");
            if(path!=null&&!path.isBlank())input.setText(path+"："+input.getText());
            input.requestFocusInWindow();
        }));
        compose.add(gap(9));compose.add(input);compose.add(gap(10));compose.add(tool("send","记录  Enter",this::submit));
        input.addFocusListener(new FocusAdapter(){
            public void focusGained(FocusEvent e){compose.repaint();}
            public void focusLost(FocusEvent e){compose.repaint();}
        });
        bottom.add(compose);main.add(bottom,"South");
        input.addActionListener(e->attempt(this::submit));
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            void update(){
                graph.query=search.getText().strip().toLowerCase();graph.find(null);
                if(graph.query.isEmpty())status();
                else info.setText("找到 "+graph.points.keySet().stream().filter(graph::match).count()+" 个相关主题");
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e){update();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){update();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){update();}
        });
        graph.setFocusable(true);tools(false);
        shell.registerKeyboardAction(e->{if(mode==3)showMode(2);tools(!toolsShown);},KeyStroke.getKeyStroke("control T"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        shell.registerKeyboardAction(e->{if(mode==3)showMode(2);tools(true);search.requestFocusInWindow();},KeyStroke.getKeyStroke("control F"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        shell.registerKeyboardAction(e->{
            if(mode==3&&peek.opened!=null)peek.readRow(null);
            else if(mode==3)showMode(0);
            else if(drawer.isVisible())closeDetails();
            else if(!search.getText().isEmpty())search.setText("");
            else showMode(0);
        },KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
    }
    ConversationFocus follow;
    record SavedTree(MindGit tree,Map<String,String> times,List<String> pending,String name){}
    final Map<Path,SavedTree> savedTrees=new HashMap<>();
    void treeMenu(JPopupMenu popup){
        if(follow==null||follow.trees.isEmpty())return;
        var menu=new JMenu("对话树 ("+follow.trees.size()+")");
        popup.add(menu);
        for(Path path:follow.trees.descendingSet()){
            boolean active=session!=null&&path.equals(session.tail.file);
            var saved=savedTrees.get(path);
            String file=path.getFileName().toString();
            String label=active?name:saved!=null?saved.name():file.substring(8,file.length()-42)+file.substring(file.length()-12,file.length()-6);
            var item=menu.add((active?"✓  ":"    ")+label);
            item.setEnabled(!active&&!paused);
            item.addActionListener(e->attempt(()->connect(path)));
        }
    }
    List<String> pendingPaths=List.of();
    void startFollowing(ConversationFocus scope)throws Exception{
        disconnect();
        follow=scope;readingCodex=true;paused=false;localProject=name;
        tree=new MindGit("等待新对话");times.clear();refresh();checkFocus();
    }
    void checkFocus()throws Exception{
        if(follow==null||paused)return;
        var path=follow.current();
        if(path==null||(session!=null&&!session.closed&&path.equals(session.tail.file)))return;
        try{connect(path);}
        catch(Exception fail){if(Files.exists(path))follow.pending=path;throw fail;}
    }
    static String conversationTitle(Path path,List<SessionFeed.Msg> history){
        String file=path.getFileName().toString();
        String suffix=file.length()>=42?" · "+file.substring(file.length()-12,file.length()-6):"";
        for(var m:history)if(m.role().equals("user")){
            String line=m.text().replaceAll("\\s+"," ").strip();
            int count=line.codePointCount(0,line.length());
            return (count<=18?line:line.substring(0,line.offsetByCodePoints(0,18))+"…")+suffix;
        }
        return "新对话"+suffix;
    }
    SessionFeed session;
    int received;
    void disconnect(){
        if(session!=null)session.close();
        session=null;received=0;pendingPaths=List.of();
        if(mode==3||mode==1)showMode(0);
        peek.rows.clear();peek.opened=null;peek.original.setText("");
        closeDetails();drawer.removeAll();lastNotice=0;
    }
    void chooseSession()throws Exception{
        var dialog=new JFileChooser(Path.of(System.getProperty("user.home"),".codex","sessions").toFile());
        dialog.setDialogTitle("只读连接一个 Codex 对话");
        dialog.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Codex JSONL","jsonl"));
        if(dialog.showOpenDialog(win)==JFileChooser.APPROVE_OPTION)connect(dialog.getSelectedFile().toPath());
    }
    void connect(Path path)throws Exception{
        if(follow!=null){
            String file=path.getFileName().toString();
            if(!follow.trees.contains(path)||!follow.belongs(path,file.substring(file.length()-42,file.length()-6)))
                throw new IOException("会话来源不匹配");
        }
        var next=new SessionFeed(path);
        if(follow!=null&&session!=null)
            savedTrees.put(session.tail.file,new SavedTree(tree,new HashMap<>(times),pendingPaths,name));
        if(!readingCodex)localProject=name;
        disconnect();
        snapshot=null;readingCodex=true;session=next;paused=false;
        name=conversationTitle(path,next.initial);tree=new MindGit(name);times.clear();
        var saved=savedTrees.remove(path);
        if(saved!=null&&!saved.tree().units.isEmpty()){
            tree=saved.tree();times.putAll(saved.times());pendingPaths=saved.pending();name=saved.name();
        }
        win.setTitle("MindGit · 实时对话");
        input.setText("");search.setText("");graph.query="";refresh();
        receive(next.initial,true);
        next.start(batch->receive(batch,false),()->{
            paused=true;refresh();System.err.println("SESSION disconnected");
        });
        System.out.printf("CONNECTED initial=%d intervalMs=250%n",tree.units.size());
    }
    void receive(List<SessionFeed.Msg> batch,boolean replay){
        var touched=new LinkedHashSet<String>();
        boolean branch=false;
        int before=tree.units.size();
        if(!replay&&before==0&&session!=null&&batch.stream().anyMatch(m->m.role().equals("user"))){
            name=conversationTitle(session.tail.file,batch);
            tree=new MindGit(name);
        }
        for(var msg:batch){
            if(tree.seen.contains(msg.id()))continue;
            if(msg.role().equals("user"))pendingPaths=SessionFeed.paths(msg.text());
            if(pendingPaths.isEmpty())continue;
            var e=new MindGit.Event(msg.id(),msg.text(),pendingPaths,msg.role());
            var changes=tree.apply(e,true);
            if(changes.isEmpty())continue;
            touched.addAll(changes.keySet());
            if(msg.role().equals("user")&&(changes.containsValue("Extend")||changes.containsValue("Branch")))branch=true;
            times.put(e.id(),(replay?"回放":"实时")+" · "+msg.time().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime().withNano(0).toString().replace('T',' '));
            if(!replay)received++;
            System.out.printf("%s role=%s changed=%d total=%d%n",replay?"REPLAY":"LIVE",msg.phase(),changes.size(),tree.units.size());
        }
        if(before==tree.units.size())return;
        graph.previous.clear();graph.previous.putAll(graph.points);
        count=touched.size();refresh();
        if(!replay){
            graph.animate(touched);notice(branch);
            if(mode==3&&peek.opened==null&&peek.hot<0){peek.open();resizeShell(356,peek.foot()+46,0);}
            System.out.printf("RENDER nodes=%d newUserBranch=%b mode=%d%n",graph.points.size(),branch,mode);
        }
    }
    CodexMemory.Snapshot snapshot;
    JPanel compose;
    String localProject;
    boolean readingCodex;
    long nextRead;
    void openCodex()throws Exception{
        if(readingCodex)return;
        var loaded=CodexMemory.read(null);
        localProject=name;
        readingCodex=true;paused=false;
        input.setText("");search.setText("");
        applySnapshot(loaded);
    }
    void applySnapshot(CodexMemory.Snapshot next){
        snapshot=next;name=CodexMemory.NAME;tree=next.tree();
        times.clear();times.putAll(next.dates());refresh();
        if(!graph.query.isEmpty())graph.find(null);
    }
    void refreshCodex()throws Exception{
        if(paused)return;
        var next=CodexMemory.read(snapshot);
        if(next==snapshot){if(info.getText().startsWith("读取失败"))status();return;}
        var changed=new LinkedHashSet<String>();
        var knownPaths=new HashSet<String>();
        for(var old:tree.units)knownPaths.addAll(old.paths());
        var prior=new HashSet<>(tree.units);
        for(var u:next.tree().units)if(!prior.contains(u))changed.addAll(u.paths());
        applySnapshot(next);count=changed.size();
        if(count>0){
            graph.animate(changed);
            notice(changed.stream().anyMatch(p->!knownPaths.contains(p)));
        }
    }
    void status(){
        info.setText(tree.root.children.size()+" 个主分支    ·    "+tree.units.size()+" 条记忆    ·    "+
            (session!=null&&session.closed?"已断开":paused?"已暂停":session!=null?"当前会话 · 实时 "+received:readingCodex?"Codex 只读":"本地存储"));
    }
    void load(String key)throws Exception{
        savedTrees.clear();follow=null;disconnect();readingCodex=false;snapshot=null;name=key;tree=new MindGit(key);times.clear();store.sync(tree,times);
        paused=store.paused(key);search.setText("");graph.query="";input.setText("");refresh();
    }
    void refresh(){
        live.setText(paused?"Ⅱ  Paused":"●  Live");live.setForeground(paused?BLUE:MINT);
        input.setEnabled(!paused&&!readingCodex);input.setVisible(!readingCodex);compose.setVisible(!readingCodex);
        status();
        graph.layoutTree();shell.repaint();
    }
    void poll()throws Exception{
        if(follow!=null)checkFocus();
        if(session!=null||follow!=null)return;
        if(readingCodex){
            if(System.currentTimeMillis()>=nextRead){nextRead=System.currentTimeMillis()+4500;refreshCodex();}
            return;
        }
        var updates=store.sync(tree,times);
        if(updates.isEmpty())return;
        graph.previous.clear();graph.previous.putAll(graph.points);count=updates.size();refresh();graph.animate(updates.keySet());if(graph.selected!=null)details(graph.selected);
        if(mode<2)notice(updates.containsValue("Branch")||updates.containsValue("Extend"));
        else info.setText("  已更新 "+count+" 个主题   ·   "+tree.units.size()+" 条记忆");
    }
    void pause()throws Exception{
        if(follow!=null&&session==null){paused=!paused;refresh();return;}
        if(session!=null){session.pause(!paused);paused=!paused;refresh();return;}
        if(readingCodex){paused=!paused;refresh();if(!paused)refreshCodex();return;}
        store.update("UPDATE projects SET paused=? WHERE name=?",paused?"0":"1",name);
        paused=store.paused(name);refresh();
    }
    void submit()throws Exception{
        String text=input.getText().strip();
        if(readingCodex||paused||text.isEmpty())return;
        int before=tree.units.size();
        store.add(name,new MindGit.Event(UUID.randomUUID().toString(),text,null,"user"));
        poll();input.setText("");
        if(before==tree.units.size())info.setText("  已忽略重复或无实质内容");
        else{search.setText("");graph.query="";var paths=tree.units.get(tree.units.size()-1).paths();graph.find(paths.get(paths.size()-1));}
        input.requestFocusInWindow();
    }
    void projects()throws Exception{
        var menu=new JPopupMenu();menu.setBackground(PANEL);menu.setBorder(new EmptyBorder(7,7,7,7));
        treeMenu(menu);
        if(follow==null&&!Boolean.getBoolean("mindgit.sandbox"))menu.add("连接 Codex 对话…").addActionListener(e->attempt(this::chooseSession));
        if(session!=null||follow!=null){
            menu.add("断开会话，返回本地项目").addActionListener(e->attempt(()->load(localProject)));
        }else if(readingCodex){
            menu.add("返回本地项目").addActionListener(e->attempt(()->load(localProject)));
            if(!paused)menu.add("刷新 Codex 摘要").addActionListener(e->attempt(this::refreshCodex));
        }else menu.add("Codex Memory   ·   只读").addActionListener(e->attempt(this::openCodex));
        menu.addSeparator();
        for(String p:store.projects())menu.add(new JMenuItem((!readingCodex&&p.equals(name)?"✓  ":"    ")+p)).addActionListener(e->attempt(()->load(p)));
        menu.addSeparator();
        menu.add("新建项目…").addActionListener(e->attempt(()->{
            String p=JOptionPane.showInputDialog(win,"项目名称（1–30 字）");
            if(p==null||p.isBlank())return;
            if(p.strip().length()>30)throw new IllegalArgumentException("项目名过长");
            store.add(p.strip());load(p.strip());
        }));
        if(!readingCodex)menu.add("清空当前项目…").addActionListener(e->attempt(()->{
            if(JOptionPane.showConfirmDialog(win,"永久清空 "+name+" 的全部事件？","清空",0)==0){
                store.update("DELETE FROM events WHERE project=?",name);load(name);
            }
        }));
        if(tray!=null)menu.add("隐藏至托盘").addActionListener(e->{showMode(0);win.setVisible(false);});
        menu.add("退出 MindGit").addActionListener(e->quit());
        for(var item:menu.getComponents())if(item instanceof JMenuItem mi){
            mi.putClientProperty("html.disable",true);mi.setFont(font(14));mi.setBackground(PANEL);mi.setForeground(FG);
            mi.setBorder(new EmptyBorder(8,14,8,20));
        }
        menu.show(project,0,project.getHeight());
    }
    void quit(){disconnect();try{store.close();}catch(Exception ignored){}win.dispose();System.exit(0);}
    void drag(Component target,boolean click){
        var listener=new MouseAdapter(){
            Point start,origin;
            public void mousePressed(MouseEvent e){start=e.getLocationOnScreen();origin=new Point(anchor);}
            public void mouseDragged(MouseEvent e){
                if(mode==2)return;
                anchor=new Point(clamp(origin.x+e.getXOnScreen()-start.x,desktop.x+27,desktop.x+desktop.width-27),clamp(origin.y+e.getYOnScreen()-start.y,desktop.y,desktop.y+desktop.height-54));
                position();
            }
            public void mouseReleased(MouseEvent e){
                if(start.distance(e.getLocationOnScreen())>4)return;
                if(SwingUtilities.isRightMouseButton(e)){
                    var pop=new JPopupMenu();
                    treeMenu(pop);
                    if(session!=null||follow!=null){
                        if(session==null||!session.closed)pop.add(paused?"恢复采集":"暂停采集").addActionListener(a->attempt(DesktopApp.this::pause));
                        pop.add("断开当前会话").addActionListener(a->attempt(()->load(localProject)));
                    }
                    pop.add("退出 MindGit").addActionListener(a->quit());pop.show(target,e.getX(),e.getY());
                }else if(click)showMode(3);
            }
        };
        target.addMouseListener(listener);target.addMouseMotionListener(listener);
    }
    void position(){
        int w=win.getWidth(),h=win.getHeight();
        int x=desktop.x,y=desktop.y;
        if(mode!=2){
            x=anchor.x-(left?w-27:27);y=anchor.y+27-h/2;
        }
        win.setLocation(clamp(x,desktop.x,desktop.x+desktop.width-w),clamp(y,desktop.y,desktop.y+desktop.height-h));
    }
    Timer morph;
    void resizeShell(int w,int h,int r){
        win.setSize(w,h);
        // Per-pixel alpha: no binary window mask or opaque matte.
        position();shell.repaint();
    }
    void showMode(int m){
        boolean morphing=mode<2&&m<2&&mode!=m&&win.isShowing();
        mode=m;shrink.stop();if(morph!=null)morph.stop();
        if(m==3||m==1)left=anchor.x>desktop.getCenterX();
        if(m==3){closeDetails();search.setText("");peek.open();}
        else if(m==0){peek.rows.clear();peek.opened=null;peek.original.setText("");}
        win.setFocusableWindowState(m>=2);
        cards.show(shell,m==2?"main":m==3?"peek":"pill");
        int w=m==3?356:m==2?desktop.width:m==1?252:54;
        int h=m==3?peek.foot()+46:m==2?desktop.height:m==1?76:54;
        if(morphing){
            int fromW=win.getWidth(),fromH=win.getHeight();
            long t0=System.nanoTime();
            morph=new Timer(15,e->{
                double t=Math.min(1,(System.nanoTime()-t0)/245e6);
                double ease=t*t*(3-2*t);
                int height=(int)Math.round(fromH+ease*(h-fromH));
                resizeShell((int)Math.round(fromW+ease*(w-fromW)),height,height);
                if(t>=1)((Timer)e.getSource()).stop();
            });
            morph.start();
        }else resizeShell(w,h,m==2?52:h);
        win.setVisible(true);
        if(m==1)shrink.restart();
        if(m==3){win.toFront();win.requestFocus();peek.requestFocusInWindow();}
        if(m==2){win.toFront();tools(false);win.validate();graph.contain(graph.points);graph.requestFocusInWindow();}
    }
    // Keep the small light pinned while the preview opens towards free space.
    final Peek peek=new Peek();
    boolean left;
    long lastNotice;
    void notice(boolean newBranch){
        if(mode>=2||!win.isVisible()||paused||!newBranch)return;
        long now=System.currentTimeMillis();
        if(now-lastNotice<12000)return;
        lastNotice=now;showMode(1);
    }
    class Peek extends JPanel{
        record Row(String title,String text,String author,Color color){}
        final JTextArea original=new JTextArea();
        final JScrollPane reading=new JScrollPane(original);
        Row opened;
        void readRow(Row row){
            opened=row;hot=-1;
            if(row!=null){
                original.setText(row.text);original.setCaretPosition(0);
                reading.setBounds(bx()+15,53,236,134);
            }
            reading.setVisible(row!=null);
            resizeShell(356,foot()+46,0);
            revalidate();repaint();
        }
        void drawReading(Graphics2D g,int end){
            var r=opened;
            int y=orbY();
            g.setColor(alpha(r.color,165));g.setStroke(new BasicStroke(1.8f,1,1));
            g.draw(new CubicCurve2D.Double(orbX(),y,orbX()+(left?-35:35),y,end+(left?35:-35),105,end,105));
            plate(g,bx(),9,266,190,true);
            g.setColor(r.color);g.fillOval(end-4,101,9,9);
            g.setStroke(new BasicStroke(1.7f,1,1));line(g,bx()+25,24,bx()+19,30,bx()+25,36);
            g.setFont(font(14));g.drawString(ellipsis(g,r.title,153),bx()+37,35);
            g.setColor(DIM);g.setFont(font(12));g.drawString(r.author,bx()+207,34);
            g.setColor(alpha(MINT,50));line(g,bx()+16,45,bx()+250,45);
        }

        final List<Row> rows=new ArrayList<>();
        int hot=-1;
        long started;
        final Timer enter=new Timer(16,e->{
            repaint();if(System.nanoTime()-started>245000000L)((Timer)e.getSource()).stop();
        });
        Peek(){
            setOpaque(false);setFocusable(true);setCursor(Cursor.getPredefinedCursor(12));
            setLayout(null);original.setEditable(false);original.setLineWrap(true);original.setWrapStyleWord(true);
            original.setFont(font(14));original.setForeground(FG);original.setOpaque(false);original.setBorder(null);
            reading.setOpaque(false);reading.getViewport().setOpaque(false);reading.setBorder(null);
            reading.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            reading.getVerticalScrollBar().setPreferredSize(new Dimension(4,0));
            reading.setVisible(false);add(reading);
            var listener=new MouseAdapter(){
                public void mouseMoved(MouseEvent e){hot=target(e.getPoint());repaint();}
                public void mouseExited(MouseEvent e){hot=-1;repaint();}
                public void mouseReleased(MouseEvent e){
                    int i=target(e.getPoint());
                    if(i==4){showMode(0);return;}
                    if(i==5){attempt(DesktopApp.this::pause);repaint();return;}
                    if(i<0)return;
                    if(i==6){readRow(null);return;}
                    if(i<rows.size()){readRow(rows.get(i));return;}
                    showMode(2);graph.fit();
                    if(tree.units.isEmpty()&&!readingCodex){tools(true);input.requestFocusInWindow();}
                }
            };
            addMouseListener(listener);addMouseMotionListener(listener);
        }
        void open(){
            opened=null;reading.setVisible(false);rows.clear();hot=-1;
            var seen=new HashSet<String>();
            for(int i=tree.units.size()-1;i>=0&&rows.size()<3;i--){
                var u=tree.units.get(i);
                if(!seen.add(u.source().id()))continue;
                var node=tree.root;
                for(String part:u.paths().get(0).split("/"))node=node.children.get(part);
                String title=node.name;
                if(u.paths().size()>1)title+="  +"+(u.paths().size()-1);
                String text=u.source().text();
                if(title.equals(text.strip())&&node.parent!=tree.root)title=node.parent.name;
                var branch=node;while(branch.parent!=tree.root)branch=branch.parent;
                int index=new ArrayList<>(tree.root.children.values()).indexOf(branch);
                String author=switch(String.valueOf(u.source().role())){
                    case "assistant" -> "助手"; case "summary" -> "摘要";case "user" -> "你";default -> "示例";
                };
                rows.add(new Row(title,text,author,graph.colors[index%graph.colors.length]));
            }            started=System.nanoTime();enter.restart();
        }
        int orbX(){return left?getWidth()-27:27;}
        int orbY(){return clamp(anchor.y+27-win.getY(),26,getHeight()-26);}
        int bx(){return left?6:84;}
        int by(int i){return 9+i*66;}
        int foot(){return by(opened!=null?3:rows.size())+1;}
        int target(Point p){
            if(p.distance(orbX(),orbY())<=25)return 4;
            if(opened!=null&&p.y<foot())return 6;
            for(int i=0;i<rows.size();i++)if(new Rectangle(bx()-8,by(i),274,58).contains(p))return i;
            if(new Rectangle(bx(),foot(),266,37).contains(p))return p.x-bx()<45?5:3;
            return -1;
        }
        String ellipsis(Graphics2D g,String str,int max){
            var fm=g.getFontMetrics();
            if(fm.stringWidth(str)<=max)return str;
            int k=Math.min(60,str.length());
            while(k>0&&fm.stringWidth(str.substring(0,k)+"…")>max)k--;
            return str.substring(0,k)+"…";
        }
        void plate(Graphics2D g,int x,int y,int width,int height,boolean active){
            var shape=new RoundRectangle2D.Float(x,y,width,height,29,29);
            g.setPaint(new GradientPaint(x,y,new Color(38,56,54,active?246:224),x+width,y+height,new Color(24,32,36,active?247:211)));
            g.fill(shape);g.setColor(alpha(MINT,active?150:52));g.setStroke(new BasicStroke(1f));g.draw(shape);
        }
        protected void paintComponent(Graphics graphics){
            var g=(Graphics2D)graphics.create();smooth(g);
            double t=Math.min(1,(System.nanoTime()-started)/240000000.0);
            float k=(float)(1-Math.pow(1-t,3));int x=orbX(),y=orbY(),dir=left?-1:1;
            var branches=(Graphics2D)g.create();
            branches.setComposite(AlphaComposite.SrcOver.derive(k));branches.translate((k-1)*dir*18,0);
            int end=left?bx()+266:bx();
            if(opened!=null)drawReading(branches,end);
            else{
            branches.setStroke(new BasicStroke(1.7f,1,1));
            for(int i=0;i<rows.size();i++){
                var row=rows.get(i);int cy=by(i)+29;
                branches.setColor(alpha(row.color,hot==i?245:165));
                branches.draw(new CubicCurve2D.Double(x,y,x+dir*34,y,end-dir*39,cy,end,cy));
            }
            for(int i=0;i<rows.size();i++){
                var row=rows.get(i);int top=by(i);
                plate(branches,bx(),top,266,58,hot==i);
                branches.setColor(row.color);branches.fillOval(end-4,top+25,9,9);
                branches.setFont(face(row.title,15,true));branches.drawString(ellipsis(branches,row.title,172),bx()+18,top+23);
                branches.setFont(font(12));branches.setColor(DIM);branches.drawString(row.author,bx()+216,top+22);
                branches.setFont(font(13));branches.setColor(c(0xd8e2df));branches.drawString(ellipsis(branches,row.text.replaceAll("\\s+"," "),230),bx()+18,top+43);
            }
            }
            int fy=foot();
            plate(branches,bx(),fy,38,36,hot==5);branches.setColor(paused?BLUE:MINT);
            if(paused)branches.fillPolygon(new int[]{bx()+15,bx()+15,bx()+25},new int[]{fy+11,fy+25,fy+18},3);
            else for(int dx:new int[]{15,21})branches.fillRoundRect(bx()+dx,fy+12,3,12,2,2);
            plate(branches,bx()+46,fy,220,36,hot==3);
            branches.setFont(font(13));branches.setColor(FG);
            branches.drawString(session!=null&&session.closed?"已断开 · 查看记忆树":paused?"已暂停 · 查看记忆树":session!=null?"实时  ·  查看记忆树  ("+tree.units.size()+")":follow!=null?"等待本项目对话":rows.isEmpty()?"添加第一条记忆":"查看记忆树  ·  "+tree.units.size()+" 条记忆",bx()+61,fy+23);
            icon(branches,"fit",bx()+244,fy+18);branches.dispose();
            drawLight(g,x,y);g.dispose();
        }
    }

    void drawLight(Graphics2D g,int x,int cy){
            Color light=paused?c(0xb1bde0):c(0x6ef5b3);
            g.setPaint(new RadialGradientPaint(x,cy,26,new float[]{0,.28f,.54f,.8f,1},
                new Color[]{alpha(light,154),alpha(light,91),alpha(light,37),alpha(light,10),alpha(light,0)}));
            g.fillOval(x-26,cy-26,52,52);
            g.setColor(alpha(light,42));g.fillOval(x-12,cy-12,24,24);
            if(paused){g.setColor(light);g.fillRoundRect(x-5,cy-6,4,12,3,3);g.fillRoundRect(x+1,cy-6,4,12,3,3);}
            else{
                g.setPaint(new GradientPaint(x,cy-7,c(0xbaffdc),x,cy+7,c(0x42d896)));
                g.fill(new Ellipse2D.Float(x-7.5f,cy-7.5f,15,15));
            }
    }
    class Pill extends JPanel {
        Pill(){setOpaque(false);setCursor(Cursor.getPredefinedCursor(12));drag(this,true);}
        protected void paintComponent(Graphics graphics){
            var g=(Graphics2D)graphics.create();smooth(g);
            int h=getHeight(),w=getWidth(),cy=h/2;
            float t=clamp((w-54)/198f,0f,1f);
            int x=left?w-27:27;
            Color light=paused?c(0xb1bde0):c(0x6ef5b3);
            if(t>0){
                g.setColor(new Color(26,46,42,(int)(155*t)));
                g.fill(new RoundRectangle2D.Float(4,5,w-8,h-10,h-10,h-10));
                g.setComposite(AlphaComposite.SrcOver.derive(t));
                g.setColor(FG);g.setFont(face("Memory",17,true));g.drawString("Memory growing",left?25:55,cy-1);
                g.setColor(c(0xc4e1d5));g.setFont(font(13));g.drawString("更新了 "+count+" 个主题",left?25:55,cy+18);
                g.setComposite(AlphaComposite.SrcOver);
            }
            drawLight(g,x,cy);
            g.dispose();
        }
    }
    JPanel header,bottom;
    boolean toolsShown;
    void tools(boolean on){
        toolsShown=on;header.setVisible(on);bottom.setVisible(on);
        main.revalidate();main.repaint();
        if(!on)graph.requestFocusInWindow();
    }
    static Color alpha(Color c,int a){return new Color(c.getRed(),c.getGreen(),c.getBlue(),a);}
    static Font face(String text,int size,boolean heavy){
        return new Font(text.chars().allMatch(ch->ch<128)?(heavy?"Segoe UI Semibold":"Segoe UI"):"Microsoft YaHei UI",Font.PLAIN,size);
    }
    static void line(Graphics2D g,int... xy){
        Path2D p=new Path2D.Double();p.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);
        g.draw(p);
    }
    static void icon(Graphics2D g,String type,int x,int y){
        g=(Graphics2D)g.create();smooth(g);g.translate(x,y);
        g.setStroke(new BasicStroke(1.65f,1,1));
        switch(type){
            case "folder" -> line(g,-9,6,-9,-6,-3,-6,0,-3,9,-3,9,6,-9,6);
            case "search" -> {g.drawOval(-8,-8,12,12);line(g,3,3,8,8);}
            case "history" -> {g.drawArc(-8,-8,16,16,150,325);line(g,-9,-8,-9,-3,-4,-3);line(g,0,-4,0,0,4,2);}
            case "up" -> line(g,-7,3,0,-4,7,3);
            case "close" -> {line(g,-5,-5,5,5);line(g,-5,5,5,-5);}
            case "plus","minus" -> {line(g,-6,0,6,0);if(type.equals("plus"))line(g,0,-6,0,6);}
            case "fit" -> {for(int i=0;i<4;i++){line(g,-7,-3,-7,-7,-3,-7);g.rotate(Math.PI/2);}}
            case "send" -> {g.setStroke(new BasicStroke(2f,1,1));line(g,0,8,0,-7);line(g,-7,0,0,-7,7,0);}
            case "pen" -> {line(g,-8,8,-7,3,4,-8,8,-4,-3,7,-8,8);line(g,1,-5,5,-1);}
            case "branch" -> {line(g,-6,-7,-6,3);g.drawOval(-9,3,6,6);g.drawOval(3,-9,6,6);g.drawArc(-12,-12,18,18,270,90);}
        }
        g.dispose();
    }
    class Graph extends JPanel {
        record Spot(double x,double y,int level,int span,Color tint){}
        final Map<MindGit.Node,Spot> points=new LinkedHashMap<>(),previous=new HashMap<>();
        final Map<MindGit.Node,Rectangle2D> hits=new LinkedHashMap<>();
        final Set<MindGit.Node> folded=new HashSet<>();
        final Map<MindGit.Node,Integer> sizes=new HashMap<>();
        final Color[] colors={c(0x9ED5BD),c(0xB4BFE5),c(0xE3BA90),c(0xB5D3DE)};
        MindGit.Node over,selected,root;
        Point start;
        boolean moved;
        String query="";
        double scale=1,dx,dy;
        int levels,span;
        boolean manual;
        long born;
        Set<String> fresh=Set.of();
        final Timer animation=new Timer(16,e->{
            repaint();if(System.nanoTime()-born>1_200_000_000L)((Timer)e.getSource()).stop();
        });
        Graph(){
            setOpaque(false);
            var mouse=new MouseAdapter(){
                public void mousePressed(MouseEvent e){start=e.getPoint();moved=false;}
                public void mouseDragged(MouseEvent e){
                    if(start==null||(!moved&&start.distance(e.getPoint())<4))return;
                    moved=true;manual=true;
                    dx+=e.getX()-start.x;dy+=e.getY()-start.y;
                    start=e.getPoint();over=null;contain(points);
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));repaint();
                }
                public void mouseReleased(MouseEvent e){
                    setCursor(Cursor.getDefaultCursor());if(moved||start==null||start.distance(e.getPoint())>4)return;
                    if(SwingUtilities.isRightMouseButton(e)){tools(!toolsShown);return;}
                    var n=hit(e.getPoint());
                    if(n==null){closeDetails();return;}
                    var p=points.get(n);
                    if(n==root&&Math.abs(e.getY()-sy(p))<=18*scale){showMode(0);return;}
                    if(!n.children.isEmpty()&&(SwingUtilities.isRightMouseButton(e)||e.getY()<sy(p)+16*scale&&e.getY()>sy(p)-16*scale)){
                        toggle(n);
                    }else details(n);
                }
                public void mouseMoved(MouseEvent e){
                    var n=hit(e.getPoint());if(n==over)return;
                    over=n;setCursor(Cursor.getPredefinedCursor(n==null?0:12));repaint();
                }
                public void mouseExited(MouseEvent e){over=null;repaint();}
                public void mouseWheelMoved(MouseWheelEvent e){zoom(Math.pow(1.12,-e.getPreciseWheelRotation()),e.getX(),e.getY());}
            };
            addMouseListener(mouse);addMouseMotionListener(mouse);addMouseWheelListener(mouse);
            addComponentListener(new ComponentAdapter(){public void componentResized(ComponentEvent e){if(!manual)fit();else contain(points);}});
        }
        MindGit.Node hit(Point p){
            for(var e:hits.entrySet())if(e.getValue().contains(p))return e.getKey();
            return null;
        }
        void toggle(MindGit.Node n){
            if(!folded.remove(n))folded.add(n);
            previous.clear();previous.putAll(points);manual=false;layoutTree();animate(Set.of());
        }
        void animate(Set<String> paths){fresh=new HashSet<>(paths);born=System.nanoTime();animation.restart();}
        int measure(MindGit.Node n,int d){
            levels=Math.max(levels,d);
            int w=0;
            if(!folded.contains(n))for(var child:n.children.values())w+=measure(child,d+1);
            w=Math.max(w,1);sizes.put(n,w);return w;
        }
        void place(MindGit.Node n,int left,int d,Color tint){
            int w=sizes.get(n);
            points.put(n,new Spot((left+w/2.0-span/2.0)*PITCH,d*158,d,w,tint));
            if(folded.contains(n))return;
            int i=0;
            for(var child:n.children.values()){
                place(child,left,d+1,d==0?colors[i++%colors.length]:tint);left+=sizes.get(child);
            }
        }
        void layoutTree(){
            if(root!=tree.root){root=tree.root;previous.clear();fresh=Set.of();folded.clear();selected=null;manual=false;closeDetails();}
            points.clear();hits.clear();sizes.clear();levels=0;over=null;
            span=measure(root,0);place(root,0,0,FG);
            if(!manual)fit();else contain(points);repaint();
        }
        // The work area is the transparent surface. The rendered tree, not its
        // origin, must fit inside it. Include the label, halo and hit target.
        static final int PITCH=164;
        static final double GUTTER=10;
        int labelLimit(MindGit.Node n,Spot p){
            return n==root?Math.max(320,p.span*PITCH-18):p.span*PITCH-18;
        }
        record Extent(double x,double y){}
        Extent extent(Map<MindGit.Node,Spot> layout){
            double x=64,y=82;
            for(var e:layout.entrySet()){
                var n=e.getKey();var p=e.getValue();
                double half=83;
                if(n==root||p.span>1){
                    var fm=getFontMetrics(face(n.name,n==root?29:p.level==1?21:17,n==root||p.level==1));
                    half=Math.max(half,Math.min(fm.stringWidth(n.name),labelLimit(n,p))*.5+16);
                }
                x=Math.max(x,Math.abs(p.x)+half);
                y=Math.max(y,Math.abs(p.y-levels*79+2)+(n==root?80:60));
            }
            return new Extent(x,y);
        }
        double maxScale(Extent e){
            return Math.min(2.6,Math.min(Math.max(1,getWidth()/2.0-GUTTER)/e.x,Math.max(1,getHeight()/2.0-GUTTER)/e.y));
        }
        void contain(Map<MindGit.Node,Spot> layout){
            if(getWidth()<32||getHeight()<32||layout.isEmpty())return;
            var bounds=extent(layout);
            scale=Math.min(scale,maxScale(bounds));
            double rangeX=Math.max(0,getWidth()/2.0-GUTTER-bounds.x*scale);
            double rangeY=Math.max(0,getHeight()/2.0-GUTTER-bounds.y*scale);
            dx=clamp(dx,-rangeX,rangeX);dy=clamp(dy,-rangeY,rangeY);
        }
        void fit(){
            manual=false;dx=dy=0;
            if(getWidth()<32||getHeight()<32)return;
            var b=extent(points);
            scale=Math.min(1.08,Math.min(getWidth()*.37/b.x,getHeight()*.38/b.y));
            contain(points);repaint();
        }
        double sx(Spot p){return getWidth()/2.0+dx+p.x*scale;}
        double sy(Spot p){return getHeight()/2.0+dy+(p.y-levels*79+2)*scale;}
        void zoom(double factor,double x,double y){
            manual=true;double cap=maxScale(extent(points));double next=clamp(scale*factor,Math.min(.22,cap*.65),cap);
            dx+=(x-getWidth()/2.0-dx)*(1-next/scale);dy+=(y-getHeight()/2.0-dy)*(1-next/scale);
            scale=next;contain(points);repaint();
        }
        void zoom(double f){zoom(f,getWidth()/2.0,getHeight()/2.0);}
        boolean match(MindGit.Node n){
            return !query.isEmpty()&&(n.name.toLowerCase().contains(query)||n.refs.stream().anyMatch(u->u.content().toLowerCase().contains(query)));
        }
        String path(MindGit.Node n){return n==root?"":n.parent==root?n.name:path(n.parent)+"/"+n.name;}
        void find(String target){
            if(!folded.isEmpty()&&(!query.isEmpty()||target!=null)){folded.clear();layoutTree();}
            repaint();
            for(var e:points.entrySet())if(target==null?match(e.getKey()):target.equals(path(e.getKey()))){
                var p=e.getValue();
                if(scale<.65||sx(p)<86||sx(p)>getWidth()-86||sy(p)<56||sy(p)>getHeight()-56){
                    manual=true;scale=Math.min(1,maxScale(extent(points)));dx=-p.x*scale;dy=(levels*79-p.y-2)*scale;contain(points);
                }
                return;
            }
        }
        void edge(Graphics2D g,Spot a,Spot b,boolean active){
            double x=a.x,y=a.y+(a.level==0?10:52),ex=b.x,ey=b.y-8;
            double mid=(y+ey)*.5,r=Math.min(26,Math.abs(ex-x)/2),dir=Math.signum(ex-x);
            var curve=new Path2D.Double();curve.moveTo(x,y);curve.lineTo(x,mid-r);
            curve.quadTo(x,mid,x+dir*r,mid);curve.lineTo(ex-dir*r,mid);
            curve.quadTo(ex,mid,ex,mid+r);curve.lineTo(ex,ey);
            g.setStroke(new BasicStroke(active?2.65f:2.15f,1,1));
            g.setPaint(new GradientPaint(0,(float)y,active?a.tint:alpha(a.tint,155),0,(float)ey,alpha(b.tint,active?248:187)));
            g.draw(curve);
        }
        protected void paintComponent(Graphics graphics){
            if(root==null)return;
            var g=(Graphics2D)graphics.create();smooth(g);
            int w=getWidth(),h=getHeight();

            double age=Math.min(1,(System.nanoTime()-born)/1.15e9);
            var lit=new HashSet<MindGit.Node>();
            for(var n:points.keySet())if(n==over||n==selected||match(n)||(age<1&&fresh.contains(path(n))))
                for(var a=n;a!=null;a=a.parent)lit.add(a);
            var frame=points;
            if(age<.4&&!previous.isEmpty()){
                frame=new LinkedHashMap<>();
                double t=1-Math.pow(1-age/.4,3);
                for(var n:points.keySet()){
                    var to=points.get(n);
                    var from=previous.getOrDefault(n,previous.getOrDefault(n.parent,to));
                    frame.put(n,new Spot(from.x+(to.x-from.x)*t,from.y+(to.y-from.y)*t,to.level,to.span,to.tint));
                }
            }
            // Fold/growth animation can temporarily be wider than its destination.
            contain(points);
            double targetZoom=scale,targetX=dx,targetY=dy;
            if(frame!=points)contain(frame);
            g.translate(w/2.0+dx,h/2.0+dy);g.scale(scale,scale);g.translate(0,-levels*79+2);
            for(var n:frame.keySet())if(n!=root)edge(g,frame.get(n.parent),frame.get(n),lit.contains(n));
            hits.clear();
            for(var entry:frame.entrySet()){
                var n=entry.getKey();var p=entry.getValue();var ink=p.tint;
                boolean hot=n==over||n==selected||match(n),fold=folded.contains(n);
                var pen=(Graphics2D)g.create();pen.translate(p.x,p.y);
                int r=n==root?13:p.level==1?10:7;
                if(hot||n==root||p.level==1){
                    int radius=hot?54:38;
                    pen.setPaint(new RadialGradientPaint(0,0,radius,new float[]{0,1},new Color[]{alpha(ink,hot?65:33),alpha(ink,0)}));
                    pen.fillOval(-radius,-radius,radius*2,radius*2);
                }
                if(age<1&&fresh.contains(path(n))){
                    int wave=(int)(12+34*age);pen.setColor(alpha(ink,(int)(230*(1-age))));pen.drawOval(-wave,-wave,2*wave,2*wave);
                }
                pen.setStroke(new BasicStroke(1.2f));pen.setColor(alpha(ink,hot?185:68));
                pen.drawOval(-r-5,-r-5,2*r+10,2*r+10);
                pen.setColor(ink);pen.fillOval(-r,-r,2*r,2*r);
                if(fold||over==n&&(n==root||!n.children.isEmpty())){
                    pen.setColor(BG);line(pen,-4,0,4,0);if(fold)line(pen,0,-4,0,4);
                }
                String label=n.name;
                pen.setFont(face(label,n==root?29:p.level==1?21:17,n==root||p.level==1));
                var fm=pen.getFontMetrics();int limit=labelLimit(n,p);
                while(label.length()>1&&fm.stringWidth(label)>limit)label=label.substring(0,label.length()-2)+"…";
                int tw=fm.stringWidth(label),base=n==root?-39:40;
                pen.setColor(new Color(9,25,21,110));
                pen.drawString(label,-tw/2,base+1);
                pen.setColor(hot?ink:n==root?FG:p.level==1?c(0xe0f3eb):c(0xd4e6df));
                pen.drawString(label,-tw/2,base);
                if(n==root&&root.children.isEmpty()){
                    pen.setFont(font(15));pen.setColor(DIM);String tip=session!=null?"等待当前对话的新消息":"右键打开工具栏，输入第一条记忆";
                    pen.drawString(tip,-pen.getFontMetrics().stringWidth(tip)/2,62);
                }
                int width=Math.max(60,tw+18);
                hits.put(n,new Rectangle2D.Double(sx(p)-width*scale/2,sy(p)+(n==root?-70:-18)*scale,width*scale,(n==root?89:70)*scale));
                pen.dispose();
            }
            scale=targetZoom;dx=targetX;dy=targetY;
            g.dispose();
        }
    }
    void collect(MindGit.Node n,Set<MindGit.Unit> result){
        result.addAll(n.refs);n.children.values().forEach(child->collect(child,result));
    }
    void installTray(){
        if(!SystemTray.isSupported())return;
        var icon=new BufferedImage(32,32,2);var g=icon.createGraphics();
        g.setColor(BG);g.fillOval(0,0,32,32);logo(g,9,6);g.dispose();
        var menu=new PopupMenu();
        var open=new MenuItem("Open MindGit");menu.add(open);open.addActionListener(e->showMode(2));
        var exit=new MenuItem("Exit");menu.add(exit);exit.addActionListener(e->quit());
        tray=new TrayIcon(icon,"MindGit",menu);tray.setImageAutoSize(true);
        tray.addActionListener(e->showMode(2));
        try{SystemTray.getSystemTray().add(tray);}catch(Exception ex){tray=null;}
    }
    DesktopApp(String file,boolean demo)throws Exception{
        store=new Store(file);
        if(store.projects().isEmpty()){
            if(demo)store.add("MindGit Project",MindGit.read(Path.of("sample.json"))[0]);
            else store.add("MindGit Project");
        }
        anchor=new Point(desktop.x+desktop.width-58,desktop.y+desktop.height/3);
        win.setUndecorated(true);
        win.setBackground(new Color(0,0,0,0));
        win.getRootPane().setOpaque(false);win.getLayeredPane().setOpaque(false);
        shell.setOpaque(false);main.setOpaque(false);
        win.setAlwaysOnTop(true);win.setContentPane(shell);
        win.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){showMode(0);}});
        shell.add(peek,"peek");
        win.addWindowFocusListener(new WindowAdapter(){public void windowLostFocus(WindowEvent event){if(mode==3)showMode(0);}});
        shell.add(main,"main");shell.add(new Pill(),"pill");
        build();
        load(store.projects().get(0));if(!Boolean.getBoolean("mindgit.sandbox"))installTray();showMode(Boolean.getBoolean("mindgit.sandbox")?2:0);
        new Timer(1100,e->{try{poll();}catch(Exception ex){info.setText("读取失败："+ex.getMessage());}}).start();
    }
    static java.nio.channels.FileLock lock;
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            try{
                lock=new RandomAccessFile("mindgit.lock","rw").getChannel().tryLock();
                if(lock==null){JOptionPane.showMessageDialog(null,"MindGit 正在运行，请查看胶囊或系统托盘。");return;}
                boolean auto=args.length==1&&args[0].equals("--follow");
                var app=new DesktopApp(auto?":memory:":"mindgit.db",!auto);
                if(auto){
                    String base=System.getenv("CODEX_HOME");
                    Path home=base==null?Path.of(System.getProperty("user.home"),".codex"):Path.of(base);
                    app.startFollowing(new ConversationFocus(Path.of("."),home.resolve("sessions")));
                }
                if(args.length==2&&args[0].equals("--session"))app.connect(Path.of(args[1]));
            }catch(Exception e){JOptionPane.showMessageDialog(null,e.toString(),"MindGit",0);System.exit(1);}
        });
    }
}
















