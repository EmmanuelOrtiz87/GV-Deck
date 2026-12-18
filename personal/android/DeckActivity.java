package app.gentlevanguard.deck;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.BatteryManager;
import android.net.Uri;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.*;
import java.io.ByteArrayInputStream;
import java.net.Inet4Address;
import java.util.Locale;

public final class DeckActivity extends Activity {
    private WebView deck;
    private SharedPreferences prefs;
    private NsdManager.DiscoveryListener search;
    private NsdManager nsd;
    private EditText address;
    private LinearLayout panel;
    private String lang;

    private DeviceControls controls;
    private Button openPanel;

    String tr(String es, String en, String pt) {
        return lang.equals("pt") ? pt : lang.equals("en") ? en : es;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        lang = Locale.getDefault().getLanguage();
        prefs = getSharedPreferences("deck", MODE_PRIVATE);
        nsd = getSystemService(NsdManager.class);
        controls = new DeviceControls(this, prefs);
        settings();
        shortcuts();
        if (state == null && LocalAction.requestsOpen(getIntent().getAction(), getIntent().getDataString())
                && prefs.contains("origin")) {
            String saved = prefs.getString("origin", "");
            new AlertDialog.Builder(this).setTitle(tr("Abrir panel", "Open deck", "Abrir painel"))
                .setMessage(saved).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    address.setText(saved);
                    openPanel.performClick();
                }).show();
        }
    }

    private TextView label(String caption, int size) {
        TextView v = new TextView(this);
        v.setText(caption);
        v.setTextSize(size);
        v.setPadding(0, 20, 0, 20);
        panel.addView(v);
        return v;
    }

    private Button button(String caption, Runnable action) {
        Button button = new Button(this);
        button.setText(caption);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        panel.addView(button);
        return button;
    }

    private void settings() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff0b1020);
        panel = new LinearLayout(this);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad, pad, pad, pad);
        panel.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(panel);
        setContentView(scroll);
        releaseDeck();
        label("GV Deck", 32).setTextColor(0xffffffff);
        label(tr("Conectá tu PC", "Connect your PC", "Conecte seu PC"), 20);
        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("https://192.168.1.2:8294");
        address.setText(prefs.getString("origin", "127.0.0.1:8293"));
        address.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        panel.addView(address);
        CheckBox awake = new CheckBox(this);
        awake.setText(tr("Mantener pantalla encendida", "Keep screen awake", "Manter tela ligada"));
        awake.setChecked(prefs.getBoolean("awake", true));
        panel.addView(awake);
        openPanel = button(tr("Abrir panel", "Open deck", "Abrir painel"), () -> {
            String origin;
            try { origin = Endpoint.origin(address.getText().toString()); }
            catch (IllegalArgumentException e) {
                address.setError(tr("Ingresá una IPv4 privada válida", "Enter a private IPv4 address", "Digite um IPv4 privado"));
                return;
            }
            if (origin.startsWith("http:") && !origin.startsWith("http://127.0.0.1:")) {
                address.setError(tr("Usá HTTPS para Wi-Fi", "Use HTTPS on Wi-Fi", "Use HTTPS no Wi-Fi"));
                return;
            }
            Runnable open = () -> {
                prefs.edit().putString("origin", origin).putBoolean("awake", awake.isChecked()).apply();
                connect(origin, awake.isChecked());
            };
            if (origin.startsWith("https:")) open.run();
            else new AlertDialog.Builder(this).setTitle(origin)
                .setMessage(tr("HTTP sin cifrar. Usá solo una red de confianza.", "Unencrypted HTTP. Use a trusted network only.", "HTTP sem criptografia. Use apenas uma rede confiável."))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, i) -> open.run()).show();
        });
        int wifiId = getResources().getIdentifier("wifi_origin", "string", getPackageName());
        String wifi = wifiId == 0 ? "" : getString(wifiId);
        if (!wifi.isEmpty()) button("Wi-Fi · HTTPS", () -> {
            address.setText(wifi);
            openPanel.performClick();
        });
        button("USB", () -> {
            address.setText("http://127.0.0.1:8293");
            openPanel.performClick();
        });
        label(tr("Usá Atrás para volver a esta pantalla.", "Use Back to return here.", "Use Voltar para retornar."), 15);
        controls.addTo(panel);
        button(tr("Buscar equipos en la red", "Find local computers", "Buscar computadores locais"), this::discover);
        button(tr("Borrar sesión local", "Clear local session", "Limpar sessão local"), () -> {
            CookieManager.getInstance().removeAllCookies(null);
            WebStorage.getInstance().deleteAllData();
            prefs.edit().clear().apply();
            settings();
        });
    }

    private void discover() {
        if (search != null || nsd == null) return;
        label(tr("Buscando durante 10 segundos...", "Searching for 10 seconds...", "Buscando por 10 segundos..."), 14);
        search = new NsdManager.DiscoveryListener() {
            public void onDiscoveryStarted(String type) {}
            public void onDiscoveryStopped(String type) {}
            public void onServiceLost(NsdServiceInfo info) {}
            public void onStopDiscoveryFailed(String type, int code) {}
            public void onStartDiscoveryFailed(String type, int code) {
                runOnUiThread(() -> { if (search == this) stopSearch(); });
            }
            public void onServiceFound(NsdServiceInfo info) {
                NsdManager.DiscoveryListener current = this;
                nsd.resolveService(info, new NsdManager.ResolveListener() {
                    public void onResolveFailed(NsdServiceInfo s, int code) {}
                    public void onServiceResolved(NsdServiceInfo s) {
                        if (!(s.getHost() instanceof Inet4Address)) return;
                        String target = s.getHost().getHostAddress() + ":" + s.getPort();
                        runOnUiThread(() -> {
                            if (search == current) button(target, () -> address.setText(target));
                        });
                    }
                });
            }
        };
        NsdManager.DiscoveryListener current = search;
        nsd.discoverServices("_macrodeck._tcp.", NsdManager.PROTOCOL_DNS_SD, current);
        panel.postDelayed(() -> { if (search == current) stopSearch(); }, 10000);
    }

    private void stopSearch() {
        if (search != null) {
            nsd.stopServiceDiscovery(search);
            search = null;
        }
    }

    private boolean allowed(Uri base, Uri uri) {
        return base.getScheme().equals(uri.getScheme()) && base.getEncodedAuthority().equals(uri.getEncodedAuthority());
    }

    private void connect(String origin, boolean awake) {
        stopSearch();
        Uri base = Uri.parse(origin);
        controls.hide();
        deck = new WebView(this);
        WebSettings cfg = deck.getSettings();
        cfg.setJavaScriptEnabled(true);
        cfg.setDomStorageEnabled(true);
        cfg.setAllowFileAccess(false);
        cfg.setAllowContentAccess(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(deck, false);
        deck.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !allowed(base, req.getUrl());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                Uri url = req.getUrl();
                if (allowed(base, url) || "data".equals(url.getScheme()) || "blob".equals(url.getScheme())) return null;
                return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame() && v == deck)
                    Toast.makeText(DeckActivity.this, err.getDescription(), Toast.LENGTH_LONG).show();
            }
        });
        if (awake) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(deck);
        immersive();
        deck.loadUrl(origin + "/");
    }

    private void immersive() {
        if (deck != null) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) immersive();
    }
    @Override public void onBackPressed() {
        if (deck != null) settings();
        else super.onBackPressed();
    }
    private void releaseDeck() {
        if (deck == null) return;
        if (deck.getParent() instanceof android.view.ViewGroup)
            ((android.view.ViewGroup) deck.getParent()).removeView(deck);
        deck.destroy();
        deck = null;
    }
    @Override protected void onPause() {
        if (deck != null) deck.onPause();
        stopSearch();
        controls.pause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        controls.resume();
        if (deck != null) deck.onResume();
    }
    @Override protected void onDestroy() {
        releaseDeck();
        super.onDestroy();
    }
    public static final class QuickTile extends android.service.quicksettings.TileService {
        @Override public void onClick() {
            Intent show = new Intent(this, DeckActivity.class)
                .setAction(Intent.ACTION_VIEW).setData(Uri.parse("gvdeck://settings"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(android.app.PendingIntent.getActivity(this, 0, show,
                    android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT));
            } else {
                startActivityAndCollapse(show);
            }
        }
    }

    private void shortcuts() {
        android.content.pm.ShortcutManager manager = getSystemService(android.content.pm.ShortcutManager.class);
        if (manager == null || !manager.getDynamicShortcuts().isEmpty() || manager.isRateLimitingActive()) return;
        Intent open = new Intent(this, DeckActivity.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse("gvdeck://open"));
        manager.setDynamicShortcuts(java.util.Collections.singletonList(
            new android.content.pm.ShortcutInfo.Builder(this, "open")
                .setShortLabel(tr("Abrir panel", "Open deck", "Abrir painel"))
                .setIntent(open).build()));
    }
}

