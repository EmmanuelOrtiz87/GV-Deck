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
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.MotionEvent;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.*;
import java.io.ByteArrayInputStream;
import java.net.Inet4Address;
import java.util.Locale;

public final class DeckActivity extends Activity {
    private NativeBoard nativeBoard;
    final DeckPhotos photos=new DeckPhotos(this);
    private String picking;
    void pickPhoto(String key){
        picking=key;
        try{
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),DeckPhotos.PICK);
        }catch(ActivityNotFoundException e){picking=null;photoChanged(false);}
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putString("picking",picking);
        super.onSaveInstanceState(state);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request>=841&&request<=843){
            if(nativeBoard!=null)nativeBoard.studio.result(request,result==RESULT_OK&&data!=null?data.getData():null);
            return;
        }
        if(request!=DeckPhotos.PICK)return;
        String key=picking;
        picking=null;
        if(result!=RESULT_OK || key==null)return;
        Uri uri=data==null?null:data.getData();
        if(uri!=null && "content".equals(uri.getScheme()))photos.change(key,uri);
        else photoChanged(false);
    }
    void photoChanged(boolean success){
        if(isDestroyed() || isFinishing())return;
        if(success && nativeBoard!=null)nativeBoard.refreshPhoto();
        else if(!success)Toast.makeText(this,tr("No se pudo aplicar la imagen","Unable to apply image","Não foi possível aplicar a imagem"),Toast.LENGTH_LONG).show();
    }
    private FrameLayout deckSurface;
    boolean isResumedForBoard() { return resumed && !isFinishing() && !isDestroyed(); }
    private final PairQr qr = new PairQr(this);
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
        if(state!=null)picking=state.getString("picking");
        lang = Locale.getDefault().getLanguage();
        prefs = getSharedPreferences("deck", MODE_PRIVATE);
        nsd = getSystemService(NsdManager.class);
        controls = new DeviceControls(this, prefs);
        ActionWidget.defaults(this);
        settings();
        shortcuts();
        if (state == null) handleLaunch(getIntent());
    }

    private LivePanel live;
    String boardRoute(){return nativeBoard==null?null:nativeBoard.route();}
    void openLive() { openLive(0); }
    private void openLive(int page) {
        if(live!=null) live.close();
        live=new LivePanel(this,nativeBoard!=null ? nativeBoard.route() : prefs.getString("origin",wifi.isEmpty()?Connections.USB:wifi),light);
        live.show(page);
    }

    private AlertDialog launchPrompt;

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLaunch(intent);
    }

    private void handleLaunch(Intent intent) {
        String action = intent.getAction();
        String uri = intent.getDataString();
        if(android.nfc.NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                && intent.hasExtra(android.nfc.NfcAdapter.EXTRA_TAG)
                && uri!=null && uri.matches("gvdeck://(open|settings|wifi|usb|action/[1-6])"))
            prefs.edit().putLong("ndefAt",System.currentTimeMillis()).apply();
        if (Intent.ACTION_MAIN.equals(action) && deckSurface == null && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                && prefs.getBoolean("autoWifi", false) && !wifi.isEmpty()) {
            address.setText(wifi);
            openPanel.performClick();
            return;
        }
        if (launchPrompt != null && launchPrompt.isShowing()) launchPrompt.dismiss();
        if (StatusWidget.isLaunch(this,intent) && !wifi.isEmpty()) {
            openLive();
            return;
        }
        if ("gvdeck://settings".equals(uri) && (Intent.ACTION_VIEW.equals(action) || android.nfc.NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action))) {
            if (deckSurface != null) settings();
            return;
        }
        if (PcSession.linked(this) && uri != null && uri.matches("gvdeck://action/[1-6]")
                && (Intent.ACTION_VIEW.equals(action) || android.nfc.NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action))) {
            // External deep links must never dispatch an action without confirmation.
            if (deckSurface != null) settings();
            int slot=uri.charAt(uri.length()-1)-'0';
            if(WidgetPress.allowed(this,slot)){
                launchPrompt=dialog().setTitle(ActionWidget.title(this,slot))
                    .setMessage(tr("¿Ejecutar en la PC?","Run on PC?","Executar no PC?"))
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(android.R.string.ok,(d,i)->startActivity(
                        new Intent(this,WidgetPress.class).putExtra("slot",slot))).show();
            } else openPanel.performClick();
            return;
        }
        String saved = LocalAction.destination(action, uri, wifi, prefs.getString("origin", ""));
        if (!saved.isEmpty()) {
            launchPrompt = dialog().setTitle(tr("Abrir panel", "Open deck", "Abrir painel"))
                .setMessage(saved).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    if (deckSurface != null) settings();
                    address.setText(saved);
                    openPanel.performClick();
                }).show();
        }
    }


    private boolean light;
    private int canvas, surface, muted;
    int ink, accent;
    private ScrollView settingsScroll;

    AlertDialog.Builder dialog() {
        return light ? new AlertDialog.Builder(this, android.R.style.Theme_Material_Light_Dialog_Alert)
                     : new AlertDialog.Builder(this);
    }

    private void applyScreen(boolean inPanel) {
        String key = inPanel ? "panelRotation" : "homeRotation";
        int orientation = DeckDisplay.orientation(prefs.getInt(key, 0));
        if (getRequestedOrientation() != orientation) setRequestedOrientation(orientation);
        int flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        if (DeckDisplay.stayAwake(prefs.getInt("screenOn", 1), inPanel)) getWindow().addFlags(flag);
        else getWindow().clearFlags(flag);
    }

    private void choice(String key, String title, String... options) {
        int current = prefs.getInt(key, 0);
        button(title + " · " + options[current], () ->
            dialog().setTitle(title).setSingleChoiceItems(options, prefs.getInt(key, 0), (d, which) -> {
                d.dismiss();
                prefs.edit().putInt(key, which).apply();
                String draft = address.getText().toString();
                int y = settingsScroll.getScrollY();
                settings();
                address.setText(draft);
                settingsScroll.post(() -> settingsScroll.scrollTo(0, y));
            }).setNegativeButton(android.R.string.cancel, null).show());
    }
    private LinearLayout columns, connection, display, results;
    private TextView status;
    private String wifi;

    int dp(int units) { return Math.round(units * getResources().getDisplayMetrics().density); }

    private GradientDrawable shape(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(light ? 16 : 24));
        bg.setStroke(dp(1), light ? 0x17102b49 : 0x23b99bff);
        return bg;
    }

    private RippleDrawable illuminated(boolean primary) {
        GradientDrawable bg = shape(light ? 0xffecf1f7 : 0xff211c36);
        bg.setCornerRadius(dp(10));
        if (primary) bg.setColor(0xff7c3aed);
        return new RippleDrawable(ColorStateList.valueOf(
            primary ? (light ? 0x55ffffff : 0x44102240) : (light ? 0x440891b2 : 0x5567e8f9)),bg,null);
    }

    // Same preference values as previous versions. The web panel has its own per-origin theme.
    private void themePicker(LinearLayout root) {
        int selected = prefs.getInt("homeTheme",0);
        String[] names = {"Pulso", "Luz", tr("Sistema","System","Sistema")};
        panel = group(root,false);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setPadding(0,0,0,dp(16));
        for (int i=0; i<names.length; i++) {
            final int index=i;
            Button tab=button(names[i],()->{
                if (index==selected) return;
                String draft=address.getText().toString();
                prefs.edit().putInt("homeTheme",index).apply();
                ActionWidget.update(this);
                settings();
                address.setText(draft);
            });
            tab.setSelected(selected==i);
            tab.setContentDescription(tr("Tema de ajustes","Settings theme","Tema dos ajustes")+" · "+names[i]);
            if (selected==i) {
                tab.setBackground(illuminated(true));
                tab.setTextColor(0xffffffff);
            }
        }
    }

    private LinearLayout group(LinearLayout parent, boolean isCard) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        if (isCard) {
            GradientDrawable card = shape(surface);
            if (!light) {
                card.setOrientation(GradientDrawable.Orientation.TL_BR);
                card.setColors(new int[]{0xff201936,0xff111222,0xff101725});
            }
            box.setBackground(card);
            box.setPadding(dp(16), dp(14), dp(16), dp(12));
        }
        parent.addView(box, -1, -2);
        return box;
    }

    private TextView label(String caption, int size) {
        TextView v = new TextView(this);
        v.setText(caption);
        v.setTextSize(size);
        v.setTextColor(size >= 18 ? accent : muted);
        if (size >= 18) {
            v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            v.setAccessibilityHeading(true);
            v.setLetterSpacing(-0.02f);
        }
        v.setPadding(0, dp(3), 0, dp(7));
        panel.addView(v);
        return v;
    }

    private Button button(String caption, Runnable action) {
        Button b = new Button(this);
        b.setText(caption);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTextColor(ink);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(48));
        b.setPadding(dp(8), dp(6), dp(8), dp(6));
        b.setBackground(illuminated(false));
        b.setStateListAnimator(null);
        b.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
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

    private Switch toggle(String key, String name) {
        Switch item = new Switch(this);
        item.setText(name);
        item.setTextSize(15);
        item.setTextColor(ink);
        item.setMinHeight(dp(48));
        item.setSwitchPadding(dp(12));
        int[][] states = {{android.R.attr.state_checked}, {}};
        item.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{accent, light ? 0xffe2e8f0 : muted}));
        item.setTrackTintList(new ColorStateList(states, new int[]{light ? 0xff8dd9ec : 0xff6450a3, light ? 0xff8393a7 : 0xff53516a}));
        item.setChecked(prefs.getBoolean(key, !"nativeRemote".equals(key) && !"autoWifi".equals(key) && !"background".equals(key)));
        item.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(key, on).apply());
        panel.addView(item, -1, -2);
        return item;
    }

    private boolean background;
    private Switch backgroundSwitch;
    private static final int NOTIFICATIONS = 61;

    private void backgroundOption() {
        backgroundSwitch = toggle("background", tr("Conexión en segundo plano", "Background connection", "Conexão em segundo plano"));
        backgroundSwitch.setOnCheckedChangeListener((button, on) -> {
            if (on && !PanelService.allowed(this)) {
                button.setChecked(false);
                if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATIONS);
                else notificationHint();
                return;
            }
            prefs.edit().putBoolean("background", on).apply();
        });
        label(tr("Solo en Wi-Fi de esta PC o USB. Detener en la notificación cierra el panel.",
            "Only on this PC’s Wi-Fi or USB. Stop in the notification closes the deck.",
            "Só no Wi-Fi deste PC ou USB. Parar na notificação fecha o painel."), 13);
    }

    private void notificationHint() {
        Toast.makeText(this, tr("Permití las notificaciones de GV Deck en Android.",
            "Allow GV Deck notifications in Android.", "Permita notificações do GV Deck no Android."), Toast.LENGTH_LONG).show();
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(code, permissions, grants);
        if (code == PairQr.REQUEST) { qr.permission(); return; }
        if (code != NOTIFICATIONS) return;
        if (PanelService.allowed(this)) backgroundSwitch.setChecked(true);
        else notificationHint();
    }

    void stopPanel() {
        if (background) settings();
    }

    private void settings() {
        stopSearch();
        if (!prefs.contains("screenOn")) {
            int mode = DeckDisplay.migrate(prefs.getBoolean("awake", true));
            prefs.edit().putInt("screenOn", mode).remove("awake").apply();
        }
        int mask = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        light = DeckDisplay.light(prefs.getInt("homeTheme", 0),
            mask == android.content.res.Configuration.UI_MODE_NIGHT_NO);
        canvas = light ? 0xffeaf0f6 : 0xff090917;
        surface = light ? 0xffffffff : 0xff15152b;
        muted = light ? 0xff475569 : 0xffc4cdd8;
        ink = light ? 0xff0b1020 : 0xffe8eef4;
        accent = light ? 0xff155e75 : 0xff67e8f9;
        getWindow().setStatusBarColor(canvas);
        getWindow().setNavigationBarColor(canvas);
        getWindow().getDecorView().setSystemUiVisibility(light
            ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : View.SYSTEM_UI_FLAG_VISIBLE);
        ScrollView scroll = settingsScroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            light ? new int[]{canvas,0xfff7fafc} : new int[]{0xff291b4e,canvas,0xff0b2634}));
        LinearLayout root = new LinearLayout(this);
        scroll.addView(root);
        root.setPadding(dp(16), dp(12), dp(16), dp(16));
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusableInTouchMode(true);
        setContentView(scroll);
        releaseDeck();
        applyScreen(false);
        panel = root;
        LinearLayout brandBar=group(root,false);
        brandBar.setOrientation(LinearLayout.HORIZONTAL);
        brandBar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        panel=brandBar;
        TextView title=label("",19);
        NativeBoard.brand(this,title,light);
        TextView context=label("GV Deck",14);
        context.setPadding(dp(12),0,0,0);
        context.setTextColor(muted);
        themePicker(root);
        columns = group(root, false);
        connection = group(columns, true);
        display = group(columns, true);
        layoutCards();
        panel = connection;
        destinationHeader(label(tr("Conexión  ‹  ›", "Connection  ‹  ›", "Conexão  ‹  ›"), 19));
        wifi = PcSession.origin(this);
        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("https://192.168.1.2:8294");
        address.setHintTextColor(muted);
        address.setTextColor(ink);
        address.setTextSize(15);
        address.setMinHeight(dp(48));
        address.setPadding(dp(12), dp(4), dp(12), dp(4));
        address.setBackground(shape(light ? canvas : 0xff090c11));
        address.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        String last=prefs.getString("origin",wifi);
        address.setText(wifi.isEmpty() || last.startsWith("http://127.") || Connections.USB.equals(last) ? Connections.USB : wifi);
        address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v, id, event) ->
            id == android.view.inputmethod.EditorInfo.IME_ACTION_GO && openPanel.performClick());
        panel.addView(address);
        if (!wifi.isEmpty()) {
            panel = group(connection, false);
            panel.setOrientation(LinearLayout.HORIZONTAL);
        }
        openPanel = button(tr("Abrir panel", "Open deck", "Abrir painel"), () -> {
            String origin;
            try { origin = Endpoint.origin(address.getText().toString()); }
            catch (IllegalArgumentException e) {
                address.setError(tr("Ingresá una IPv4 privada válida", "Enter a private IPv4 address", "Digite um IPv4 privado"));
                return;
            }
            if(!origin.startsWith("https://") || !origin.endsWith(":8294")){
                address.setError(tr("Usá HTTPS en 8294","Use HTTPS on 8294","Use HTTPS em 8294"));
                return;
            }
            if(!PcSession.linked(this)){ requestCode(origin); return; }
            prefs.edit().putString("origin", origin).apply();
            connect(origin);
        });
        openPanel.setTextColor(0xffffffff);
        openPanel.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        openPanel.setBackground(illuminated(true));
        openPanel.setMinHeight(dp(54));
        if (!wifi.isEmpty()) {
            button(tr("Diseño del panel · Wi-Fi","Board design · Wi-Fi","Design do painel · Wi-Fi"),()->{
                connect(wifi);
                nativeBoard.openDesignWhenReady();
            });
            panel = connection;
        }
        panel = group(connection, false);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        button("Wi-Fi", () -> {
            if(wifi.isEmpty()){discover();return;}
            address.setText(wifi);
            openPanel.performClick();
        });
        button("USB", () -> {
            address.setText(Connections.USB);
            openPanel.performClick();
        });
        button(tr("Buscar", "Search", "Buscar"), this::discover);
        panel = connection;
        status = label(tr("Vinculá con el QR de Windows o elegí USB.", "Scan the Windows QR or select USB.", "Leia o QR do Windows ou escolha USB."), 14);
        status.setPadding(0, dp(12), 0, 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        results = group(connection, false);
        button(tr("Escanear QR","Scan QR","Ler QR"), () -> qr.scan(wifi));
        if(PcSession.linked(this)){
            button(tr("Diagnóstico","Diagnostics","Diagnóstico"),()->openLive(1));
            label(tr("PC vinculada · ","Paired PC · ","PC vinculado · ")+(wifi.isEmpty()?"USB":wifi),13);
            if(!getString(R.string.pc_pin).isEmpty())
                button(tr("Renovar vínculo USB","Pair USB again","Vincular USB novamente"),()->requestCode(Connections.USB));
            button(tr("Olvidar PC","Forget PC","Esquecer PC"),()->dialog().setTitle(wifi)
                .setMessage(tr("¿Quitar el vínculo local?","Remove this local pairing?","Remover o vínculo local?"))
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{
                    PcSession.forget(this);
                    prefs.edit().remove("nativeRemote").remove("origin").putBoolean("autoWifi",false).apply();
                    settings();
                }).show());
        }
        if (!wifi.isEmpty()) {
            panel = group(connection, false);
            panel.setOrientation(LinearLayout.HORIZONTAL);
            if(!getString(R.string.wake_mac).isEmpty() && PcSession.fingerprint(this).equals(getString(R.string.pc_pin))) button(tr("Encender PC","Wake PC","Ligar PC"), () -> Wake.confirm(this, wifi));
            panel = connection;
            label(tr("Deslizá para cambiar de carpeta. Mantené pulsada una tecla para editarla.","Swipe to switch folders. Hold a key to edit it.","Deslize para trocar de pasta. Segure uma tecla para editar."),13);

            android.appwidget.AppWidgetManager widgets=android.appwidget.AppWidgetManager.getInstance(this);
            if(widgets.isRequestPinAppWidgetSupported())
                button(tr("Agregar widget de PC","Add PC widget","Adicionar widget do PC"),()->{
                    if(!widgets.requestPinAppWidget(new android.content.ComponentName(this,StatusWidget.class),null,null))
                        Toast.makeText(this,tr("Agregalo desde Widgets","Add it from Widgets","Adicione em Widgets"),Toast.LENGTH_LONG).show();
                });
            button(tr("Actualización del widget de PC","PC widget refresh","Atualização do widget do PC"),()->StatusWidget.configure(this));
            label(tr("Solo por Wi-Fi, con datos visibles y batería suficiente. Android puede demorar la lectura.",
                "Only on Wi-Fi with visible readings and enough battery. Android can delay updates.",
                "Somente por Wi-Fi com dados visíveis e bateria suficiente. O Android pode atrasar a leitura."),13);

        }
        if (!wifi.isEmpty()) toggle("autoWifi", tr("Abrir Wi-Fi al iniciar", "Open Wi-Fi on launch", "Abrir Wi-Fi ao iniciar"));
        Switch retryRoute=toggle("retry",tr("Reconectar el tablero","Reconnect board","Reconectar painel"));
        Switch automatic=toggle("switchRoute",tr("Alternar Wi-Fi y USB al perder conexión","Switch Wi-Fi and USB on disconnect","Alternar Wi-Fi e USB ao desconectar"));
        automatic.setEnabled(retryRoute.isChecked());
        retryRoute.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("retry",on).apply();automatic.setEnabled(on);});
        backgroundOption();
        label(tr("Tocá Conexión para guardar destinos. Deslizá sobre el título para elegir otro.",
            "Tap Connection to save destinations. Swipe the heading to switch.",
            "Toque em Conexão para salvar destinos. Deslize no título para escolher outro."), 13);
        panel = display;
        label(tr("Pantalla", "Display", "Tela"), 19);
        controls.addTo(panel);
        choice("screenOn", tr("Pantalla activa", "Keep awake", "Tela ativa"),
            tr("Nunca", "Never", "Nunca"), tr("Solo panel", "Deck only", "Só painel"), tr("Siempre", "Always", "Sempre"));
        if (prefs.getInt("screenOn", 1) != 0)
            label(tr("En pantallas OLED, bajá el brillo y evitá imágenes fijas durante horas.",
                "On OLED screens, lower brightness and avoid static images for hours.",
                "Em telas OLED, reduza o brilho e evite imagens fixas por horas."), 13);
        choice("idleDim", tr("Atenuar panel", "Dim deck", "Escurecer painel"),
            tr("Nunca", "Never", "Nunca"), "30 s", "1 min", "2 min", "5 min", "10 min", "15 min", "30 min");
        if (prefs.getInt("idleDim", 0) > 0) {
            choice("idlePanel", tr("Modo nocturno", "Night mode", "Modo noturno"),
                tr("Solo atenuar","Dim only","Só escurecer"),tr("Reloj","Clock","Relógio"),
                tr("Rotar cada 15 s","Rotate every 15 s","Alternar a cada 15 s"));
            choice("idleLight", tr("Luz al atenuar", "Dimmed level", "Luz em repouso"),
                "10 %", "5 %", "15 %", "20 %", "25 %", "30 %", "35 %", "40 %", "45 %", "50 %");
            label(tr("El primer toque solo ilumina el panel.", "First touch only wakes the deck.",
                     "O primeiro toque só ilumina o painel."), 13);
        }
        toggle("immersive", tr("Pantalla completa", "Full screen", "Tela cheia"));
        if (PcSession.linked(this)) {
            toggle("nativeRemote", tr("Controles desde la PC", "PC controls", "Controles pelo PC"));
            label(tr("Por USB o Wi-Fi. Comparte batería, carga, brillo y orientación. Permite ajustar el brillo del panel, girarlo y vibrar.",
                "Over USB or Wi-Fi. Shares battery, charging, brightness and orientation. Allows panel brightness, rotation and vibration.",
                "Por USB ou Wi-Fi. Compartilha bateria, carga, brilho e orientação. Permite ajustar o brilho do painel, girar e vibrar."), 13);
        }
        String[] rotation = {tr("Sistema", "System", "Sistema"), tr("Vertical", "Portrait", "Vertical"),
            tr("Horizontal", "Landscape", "Horizontal")};
        choice("homeRotation", tr("Giro de inicio", "Home rotation", "Rotação inicial"), rotation);
        choice("panelRotation", tr("Giro del panel", "Deck rotation", "Rotação do painel"), rotation);
        panel = root;
        label(tr("Usá Atrás para volver a los ajustes.", "Use Back to return to settings.", "Use Voltar para retornar aos ajustes."), 14)
            .setPadding(dp(4), dp(14), 0, dp(4));
        if (android.os.Build.VERSION.SDK_INT >= 33)
            button(tr("Agregar mosaico de ajustes rápidos", "Add Quick Settings tile", "Adicionar bloco de configurações rápidas"), this::addTile);
        button(tr("Borrar sesión local", "Clear local session", "Limpar sessão local"), () ->
            dialog().setTitle(tr("¿Borrar sesión y ajustes?", "Clear session and settings?", "Limpar sessão e ajustes?"))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, i) -> {
                    PcSession.forget(this);
                    CookieManager.getInstance().removeAllCookies(null);
                    WebStorage.getInstance().deleteAllData();
                    prefs.edit().clear().putBoolean("sixKeys",true).apply();
                    ActionWidget.update(this);
                    settings();
                }).show()).setTextColor(light ? 0xffb91c1c : 0xffff9d9f);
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
                        if (s.getPort()!=8294 || !(s.getHost() instanceof Inet4Address)) return;
                        String target = LocalAction.discovered(s.getHost().getHostAddress(), wifi);
                        runOnUiThread(() -> {
                            if (search == current && results.findViewWithTag(target) == null) {
                                if(PcSession.linked(DeckActivity.this) && wifi.isEmpty()){
                                    address.setText(target);
                                    openPanel.performClick();
                                    return;
                                }
                                status.setText(tr("Elegí un equipo y verificá el puerto HTTPS.", "Select a computer and check the HTTPS port.", "Escolha um computador e verifique a porta HTTPS."));
                                button(target, () -> {address.setText(target);openPanel.performClick();}).setTag(target);
                            }
                        });
                    }
                });
            }
        };
        NsdManager.DiscoveryListener current = search;
        nsd.discoverServices(Discovery.TYPE, NsdManager.PROTOCOL_DNS_SD, current);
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

    private final android.os.Handler retry = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean resumed;

    private java.util.List<String> destinations() {
        return Connections.choices(wifi, prefs.getString("favorites", ""));
    }

    private void selectDestination() {
        String[] items = destinations().toArray(new String[0]);
        dialog().setTitle(tr("Destinos", "Destinations", "Destinos"))
            .setItems(items, (d,i) -> address.setText(items[i]))
            .setNeutralButton(tr("Guardar HTTPS", "Save HTTPS", "Salvar HTTPS"), (d,i) -> {
                try {
                    String origin = Endpoint.origin(address.getText().toString());
                    if (!origin.startsWith("https://")) throw new IllegalArgumentException();
                    java.util.List<String> list = destinations();
                    list.remove(wifi);
                    list.remove(Connections.USB);
                    list.remove(origin);
                    if (!origin.equals(wifi)) list.add(0, origin);
                    prefs.edit().putString("favorites", String.join("\n", list.subList(0, Math.min(6, list.size())))).apply();
                    address.setText(origin);
                    status.setText(tr("Destino guardado", "Destination saved", "Destino salvo"));
                } catch (IllegalArgumentException invalid) {
                    address.setError(tr("Ingresá una dirección HTTPS privada", "Enter a private HTTPS address", "Digite um endereço HTTPS privado"));
                }
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void destinationHeader(TextView header) {
        header.setMinHeight(dp(48));
        header.setOnClickListener(v -> selectDestination());
        header.setOnTouchListener(new View.OnTouchListener() {
            float x, y;
            boolean valid;
            public boolean onTouch(View v, android.view.MotionEvent event) {
                switch (event.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        x = event.getX(); y = event.getY(); valid = true; break;
                    case android.view.MotionEvent.ACTION_CANCEL:
                    case android.view.MotionEvent.ACTION_POINTER_DOWN:
                        valid = false; break;
                    case android.view.MotionEvent.ACTION_UP:
                        if (!valid) break;
                        valid = false;
                        float dx = event.getX()-x, dy = event.getY()-y;
                        int move = Connections.direction(dx, dy, getResources().getDisplayMetrics().density);
                        if (move != 0) {
                            address.setText(Connections.next(destinations(), address.getText().toString(), move));
                            v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                        } else if (Math.abs(dx) < dp(10) && Math.abs(dy) < dp(10)) v.performClick();
                }
                return true;
            }
        });
    }

    private boolean linking;
    private void requestCode(String origin) {
        if(PcSession.fingerprint(this).isEmpty()){
            status.setText(tr("Escaneá el QR de Windows","Scan the Windows QR","Leia o QR do Windows"));
            return;
        }
        EditText digits=new EditText(this);
        digits.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        digits.setHint(tr("Código de 6 dígitos","6-digit code","Código de 6 dígitos"));
        digits.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        dialog().setTitle(tr("Vincular PC","Pair PC","Vincular PC")).setView(digits)
            .setMessage(tr("En Windows, elegí Vincular teléfono.","Select Pair phone in Windows.","Escolha Vincular telefone no Windows."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,i)->enroll(null,origin,digits.getText().toString())).show();
    }
    void linkPc(QrData data) { enroll(data,data.wifi,null); }
    private void enroll(QrData data,String route,String code) {
        if(linking || !isResumedForBoard())return;
        linking=true;
        status.setText(tr("Verificando PC…","Verifying PC…","Verificando PC…"));
        new Thread(()->{
            boolean ok=false;
            String oldPin=PcSession.fingerprint(this);
            try { if(data==null) PcSession.pair(getApplicationContext(),route,code); else PcSession.enroll(getApplicationContext(),data); ok=true; }
            catch(java.io.IOException | org.json.JSONException | RuntimeException failure) { /* Keep existing pairing. */ }
            boolean success=ok;
            runOnUiThread(()->{
                linking=false;
                if(isFinishing() || isDestroyed())return;
                if(!success){
                    Toast.makeText(this,tr("Revisá el código, el certificado y la conexión.","Check code, certificate and connection.","Confira código, certificado e conexão."),Toast.LENGTH_LONG).show();
                    status.setText(tr("No se pudo vincular","Pairing failed","Falha ao vincular"));
                    return;
                }
                if(!oldPin.equals(PcSession.fingerprint(this)))prefs.edit().remove("nativeRemote").apply();
                prefs.edit().putString("origin",route).apply();
                settings();
                if(isResumedForBoard())connect(route);
            });
        },"DeckPair").start();
    }
    void returnToSettings() { settings(); }

    private void connect(String origin) {
        stopSearch();
        controls.hide();
        deckSurface=new FrameLayout(this);
        nativeBoard=new NativeBoard(this,origin,light);
        deckSurface.addView(nativeBoard);
        applyScreen(true);
        setContentView(deckSurface);
        if (prefs.getBoolean("background", false) && (origin.equals(wifi) || origin.equals(Connections.USB))) {
            background = PanelService.start(this);
            if (!background) notificationHint();
        }
        scheduleDim();
        immersive();
        nativeBoard.start();
        link.attach(nativeBoard.channel());
    }

    // Dim the panel surface, never system brightness. A PC brightness update remains in effect.
    private boolean dimmed, swallowTouch;
    private TextView night;
    private int nightPage;
    private final Runnable rotateNight=new Runnable(){
        @Override public void run(){
            if(night==null || !dimmed || !resumed || !hasWindowFocus())return;
            int mode=prefs.getInt("idlePanel",0);
            int page=DeckDisplay.nightPage(mode,nightPage++);
            if(page<0)return;
            java.util.Date now=new java.util.Date();
            String time=android.text.format.DateFormat.getTimeFormat(DeckActivity.this).format(now);
            String detail;
            if(page==1){
                int battery=getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                detail=tr("Teléfono","Phone","Telefone")+"  "+(battery>=0&&battery<=100?battery+" %":"—");
            }else if(page==2){
                String route=boardRoute();
                detail=route==null?"—":Connections.USB.equals(route)?"USB":"Wi-Fi";
            }else detail=android.text.format.DateFormat.getLongDateFormat(DeckActivity.this).format(now);
            night.setText(time+"\n"+detail);
            night.setPadding(dp(16),dp(10*(nightPage%3)),dp(16),dp(10*(2-nightPage%3)));
            retry.postDelayed(this,15000L);
        }
    };
    private int swallowKey = -1;
    private final Runnable dim = () -> {
        if (deckSurface == null || !resumed || !hasWindowFocus()) return;
        int alpha = DeckDisplay.dimAlpha(prefs.getInt("idleLight", 0));
        deckSurface.setForeground(new android.graphics.drawable.ColorDrawable(alpha << 24));
        dimmed = true;
        if(DeckDisplay.nightPage(prefs.getInt("idlePanel",0),0)>=0){
            night=new TextView(this);
            night.setTextColor(0xffaedfdc);
            night.setTextSize(28);
            night.setGravity(android.view.Gravity.CENTER);
            night.setPadding(dp(16),0,dp(16),0);
            night.setBackgroundColor(0xff010408);
            deckSurface.addView(night,-1,-1);
            nightPage=0;
            rotateNight.run();
        }
    };

    private void resetDim() {
        retry.removeCallbacks(dim);
        retry.removeCallbacks(rotateNight);
        if(night!=null && deckSurface!=null)deckSurface.removeView(night);
        night=null;
        if (dimmed && deckSurface != null) deckSurface.setForeground(null);
        dimmed = false;
    }

    private void scheduleDim() {
        resetDim();
        if (deckSurface == null || !resumed) return;
        int seconds = DeckDisplay.dimSeconds(prefs.getInt("idleDim", 0));
        if (seconds > 0) retry.postDelayed(dim, seconds * 1000L);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            swallowTouch = dimmed;
            resetDim();
        }
        boolean consume = swallowTouch;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            swallowTouch = false;
            scheduleDim();
        }
        return consume || super.dispatchTouchEvent(event);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if (deckSurface != null && key != KeyEvent.KEYCODE_VOLUME_UP && key != KeyEvent.KEYCODE_VOLUME_DOWN
                && key != KeyEvent.KEYCODE_VOLUME_MUTE) {
            if (dimmed) swallowKey = key;
            scheduleDim();
            if (key == swallowKey) {
                if (event.getAction() == KeyEvent.ACTION_UP) swallowKey = -1;
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void immersive() {
        if (deckSurface != null && prefs.getBoolean("immersive", true)) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) { immersive(); scheduleDim(); }
    }
    @Override public void onBackPressed() {
        if (dimmed) { scheduleDim(); return; }
        if (deckSurface != null) settings();
        else super.onBackPressed();
    }
    private void releaseDeck() {
        PanelService.end(this);
        background = false;
        resetDim();
        swallowKey = -1;
        if(nativeBoard!=null) nativeBoard.close();
        nativeBoard=null;
        deckSurface=null;
        link.close();
    }
    @Override protected void onPause() {
        if(live!=null) {live.close();live=null;}
        qr.pause();
        resetDim();
        resumed = false;
        if (nativeBoard!=null && !background) nativeBoard.stop();
        stopSearch();
        link.close();
        controls.pause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        scheduleDim();
        controls.resume();
        if (background && !PanelService.allowed(this)) {
            PanelService.end(this);
            background = false;
        }
        if(nativeBoard!=null){nativeBoard.start();link.attach(nativeBoard.channel());}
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

    private void addTile() {
        if (android.os.Build.VERSION.SDK_INT < 33) return;
        android.app.StatusBarManager bar = getSystemService(android.app.StatusBarManager.class);
        if (bar == null) return;
        bar.requestAddTileService(new ComponentName(this, QuickTile.class), "GV Deck",
            android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_view),
            getMainExecutor(), result -> {
                if (isDestroyed() || isFinishing()) return;
                boolean ok = result == android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                    result == android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED;
                Toast.makeText(this, ok ? tr("Mosaico disponible", "Tile available", "Bloco disponível")
                    : tr("Podés añadirlo desde Ajustes rápidos", "Add it from Quick Settings", "Adicione em Configurações rápidas"),
                    Toast.LENGTH_SHORT).show();
            });
    }

    private android.content.pm.ShortcutInfo shortcut(String id, String title) {
        Intent intent = new Intent(this, DeckActivity.class).setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse("gvdeck://" + id));
        return new android.content.pm.ShortcutInfo.Builder(this, id)
            .setShortLabel(title).setIntent(intent).build();
    }

    private void shortcuts() {
        android.content.pm.ShortcutManager manager = getSystemService(android.content.pm.ShortcutManager.class);
        if (manager == null || manager.isRateLimitingActive() || !getSystemService(android.os.UserManager.class).isUserUnlocked()) return;
        java.util.List<android.content.pm.ShortcutInfo> options = new java.util.ArrayList<>();
        options.add(shortcut("open", tr("Abrir panel", "Open deck", "Abrir painel")));
        options.add(shortcut("settings", tr("Ajustes", "Settings", "Ajustes")));
        if (!wifi.isEmpty()) options.add(shortcut("wifi", "Wi-Fi"));
        options.add(shortcut("usb", "USB"));
        int count = Math.min(options.size(), manager.getMaxShortcutCountPerActivity());
        String version = "4-" + lang + "-" + count;
        if (count == 0 || (version.equals(prefs.getString("shortcutVersion", "")) &&
                manager.getDynamicShortcuts().size() == count)) return;
        if (manager.setDynamicShortcuts(options.subList(0, count)))
            prefs.edit().putString("shortcutVersion", version).apply();
    }
}

// Preserve stored choice indices across upgrades. These preferences belong to the native window.
final class DeckDisplay {
    static int nightPage(int mode,int step){
        return mode==1?0:mode==2?Math.floorMod(step,3):-1;
    }
    static int dimSeconds(int option) {
        int[] seconds = {0,30,60,120,300,600,900,1800};
        return option >= 0 && option < seconds.length ? seconds[option] : 0;
    }
    static int dimAlpha(int option) {
        int percent = option == 1 ? 5 : option >= 2 && option <= 9 ? (option + 1) * 5 : 10;
        return Math.round(255f * (100 - percent) / 100);
    }
    static int migrate(boolean awake) { return awake ? 1 : 0; }
    static boolean stayAwake(int mode, boolean panel) { return mode == 2 || mode == 1 && panel; }
    static boolean light(int theme, boolean systemLight) { return theme == 1 || theme == 2 && systemLight; }
    static int orientation(int choice) {
        if (choice == 1) return android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT;
        if (choice == 2) return android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
        return android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    }
}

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
        battery.setTextColor(activity.accent);
        battery.setTextSize(15);
        panel.addView(battery);
        TextView caption = new TextView(activity);
        caption.setPadding(0, activity.dp(14), 0, 0);
        caption.setTextColor(activity.ink);
        caption.setTextSize(15);
        panel.addView(caption);
        SeekBar slider = new SeekBar(activity);
        slider.setMax(100);
        slider.setMinimumHeight(activity.dp(48));
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff8b5cf6));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(activity.accent));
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

    static String destination(String action, String uri, String wifi, String last) {
        if (requestsOpen(action, uri)) return last;
        if (!"android.intent.action.VIEW".equals(action) && !"android.nfc.action.NDEF_DISCOVERED".equals(action)) return "";
        if ("gvdeck://wifi".equals(uri)) return wifi;
        if ("gvdeck://usb".equals(uri)) return Connections.USB;
        return "";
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
