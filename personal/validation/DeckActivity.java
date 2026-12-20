package app.gentlevanguard.deck;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.widget.Button;

// Only for qr-lab.ts. No production services, intents, preferences, widgets or accounts.
public final class DeckActivity extends Activity {
    private final PairQr qr = new PairQr(this);
    private static final String ORIGIN = "https://127.0.0.1:8394";
    String tr(String es, String en, String pt) { return es; }

    // The USB lab trusts only its disposable host. Never enroll a Wi-Fi PC here.
    void linkPc(QrData ignored) {
        android.widget.Toast.makeText(this, "Usá el QR de prueba que aparece en la PC.",
            android.widget.Toast.LENGTH_LONG).show();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        Button start = new Button(this);
        start.setText("GV Deck · Escanear QR de prueba");
        start.setOnClickListener(v -> qr.scan(ORIGIN, this::open));
        setContentView(start);
    }
    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (code == PairQr.REQUEST) qr.permission();
    }
    private void open() {
        WebView deck = new WebView(this);
        WebSettings cfg = deck.getSettings();
        cfg.setJavaScriptEnabled(true);
        cfg.setDomStorageEnabled(true);
        cfg.setAllowFileAccess(false);
        cfg.setAllowContentAccess(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(deck, false);
        deck.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !req.getUrl().toString().startsWith(ORIGIN + "/");
            }
            @Override public void onPageFinished(WebView v, String url) { qr.submit(v,ORIGIN,url); }
        });
        setContentView(deck);
        deck.loadUrl(ORIGIN + "/");
    }
    @Override protected void onPause() { qr.pause(); super.onPause(); }
}
