package app.gentlevanguard.deck;

public final class BoardDesignTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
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
        String pin="1".repeat(64);
        check(BoardDesign.trusted("home",pin,"home",pin));
        check(!BoardDesign.trusted("home",pin,"other",pin));
        check(!BoardDesign.trusted("home","2".repeat(64),"home",pin));
        check(!BoardDesign.trusted("home","","home",""));
        System.out.println("Native layout, gesture and direct-action gates OK");
    }
}