// Independent of the WebView. No battery information or settings are sent to a server.
final class DeviceControls extends BroadcastReceiver {
    private final DeckActivity activity;
    private final SharedPreferences prefs;
    private TextView battery;
    private boolean listening;
    private boolean active;

    DeviceControls(DeckActivity activity, SharedPreferences prefs) {
        this.activity = activity;
        this.prefs = prefs;
    }

    void addTo(LinearLayout panel) {
        hide();
        battery = new TextView(activity);
        panel.addView(battery);
        TextView caption = new TextView(activity);
        caption.setPadding(0, 16, 0, 0);
        panel.addView(caption);
        SeekBar slider = new SeekBar(activity);
        slider.setMax(100);
        slider.setContentDescription(activity.tr("Brillo de GV Deck", "GV Deck brightness", "Brilho do GV Deck"));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
            public void onProgressChanged(SeekBar bar, int value, boolean user) {
                update(value, caption);
                if (user) prefs.edit().putInt("brightness", value).apply();
            }
        });
        panel.addView(slider);
        slider.setProgress(prefs.getInt("brightness", 0));
        update(slider.getProgress(), caption);
        if (active) resume();
    }

    private void update(int value, TextView caption) {
        float brightness = LocalAction.brightness(value);
        WindowManager.LayoutParams params = activity.getWindow().getAttributes();
        params.screenBrightness = brightness;
        activity.getWindow().setAttributes(params);
        caption.setText(activity.tr("Brillo de GV Deck · ", "GV Deck brightness · ", "Brilho do GV Deck · ")
            + (brightness < 0 ? activity.tr("Sistema", "System", "Sistema") : Math.round(brightness * 100) + "%"));
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (battery == null || !Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) return;
        int percent = LocalAction.percent(intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
            intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        String state = status == BatteryManager.BATTERY_STATUS_FULL ? activity.tr("Completa", "Full", "Completa")
            : status == BatteryManager.BATTERY_STATUS_CHARGING ? activity.tr("Cargando", "Charging", "Carregando")
            : activity.tr("Sin cargar", "Not charging", "Sem carregar");
        battery.setText(activity.tr("Batería ", "Battery ", "Bateria ") + (percent < 0 ? "—" : percent + "%") + " · " + state);
    }

    void resume() {
        active = true;
        if (listening || battery == null) return;
        activity.registerReceiver(this, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        listening = true;
    }

    void pause() {
        active = false;
        if (listening) activity.unregisterReceiver(this);
        listening = false;
    }

    void hide() {
        boolean foreground = active;
        pause();
        active = foreground;
        battery = null;
    }
}

final class LocalAction {
    static boolean requestsOpen(String action, String uri) {
        return ("android.intent.action.VIEW".equals(action) || "android.nfc.action.NDEF_DISCOVERED".equals(action))
            && "gvdeck://open".equals(uri);
    }

    static int percent(int level, int scale) {
        return scale <= 0 || level < 0 || level > scale ? -1 : Math.round(level * 100f / scale);
    }

    static float brightness(int value) {
        return value <= 0 ? -1f : Math.max(5, Math.min(100, value)) / 100f;
    }
}
