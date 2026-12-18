package app.gentlevanguard.deck;

public final class WidgetSlotsTest {
    public static void main(String[] args) {
        for(int a=0;a<=7;a++) {
            check(WidgetSlots.valid(""+a,1) == (a>=1 && a<=6));
            for(int b=0;b<=7;b++)
                check(WidgetSlots.valid(""+a+b,2) == (a>=1 && a<=6 && b>=1 && b<=6 && a!=b));
        }
        for(String broken : new String[]{null, "", "1", "123", "a2", "-1", " 1"})
            check(!WidgetSlots.valid(broken,2));
        check(!WidgetSlots.valid("12",1));
        check(!WidgetSlots.valid("123",3));
        System.out.println("Widget slots OK");
    }
    private static void check(boolean condition) {
        if(!condition) throw new AssertionError("Invalid compact widget mapping");
    }
}
