package app.gentlevanguard.deck;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.GradientDrawable;

// Private activity entered only through an immutable launcher PendingIntent.
// Resolve the signed shortcut against the current authenticated catalog once.
public final class WidgetPress extends Activity {
    private static long last;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private BoardTransport transport;
    private int slot;
    private boolean sent, done;

    private static String item(Context c,int id,int n) {
        return c.getResources().getStringArray(id)[n-1];
    }
    static boolean allowed(Context c,int n) {
        if(n<1 || n>6 || !PcSession.linked(c)) return false;
        SharedPreferences p = c.getSharedPreferences("deck",0);
        return !p.getBoolean("custom"+n,false) && item(c,R.array.digests,n).matches("[0-9a-f]{64}")
            && item(c,R.array.keys,n).equals(p.getString("key"+n,null))
            && item(c,R.array.labels,n).equals(p.getString("label"+n,null))
            && item(c,R.array.titles,n).equals(p.getString("title"+n,null));
    }
    private boolean unlocked() {
        return !getSystemService(KeyguardManager.class).isKeyguardLocked()
            && getSystemService(PowerManager.class).isInteractive();
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        slot = getIntent().getIntExtra("slot",0);
        long now = SystemClock.elapsedRealtime();
        if(state!=null || !unlocked() || !allowed(this,slot) || now-last<900) { finish(); return; }
        last=now;
        String origin=PcSession.origin(this);
        if(origin.isEmpty() || Connections.USB.equals(getSharedPreferences("deck",0).getString("origin","")))
            origin=Connections.USB;
        FrameLayout frame=new FrameLayout(this);
        TextView status=new TextView(this);
        status.setText("GV Deck   ·   "+ActionWidget.title(this,slot)+"  …");
        status.setGravity(Gravity.CENTER);
        boolean bright=ActionWidget.light(this);
        status.setTextColor(bright ? 0xff08677e : 0xff67e8f9);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setTextSize(15);
        GradientDrawable bg=new GradientDrawable();
        bg.setColors(bright ? new int[]{0xffffffff,0xffd1f4fa} : new int[]{0xff291b4e,0xff101725});
        bg.setCornerRadius(100);
        bg.setStroke(2,0xff06b6d4);
        status.setBackground(bg);
        frame.addView(status);
        setContentView(frame);
        float scale=getResources().getDisplayMetrics().density;
        getWindow().setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        getWindow().setLayout((int)(244*scale),(int)(52*scale));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        status.setOnClickListener(v->finishAndRemoveTask());
        String key=item(this,R.array.keys,slot);
        String[] parts=key.split("/");
        if(parts.length!=3 || !"b".equals(parts[0])){complete(false);return;}
        transport=new BoardTransport(this,origin,new BoardTransport.Listener(){
            public void catalog(String folder,org.json.JSONArray entries){
                if(done || sent)return;
                if(!parts[1].equals(folder) || !ready()){complete(false);return;}
                sent=true;
                transport.press(key,item(WidgetPress.this,R.array.digests,slot));
            }
            public void offline(String message){complete(false);}
            public void result(boolean ok){complete(ok);}
        });
        transport.select(parts[1]);
        timer.postDelayed(()->complete(false),15000);
    }
    boolean ready(){
        return !done && hasWindowFocus() && unlocked() && allowed(this,slot);
    }
    private void complete(boolean ok) {
        if(done) return;
        done=true;
        String label=ActionWidget.title(this,slot);
        android.util.Log.i("GVWidget","slot="+slot+" sent="+sent+" accepted="+ok);
        Toast.makeText(getApplicationContext(),label+(ok?" · Solicitud aceptada":
            sent?" · Sin confirmar. Revisá la PC y el botón.":" · Revisá Wi-Fi y la sesión de GV Deck."),Toast.LENGTH_SHORT).show();
        finishAndRemoveTask();
    }
    @Override protected void onPause() {
        super.onPause();
        if(!done && !isFinishing()) { done=true; finishAndRemoveTask(); }
    }
    @Override protected void onDestroy() {
        done=true;
        timer.removeCallbacksAndMessages(null);
        if(transport!=null)transport.close();
        super.onDestroy();
    }
}
