package app.gentlevanguard.deck;

/** Native-only presentation. Does not write through to the desktop profile. */
final class BoardDesign {
    static final int[][] COLORS={
        {0xff0c0d1c,0xff191631,0xff332951,0xff211c3e,0xff80edff},
        {0xff061b23,0xff0c323c,0xff124957,0xff10303b,0xff73f7df},
        {0xff200e22,0xff391625,0xff672946,0xff411931,0xffffb292},
        {0xffedf3ff,0xffdce7f7,0xff536985,0xff30425b,0xff135d77}
    };
    final int theme, columns, motion;
    final int[] colors;
    BoardDesign(int theme,int columns,int motion) {
        this.theme=theme>=0 && theme<COLORS.length ? theme : 0;
        this.columns=columns>=3 && columns<=6 ? columns : 0;
        this.motion=motion>=0 && motion<=2 ? motion : 0;
        colors=COLORS[this.theme];
    }
    int count(int widthDp) {
        int target=columns==0 ? (widthDp>=490 ? 5 : 3) : columns;
        return Math.max(1,Math.min(target,(widthDp-16)/68));
    }
    static int swipe(float x,float y,float density) {
        return Math.abs(x)>=64*density && Math.abs(x)>2*Math.abs(y) ? (x<0 ? 1 : -1) : 0;
    }
    static boolean trusted(String key,String digest,String expectedKey,String expectedDigest) {
        return expectedKey.equals(key) && digest!=null && digest.matches("[0-9a-f]{64}") && digest.equals(expectedDigest);
    }
}
