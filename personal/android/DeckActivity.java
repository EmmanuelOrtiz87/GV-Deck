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
    private final PhoneLink link = new PhoneLink(this);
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

    private static final int BASE = 0xff10141c, SURFACE = 0xff1b2330, MINT = 0xff62e5bf;
    private static final int TEXT = 0xfff2f6fa, MUTED = 0xffb7c6d8;
    private LinearLayout columns, connection, display, results;
    private TextView status;
    private String wifi;

    int dp(int units) { return Math.round(units * getResources().getDisplayMetrics().density); }

    private android.graphics.drawable.GradientDrawable shape(int color) {
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(14));
        return bg;
    }

    private LinearLayout group(LinearLayout parent, boolean card) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        if (card) {
            box.setBackground(shape(SURFACE));
            box.setPadding(dp(16), dp(14), dp(16), dp(12));
        }
        parent.addView(box, -1, -2);
        return box;
    }

    private TextView label(String caption, int size) {
        TextView v = new TextView(this);
        v.setText(caption);
        v.setTextSize(size);
        v.setTextColor(size >= 18 ? TEXT : MUTED);
        if (size >= 18) v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        v.setPadding(0, dp(3), 0, dp(7));
        panel.addView(v);
        return v;
    }

    private Button button(String caption, Runnable action) {
        Button b = new Button(this);
        b.setText(caption);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTextColor(TEXT);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(48));
        b.setPadding(dp(8), dp(6), dp(8), dp(6));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44ffffff), shape(0xff2a3749), null));
        b.setOnClickListener(v -> action.run());
        boolean row = panel.getOrientation() == LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(row ? 0 : -1, -2, row ? 1 : 0);
        lp.topMargin = dp(8);
        if (row && panel.getChildCount() > 0) lp.setMarginStart(dp(8));
        panel.addView(b, lp);
        return b;
    }

    private void layoutCards() {
        boolean wide = LocalAction.twoColumns(getResources().getConfiguration().screenWidthDp,
            getResources().getConfiguration().fontScale);
        columns.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        connection.setLayoutParams(new LinearLayout.LayoutParams(wide ? 0 : -1, -2, wide ? 1 : 0));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(wide ? 0 : -1, -2, wide ? 1 : 0);
        if (wide) second.setMarginStart(dp(12));
        else second.topMargin = dp(12);
        display.setLayoutParams(second);
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        if (columns != null) layoutCards();
    }

    private CheckBox toggle(String key, String name) {
        CheckBox item = new CheckBox(this);
        item.setText(name);
        item.setTextSize(15);
        item.setTextColor(TEXT);
        item.setMinHeight(dp(48));
        item.setButtonTintList(android.content.res.ColorStateList.valueOf(MINT));
        item.setChecked(prefs.getBoolean(key, !"remote".equals(key)));
        item.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(key, on).apply());
        panel.addView(item);
        return item;
    }

    private void settings() {
        stopSearch();
        getWindow().setStatusBarColor(BASE);
        getWindow().setNavigationBarColor(BASE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BASE);
        LinearLayout root = new LinearLayout(this);
        scroll.addView(root);
        root.setPadding(dp(16), dp(12), dp(16), dp(16));
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusableInTouchMode(true);
        setContentView(scroll);
        releaseDeck();
        panel = root;
        TextView title = label("GV Deck", 26);
        title.setTextColor(MINT);
        title.setPadding(dp(3), dp(6), 0, dp(16));
        columns = group(root, false);
        connection = group(columns, true);
        display = group(columns, true);
        layoutCards();
        panel = connection;
        label(tr("Conexión", "Connection", "Conexão"), 19);
        int wifiId = getResources().getIdentifier("wifi_origin", "string", getPackageName());
        wifi = wifiId == 0 ? "" : getString(wifiId);
        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("https://192.168.1.2:8294");
        address.setHintTextColor(MUTED);
        address.setTextColor(TEXT);
        address.setTextSize(15);
        address.setMinHeight(dp(48));
        address.setPadding(dp(12), dp(4), dp(12), dp(4));
        address.setBackground(shape(BASE));
        address.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        address.setText(prefs.getString("origin", wifi.isEmpty() ? "127.0.0.1:8293" : wifi));
        address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v, id, event) ->
            id == android.view.inputmethod.EditorInfo.IME_ACTION_GO && openPanel.performClick());
        panel.addView(address);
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
                prefs.edit().putString("origin", origin).apply();
                connect(origin, prefs.getBoolean("awake", true));
            };
            if (origin.startsWith("https:")) open.run();
            else new AlertDialog.Builder(this).setTitle(origin)
                .setMessage(tr("HTTP sin cifrar. Usá solo una red de confianza.", "Unencrypted HTTP. Use a trusted network only.", "HTTP sem criptografia. Use apenas uma rede confiável."))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, i) -> open.run()).show();
        });
        openPanel.setTextColor(BASE);
        openPanel.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        openPanel.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33000000), shape(MINT), null));
        panel = group(connection, false);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        if (!wifi.isEmpty()) button("Wi-Fi", () -> {
            address.setText(wifi);
            openPanel.performClick();
        });
        button("USB", () -> {
            address.setText("http://127.0.0.1:8293");
            openPanel.performClick();
        });
        button(tr("Buscar", "Search", "Buscar"), this::discover);
        panel = connection;
        status = label(tr("Wi-Fi por HTTPS o USB con ADB.", "HTTPS over Wi-Fi or USB with ADB.", "Wi-Fi por HTTPS ou USB com ADB."), 14);
        status.setPadding(0, dp(12), 0, 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        results = group(connection, false);
        panel = display;
        label(tr("Pantalla", "Display", "Tela"), 19);
        controls.addTo(panel);
        toggle("awake", tr("Mantener pantalla encendida", "Keep screen awake", "Manter tela ligada"));
        toggle("immersive", tr("Pantalla completa", "Full screen", "Tela cheia"));
        if (!wifi.isEmpty()) {
            toggle("remote", tr("Controles desde la PC", "PC controls", "Controles pelo PC"));
            label(tr("Solo en tu Wi-Fi. Comparte batería, carga, brillo y orientación. Permite ajustar el brillo del panel, girarlo y vibrar.",
                "On your Wi-Fi only. Shares battery, charging, brightness and orientation. Allows panel brightness, rotation and vibration.",
                "Só no seu Wi-Fi. Compartilha bateria, carga, brilho e orientação. Permite ajustar o brilho do painel, girar e vibrar."), 13);
        }
        panel = root;
        label(tr("Usá Atrás para volver a los ajustes.", "Use Back to return to settings.", "Use Voltar para retornar aos ajustes."), 14)
            .setPadding(dp(4), dp(14), 0, dp(4));
        button(tr("Borrar sesión local", "Clear local session", "Limpar sessão local"), () ->
            new AlertDialog.Builder(this).setTitle(tr("¿Borrar sesión y ajustes?", "Clear session and settings?", "Limpar sessão e ajustes?"))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, i) -> {
                    CookieManager.getInstance().removeAllCookies(null);
                    WebStorage.getInstance().deleteAllData();
                    prefs.edit().clear().apply();
                    settings();
                }).show()).setTextColor(0xffffb3b3);
        panel = results;
        root.requestFocus();
    }
    private void discover() {
        if (search != null || nsd == null) return;
        results.removeAllViews();
        status.setText(tr("Buscando equipos…", "Searching…", "Buscando computadores…"));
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
                        String target = LocalAction.discovered(s.getHost().getHostAddress(), wifi);
                        runOnUiThread(() -> {
                            if (search == current && results.findViewWithTag(target) == null) {
                                status.setText(tr("Elegí un equipo y verificá el puerto HTTPS.", "Select a computer and check the HTTPS port.", "Escolha um computador e verifique a porta HTTPS."));
                                button(target, () -> address.setText(target)).setTag(target);
                            }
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
            NsdManager.DiscoveryListener previous = search;
            search = null;
            try { nsd.stopServiceDiscovery(previous); }
            catch (IllegalArgumentException e) { android.util.Log.w("GVDeck", "Discovery already stopped"); }
            if (results.getChildCount() == 0)
                status.setText(tr("Sin resultados. Ingresá la IP de tu PC.", "No results. Enter your PC address.", "Sem resultados. Digite o IP do computador."));
        }
    }

    private boolean allowed(Uri base, Uri uri) {
        return base.getScheme().equals(uri.getScheme()) && base.getEncodedAuthority().equals(uri.getEncodedAuthority());
    }

    private void failed(WebView source, String detail) {
        source.post(() -> {
            if (source != deck || isFinishing() || isDestroyed()) return;
            settings();
            openPanel.setText(tr("Reintentar", "Retry", "Tentar novamente"));
            status.setTextColor(0xffffbb9b);
            status.setText(detail);
        });
    }

    private void connect(String origin, boolean awake) {
        stopSearch();
        Uri base = Uri.parse(origin);
        controls.hide();
        deck = new WebView(this);
        deck.setBackgroundColor(BASE);
        WebSettings cfg = deck.getSettings();
        cfg.setJavaScriptEnabled(true);
        cfg.setDomStorageEnabled(true);
        cfg.setAllowFileAccess(false);
        cfg.setAllowContentAccess(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(deck, false);
        deck.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                if (v == deck) link.close();
            }
            @Override public void onPageFinished(WebView v, String url) {
                if (v == deck && (origin + "/").equals(url) && url.equals(v.getUrl())
                        && LocalAction.trusted(prefs.getBoolean("remote", false), wifi, origin))
                    link.attach(v, base);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !allowed(base, req.getUrl());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                Uri url = req.getUrl();
                if (allowed(base, url) || "data".equals(url.getScheme()) || "blob".equals(url.getScheme())) return null;
                return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest req, WebResourceResponse response) {
                if (req.isForMainFrame()) failed(v, "HTTP " + response.getStatusCode() + " · " +
                    tr("Verificá el servidor.", "Check the server.", "Verifique o servidor."));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (!req.isForMainFrame()) return;
                if (err.getErrorCode() == ERROR_FAILED_SSL_HANDSHAKE)
                    failed(v, tr("No se pudo verificar el certificado HTTPS.", "Could not verify the HTTPS certificate.", "Não foi possível verificar o certificado HTTPS."));
                else if (origin.startsWith("http:"))
                    failed(v, tr("Revisá el cable USB y la redirección ADB.", "Check the USB cable and ADB forwarding.", "Verifique o cabo USB e o redirecionamento ADB."));
                else failed(v, tr("Revisá el Wi-Fi, la IP y el puerto de la PC.", "Check Wi-Fi, IP address and port.", "Verifique o Wi-Fi, o IP e a porta do computador."));
            }
        });
        if (awake) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(deck);
        immersive();
        deck.loadUrl(origin + "/");
    }

    private void immersive() {
        if (deck != null && prefs.getBoolean("immersive", true)) getWindow().getDecorView().setSystemUiVisibility(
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
        link.close();
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        deck.destroy();
        deck = null;
    }
    @Override protected void onPause() {
        if (deck != null) deck.onPause();
        stopSearch();
        link.resume(false);
        controls.pause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        link.resume(true);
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
        battery.setTextColor(0xff62e5bf);
        battery.setTextSize(15);
        panel.addView(battery);
        TextView caption = new TextView(activity);
        caption.setPadding(0, activity.dp(14), 0, 0);
        caption.setTextColor(0xfff2f6fa);
        caption.setTextSize(15);
        panel.addView(caption);
        SeekBar slider = new SeekBar(activity);
        slider.setMax(100);
        slider.setMinimumHeight(activity.dp(48));
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff62e5bf));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(0xff62e5bf));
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
    static boolean trusted(boolean consent, String configured, String origin) {
        return consent && configured.startsWith("https://") && configured.equals(origin);
    }


    static boolean twoColumns(int widthDp, float fontScale) {
        return widthDp >= 660 * Math.max(1f, fontScale);
    }

    static String discovered(String ip, String wifi) {
        String prefix = "https://" + ip + ":";
        return wifi.startsWith(prefix) ? wifi : prefix + "8294";
    }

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
