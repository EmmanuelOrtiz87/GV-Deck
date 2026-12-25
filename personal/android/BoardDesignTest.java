package app.gentlevanguard.deck;

public final class BoardDesignTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        for(int code:BoardDesign.PROFILES) check(BoardDesign.unpack(code,null).pack()==code);
        String sha="a".repeat(64);
        check(BoardDesign.eligible("pc",sha,"maximize"));
        check(!BoardDesign.eligible("pc",sha,"close"));
        check(!BoardDesign.eligible("",sha,""));
        check(!BoardDesign.eligible("pc","bad",""));
        check(!BoardDesign.permission("pc","b").equals(BoardDesign.permission("other","b")));
        int accepted=0;
        for(int code=-1;code<=400;code++) if(BoardDesign.unpack(code,null)!=null) accepted++;
        check(accepted==60);
        boolean[] grid=new boolean[15];
        for(int i:new int[]{1,2,3,5,6,7,8,11,12,13})
            check(BoardDesign.reserve(grid,5,i%5,i/5,1,1));
        for(int i:new int[]{0,4,9,10,14}) check(!grid[i]);
        check(!BoardDesign.reserve(grid,5,0,0,2,1) && !grid[0]);
        check(BoardDesign.reserve(grid,5,4,0,1,3));
        check(!BoardDesign.reserve(grid,5,5,1,1,1));
        check(!BoardDesign.reserve(grid,5,Integer.MAX_VALUE,0,1,1));
        BoardDesign auto=new BoardDesign(0,0,0);
        check(auto.count(720)==5 && auto.count(360)==3);
        BoardDesign dense=new BoardDesign(2,6,1);
        check(dense.count(720)==6 && dense.count(360)==5);
        check(new BoardDesign(-1,90,10).columns==0);
        check(BoardDesign.swipe(-140,0,2)==1 && BoardDesign.swipe(140,-15,2)==-1);
        check(BoardDesign.swipe(120,0,2)==0 && BoardDesign.swipe(140,80,2)==0);
        java.util.List<String> initial=java.util.Arrays.asList("A","B","C","D");
        java.util.List<String> order=BoardDesign.ordered(initial,"C,B,Z,C");
        check(order.equals(java.util.Arrays.asList("C","B","A","D")));
        check(!BoardDesign.swap(order,"Z","B") && !BoardDesign.swap(order,"C","C"));
        check(BoardDesign.swap(order,"C","A") && order.equals(initial));
        check(BoardDesign.ordered(initial,"").equals(initial));
        check(BoardDesign.span(3,1)==1 && BoardDesign.span(3,4)==2 && BoardDesign.span(2,4)==1);
        check(BoardDesign.metric(-1).isEmpty() && BoardDesign.metric(8).isEmpty());
        check(BoardDesign.metric(7).equals("route"));
        check(BoardDesign.metric(9).equals("disk") && BoardDesign.metric(10).equals("rxMbps"));
        check(BoardDesign.metric(11).equals("txMbps") && BoardDesign.metric(12).equals("gpu"));
        check(BoardDesign.metric(13).equals("gpuC") && BoardDesign.metric(14).equals("otherDisk"));
        check(BoardDesign.metric(15).isEmpty() && BoardDesign.temperature(0).equals("—"));
        check(BoardDesign.temperature(65).equals("65 °C"));
        check(BoardDesign.rate(0).equals("0.00 Mb/s") && BoardDesign.rate(Double.NaN).equals("—"));
        BoardDesign.Trend trend=new BoardDesign.Trend();
        for(int n=0;n<34;n++)trend.add(n);
        trend.add(-1);
        check(trend.size()==30 && trend.at(0)==5 && trend.peak()==33 && Double.isNaN(trend.at(29)));
        trend.clear();
        check(trend.size()==0 && trend.peak()==1);
        BoardDesign.Sequence seq=new BoardDesign.Sequence();
        check(seq.step("editor",true,3,5,0)==0);
        check(seq.step("editor",true,3,5,3000)==1);
        check(seq.step("editor",true,3,5,8000)==2);
        check(seq.step("editor",false,3,5,8200)==0);
        check(seq.step("editor",true,3,5,8900)==0);
        check(seq.step("other",true,0,0,9000)==1);
        check(BoardDesign.metric(3).equals("battery"));
        check(BoardDesign.accent("ram",85)!=BoardDesign.accent("ram",84));
        check(BoardDesign.accent("battery",20)!=BoardDesign.accent("battery",21));
        check(BoardDesign.accent("volume",100)==BoardDesign.accent("volume",0));
        check(BoardDesign.accent("cpu",-1)==BoardDesign.accent("cpu",101));
        for(int i=0;i<4;i++) check(BoardDesign.preset(i).theme==i);
        check(BoardDesign.preset(3).motion==2 && BoardDesign.preset(1).count(720)==5);
        check(BoardDesign.process(" Code.EXE ").equals("code"));
        check(BoardDesign.process("C:/code.exe").isEmpty() && BoardDesign.process("*").isEmpty());
        check(BoardDesign.unpack(dense.pack(),auto).pack()==dense.pack());
        check(BoardDesign.unpack(-1,auto)==auto && BoardDesign.unpack(199,auto)==auto);
        String pin="1".repeat(64);
        check(BoardDesign.trusted("home",pin,"home",pin));
        check(!BoardDesign.trusted("home",pin,"other",pin));
        check(!BoardDesign.trusted("home","2".repeat(64),"home",pin));
        check(!BoardDesign.trusted("home","","home",""));
        System.out.println("Native layout, gesture and direct-action gates OK");
    }
}
