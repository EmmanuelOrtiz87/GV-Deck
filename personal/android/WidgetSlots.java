package app.gentlevanguard.deck;

// One digit per position. Invalid or incomplete assignments never dispatch.
final class WidgetSlots {
    static boolean valid(String slots, int count) {
        return (count == 1 || count == 2) && slots != null && slots.length() == count
            && slots.matches("[1-6]+") && (count == 1 || slots.charAt(0) != slots.charAt(1));
    }
}
