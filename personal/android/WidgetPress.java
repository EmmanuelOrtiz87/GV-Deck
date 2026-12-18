package app.gentlevanguard.deck;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.GradientDrawable;

// Private activity entered only through an immutable launcher PendingIntent.
// Share the WebView login without copying tokens to native storage.
public final class WidgetPress extends Activity {
    private static long last;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private WebView view;
    private WebMessagePort port;
    private int slot;
    private boolean sent, done;

    private static String item(Context c,int id,int n) {
        return c.getResources().getStringArray(id)[n-1];
    }
    static boolean allowed(Context c,int n) {
        if(n<1 || n>6 || c.getString(R.string.wifi_origin).isEmpty()) return false;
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
        String origin=getString(R.string.wifi_origin);
        String url=origin+"/";
        view=new WebView(this);
        view.setAlpha(0);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        FrameLayout frame=new FrameLayout(this);
        frame.addView(view);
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
        WebSettings cfg=view.getSettings();
        cfg.setJavaScriptEnabled(true);
        cfg.setDomStorageEnabled(true);
        cfg.setAllowFileAccess(false);
        cfg.setAllowContentAccess(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        view.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !url.equals(req.getUrl().toString());
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if(req.isForMainFrame()) complete(false);
            }
            @Override public void onPageFinished(WebView v,String location) {
                if(done || port!=null || !url.equals(location) || !url.equals(v.getUrl())) return;
                WebMessagePort[] pair=v.createWebMessageChannel();
                port=pair[0];
                port.setWebMessageCallback(new WebMessagePort.WebMessageCallback() {
                    @Override public void onMessage(WebMessagePort sender,WebMessage msg) {
                        if(done || isFinishing() || sender!=port) return;
                        if(sent) { complete("sent".equals(msg.getData())); return; }
                        if(!"ready".equals(msg.getData()) || !hasWindowFocus() || !unlocked()
                            || !url.equals(v.getUrl()) || !allowed(WidgetPress.this,slot)) { complete(false); return; }
                        sent=true;
                        port.postMessage(new WebMessage(item(v.getContext(),R.array.keys,slot)+":"+
                            item(v.getContext(),R.array.digests,slot)));
                    }
                });
                v.postWebMessage(new WebMessage("gv-widget-v1",new WebMessagePort[]{pair[1]}),Uri.parse(origin));
            }
        });
        // A stale service worker may still own the first document after a host upgrade.
        // Reconnect once before dispatch only. Never replay an unacknowledged action.
        timer.postDelayed(()->{
            if(!done && !sent && port!=null && unlocked()) {
                port.close();
                port=null;
                view.reload();
            }
        },4000);
        timer.postDelayed(()->complete(false),15000);
        view.loadUrl(url);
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
        if(port!=null) port.close();
        if(view!=null) { CookieManager.getInstance().flush(); view.stopLoading(); view.destroy(); }
        super.onDestroy();
    }
}
