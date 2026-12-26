package app.gentlevanguard.deck;

/** Native-only presentation. Does not write through to the desktop profile. */
final class BoardDesign {
    static final int[][] COLORS={
        {0xff0c0d1c,0xff191631,0xff332951,0xff211c3e,0xff80edff},
        {0xff061b23,0xff0c323c,0xff124957,0xff10303b,0xff73f7df},
        {0xff200e22,0xff391625,0xff672946,0xff411931,0xffffb292},
        {0xffedf3ff,0xffdce7f7,0xff536985,0xff30425b,0xff135d77}
    };
    // Position 8 is the Studio's explicit "hide" override, including in saved 2.5 styles.
    static final String[] METRICS={"","cpu","ram","battery","volume","media","app","route","","disk","rxMbps","txMbps","gpu","gpuC","otherDisk"};
    static String temperature(int value){return value>0 && value<=150 ? value+" °C" : "—";}
    static String rate(double value) {
        if(!Double.isFinite(value) || value<0) return "—";
        return String.format(java.util.Locale.ROOT,value<10?"%.2f":"%.1f",value)+" Mb/s";
    }
    static final class Trend {
        private final double[] samples=new double[30];
        private int cursor,count;
        void add(double value){
            samples[cursor]=Double.isFinite(value) && value>=0?value:Double.NaN;
            cursor=(cursor+1)%samples.length;
            count=Math.min(count+1,samples.length);
        }
        void clear(){cursor=count=0;}
        int size(){return count;}
        double at(int index){return samples[(cursor+samples.length-count+index)%samples.length];}
        double peak(){
            double top=1;
            for(int i=0;i<count;i++)if(Double.isFinite(at(i)))top=Math.max(top,at(i));
            return top;
        }
    }
    static String metric(int index) {
        return index>0 && index<METRICS.length ? METRICS[index] : "";
    }
    static String process(String raw) {
        String id=raw.trim().toLowerCase(java.util.Locale.ROOT);
        if(id.endsWith(".exe")) id=id.substring(0,id.length()-4);
        return id.matches("[\\p{L}\\p{N}_][\\p{L}\\p{N} ._+-]{0,79}") ? id : "";
    }
    int pack() { return theme*100+columns*10+motion; }
    static BoardDesign unpack(int code,BoardDesign fallback) {
        if(code<0 || code>=400) return fallback;
        BoardDesign design=new BoardDesign(code/100,(code/10)%10,code%10);
        return design.pack()==code?design:fallback;
    }
    static final class Sequence {
        private String id="";
        private long since;
        int step(String key,boolean matches,int wait,int after,long now){
            if(!matches || key.isEmpty()){id="";return 0;}
            if(!id.equals(key)){id=key;since=now;}
            long elapsed=now-since-1000L*Math.max(0,Math.min(30,wait));
            if(elapsed<0)return 0;
            return after>0 && after<=60 && elapsed>=after*1000L?2:1;
        }
        void reset(){id="";}
    }
    static int accent(String metric,int value) {
        if(value<0 || value>100) return 0xffccd5e4;
        boolean warning="battery".equals(metric) ? value<=20 :
            ("cpu".equals(metric) || "ram".equals(metric) || "disk".equals(metric)) && value>=85;
        return warning ? 0xffffb891 : 0xff78f5d7;
    }
    static final int[] PROFILES={151,40,332,230};
    static BoardDesign preset(int index) {
        switch(index) {
            case 1: return new BoardDesign(1,5,1);
            case 2: return new BoardDesign(2,3,0);
            case 3: return new BoardDesign(3,4,2);
            default: return new BoardDesign(0,0,0);
        }
    }
    final int theme, columns, motion;
    final int[] colors;
    BoardDesign(int theme,int columns,int motion) {
        this.theme=theme>=0 && theme<COLORS.length ? theme : 0;
        this.columns=columns>=3 && columns<=6 ? columns : 0;
        this.motion=motion>=0 && motion<=2 ? motion : 0;
        colors=COLORS[this.theme];
    }
    static boolean reserve(boolean[] occupied,int cols,int x,int y,int w,int h) {
        if(cols<1 || x<0 || y<0 || w<1 || h<1 || x>cols-w || y>occupied.length/cols-h) return false;
        for(int j=y;j<y+h;j++) for(int i=x;i<x+w;i++) if(occupied[j*cols+i]) return false;
        for(int j=y;j<y+h;j++) for(int i=x;i<x+w;i++) occupied[j*cols+i]=true;
        return true;
    }
    int count(int widthDp) {
        int target=columns==0 ? (widthDp>=490 ? 5 : 3) : columns;
        return Math.max(1,Math.min(target,(widthDp-16)/68));
    }
    // Preserve desktop order for new keys and ignore stale or duplicate IDs.
    static java.util.List<String> ordered(java.util.List<String> keys,String saved) {
        java.util.Set<String> remaining=new java.util.LinkedHashSet<>(keys);
        java.util.List<String> result=new java.util.ArrayList<>();
        for(String key:saved.split(",")) if(remaining.remove(key)) result.add(key);
        result.addAll(remaining);
        return result;
    }
    static boolean swap(java.util.List<String> keys,String from,String to) {
        int a=keys.indexOf(from), b=keys.indexOf(to);
        if(a<0 || b<0 || a==b) return false;
        java.util.Collections.swap(keys,a,b);
        return true;
    }
    static int span(int size,int columns) {
        return size==3 && columns>1 ? 2 : 1;
    }
    static int swipe(float x,float y,float density) {
        return Math.abs(x)>=64*density && Math.abs(x)>2*Math.abs(y) ? (x<0 ? 1 : -1) : 0;
    }
    static boolean eligible(String pc,String digest,String action) {
        return pc!=null && !pc.isEmpty() && digest!=null && digest.matches("[0-9a-f]{64}") && !"close".equals(action);
    }
    static String permission(String pc,String key) { return "tap:"+pc+":"+key; }
    static boolean trusted(String key,String digest,String expectedKey,String expectedDigest) {
        return expectedKey.equals(key) && digest!=null && digest.matches("[0-9a-f]{64}") && digest.equals(expectedDigest);
    }
}
