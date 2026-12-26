package app.gentlevanguard.deck;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.nfc.NfcAdapter;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Date;
import java.util.concurrent.*;
import org.json.*;

/** Visible-only telemetry. Reads refresh independently of explicit, single-shot commands. */
final class LivePanel {
    private final DeckActivity app;
    private final BoardTransport transport;
    private final SharedPreferences prefs;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService reads=Executors.newSingleThreadExecutor();
    private final ExecutorService commands=Executors.newSingleThreadExecutor();
    private final int surface, muted;
    private final LinearLayout root;
    private final Button[] tabs=new Button[3];
    private final GridLayout grid;
    private final TextView status;
    private AlertDialog dialog, prompt;
    private JSONObject data;
    private final java.util.Map<String,BoardDesign.Trend> history=new java.util.HashMap<>();
    private final Runnable expire=this::expireReadings;
    private void expireReadings(){
        history.clear();
        data=null;
        status.setText(t("Datos vencidos","Stale readings","Dados desatualizados"));
        draw();
    }
    private int page;
    private boolean closed, busy, usb;
    private String shape="";
    private long lastUsb;

    LivePanel(DeckActivity app,String wifi,boolean light) {
        this.app=app;
        transport=new BoardTransport(app,wifi,null);
        prefs=app.getSharedPreferences("deck",0);
        surface=light?0xffedf3fb:0xff222337;
        muted=light?0xff40536b:0xffb8c0da;
        root=new LinearLayout(app);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14),dp(10),dp(14),0);
        LinearLayout nav=new LinearLayout(app);
        String[] titles={t("En vivo","Live","Ao vivo"),t("Diagnóstico","Diagnostics","Diagnóstico"),t("Controles","Controls","Controles")};
        for(int i=0;i<tabs.length;i++){
            int target=i;
            Button b=tabs[i]=new Button(app);
            b.setAllCaps(false);
            b.setText(titles[i]);
            b.setTextSize(14);
            b.setPadding(0,0,0,0);
            b.setOnClickListener(v->select(target));
            nav.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        Button mixer=new Button(app);
        mixer.setText(t("Mezcla","Mixer","Mixagem"));
        mixer.setAllCaps(false);
        mixer.setPadding(0,0,0,0);
        mixer.setTextSize(14);
        mixer.setFilterTouchesWhenObscured(true);
        mixer.setOnClickListener(v->openMixer());
        nav.addView(mixer,new LinearLayout.LayoutParams(0,dp(48),1));
        root.addView(nav,-1,-2);
        status=text(13,muted);
        status.setPadding(dp(6),dp(5),dp(6),dp(6));
        root.addView(status,-1,-2);
        ScrollView scroll=new ScrollView(app);
        grid=new GridLayout(app);
        grid.setColumnCount(app.getResources().getConfiguration().screenWidthDp>=600?3:2);
        scroll.addView(grid,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }
    private int dp(int v){return app.dp(v);}
    private String t(String es,String en,String pt){return app.tr(es,en,pt);}
    private TextView text(int size,int color){
        TextView v=new TextView(app);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }
    private GradientDrawable fill(int color){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(12));
        return g;
    }
    void show(int initial) {
        dialog=app.dialog().setView(root).setNegativeButton(t("Cerrar","Close","Fechar"),null).create();
        dialog.setOnDismissListener(d->close());
        dialog.show();
        Window w=dialog.getWindow();
        android.util.DisplayMetrics m=app.getResources().getDisplayMetrics();
        w.setLayout(Math.min(dp(730),(int)(m.widthPixels*.97)),(int)(m.heightPixels*.94));
        status.setText(t("Comprobando conexión…","Checking connection…","Verificando conexão…"));
        select(initial);
        refresh();
    }
    void close(){
        if(closed)return;
        closed=true;
        main.removeCallbacksAndMessages(null);
        transport.close();
        reads.shutdownNow();
        commands.shutdownNow();
        if(prompt!=null)prompt.dismiss();
        if(dialog!=null && dialog.isShowing())dialog.dismiss();
    }
    private void select(int target){
        page=target;
        focus=-1;
        for(int i=0;i<tabs.length;i++){
            tabs[i].setBackground(fill(i==page?app.accent:0));
            tabs[i].setTextColor(i==page? (android.graphics.Color.luminance(app.accent)>.42?0xff081326:0xffffffff):app.ink);
            tabs[i].setSelected(i==page);
        }
        shape="";
        draw();
        ((ScrollView)grid.getParent()).scrollTo(0,0);
    }
    private boolean usbReady(){
        HttpURLConnection c=null;
        try {
            String pin=PcSession.fingerprint(app);
            if(pin.isEmpty())return false;
            c=PinnedPc.configure((javax.net.ssl.HttpsURLConnection)new URL(
                Connections.USB+"/api/system/build-info").openConnection(java.net.Proxy.NO_PROXY),pin);
            c.setConnectTimeout(900);
            c.setReadTimeout(1200);
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestMethod("GET");
            return c.getResponseCode()==200;
        }catch(IOException e){return false;}
        finally{if(c!=null)c.disconnect();}
    }
    private void refresh(){
        if(closed)return;
        if(!busy)transport.follow(app.boardRoute());
        reads.execute(()->{
            long start=SystemClock.elapsedRealtime();
            String message;
            JSONObject result=null;
            try {
                result=transport.live(null);
                message=(Connections.USB.equals(transport.route())?"USB":"Wi-Fi")+"  ·  HTTPS   "+(SystemClock.elapsedRealtime()-start)+" ms";
            }catch(BoardTransport.LoginRequired e){
                message=PcSession.linked(app)?t("Volvé a escanear el QR","Scan QR again","Leia o QR novamente"):t("Abrí Clásico para renovar tu sesión","Open Classic to renew your session","Abra Clássico para renovar sua sessão");
            }catch(IOException|JSONException|RuntimeException e){
                message=t("Sin respuesta de la PC · Reintentando","PC unavailable · Retrying","PC indisponível · Tentando novamente");
            }
            if(lastUsb==0 || start-lastUsb>12000){usb=usbReady();lastUsb=start;}
            JSONObject frame=result;
            String label=message;
            main.post(()->{
                if(closed)return;
                status.setText(label);
                data=frame;
                main.removeCallbacks(expire);
                if(frame==null) history.clear();
                else {
                    for(String key:new String[]{"cpu","ram","disk","rxMbps","txMbps","gpu","gpuC","otherDisk"})
                        history.computeIfAbsent(key,k->new BoardDesign.Trend()).add(frame.optDouble(key,Double.NaN));
                    main.postDelayed(expire,12000);
                }
                draw();
                main.postDelayed(this::refresh,frame==null?5000:3000);
            });
        });
    }
    private String pct(String key){return data.isNull(key)?"—":data.optInt(key)+"%";}
    private String value(String key){return data.isNull(key)?"—":data.optString(key);}
    private int index;
    private int focus=-1;
    private void metricCard(String title,String key){
        boolean rate=key.endsWith("Mbps");
        String value=rate?BoardDesign.rate(data.optDouble(key,Double.NaN)):pct(key);
        if(key.equals("gpuC")) value=BoardDesign.temperature(data.optInt(key,-1));
        card(title,value);
        LinearLayout box=(LinearLayout)grid.getChildAt(index-1);
        if(box.getChildCount()==2){
            View chart=new View(app){
                final android.graphics.Paint line=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(android.graphics.Canvas canvas){
                    BoardDesign.Trend series=history.get(key);
                    if(series==null)return;
                    double scale=rate?series.peak():key.equals("gpuC")?150:100;
                    line.setColor(app.accent);
                    line.setStrokeWidth(dp(2));
                    line.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                    float lastX=0,lastY=0;
                    boolean connect=false;
                    for(int i=0;i<series.size();i++){
                        double sample=series.at(i);
                        if(!Double.isFinite(sample)){connect=false;continue;}
                        float x=dp(2)+(getWidth()-dp(4))*(30-series.size()+i)/29f;
                        float y=dp(2)+(getHeight()-dp(4))*(1-(float)Math.min(1,sample/scale));
                        if(connect)canvas.drawLine(lastX,lastY,x,y,line);
                        else canvas.drawPoint(x,y,line);
                        lastX=x; lastY=y; connect=true;
                    }
                }
            };
            box.addView(chart,new LinearLayout.LayoutParams(-1,dp(focus<0?32:110)));
        }
        box.getChildAt(2).invalidate();
    }
    private void card(String title,String detail){
        LinearLayout box=(LinearLayout)grid.getChildAt(index);
        if(box==null){
            box=new LinearLayout(app);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setMinimumHeight(dp(74));
            box.setPadding(dp(13),dp(8),dp(10),dp(8));
            box.setBackground(fill(surface));
            box.setFilterTouchesWhenObscured(true);
            TextView caption=text(13,muted),v=text(page==0?19:15,app.ink);
            v.setTypeface(Typeface.DEFAULT_BOLD);
            box.addView(caption);
            box.addView(v);
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED),GridLayout.spec(index%grid.getColumnCount(),1f));
            lp.width=0;
            int gap=dp(4);
            lp.setMargins(gap,gap,gap,gap);
            grid.addView(box,lp);
        }
        int slot=index++;
        if(page==0 && data!=null) {
            boolean selected=slot==focus;
            box.setVisibility(focus<0 || selected?View.VISIBLE:View.GONE);
            ((TextView)box.getChildAt(1)).setTextSize(selected?28:19);
        }
        ((TextView)box.getChildAt(0)).setText(title);
        ((TextView)box.getChildAt(1)).setText(detail);
        if(page==0 && data!=null) {
            box.setOnClickListener(v->{ focus=focus==slot?-1:slot; draw(); });
            box.setFocusable(true);
            return;
        }
        box.setOnClickListener(null);
        box.setClickable(false);
        box.setFocusable(false);
    }
    private String state(boolean ok){return ok?t("Activo","Active","Ativo"):t("Inactivo","Inactive","Inativo");}
    private String when(String key){
        long ts=prefs.getLong(key,0);
        return ts==0?"—":java.text.DateFormat.getDateTimeInstance(3,3).format(new Date(ts));
    }
    private SeekBar volumeBar;
    private TextView level;
    private boolean moving;
    private void controls(){
        if(grid.getChildCount()==0){
            LinearLayout panel=new LinearLayout(app);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(16),dp(10),dp(16),dp(12));
            panel.setBackground(fill(surface));
            level=text(16,app.ink);
            panel.addView(level);
            volumeBar=new SeekBar(app);
            panel.addView(volumeBar,-1,dp(48));
            String name=t("Volumen PC","PC volume","Volume PC");
            volumeBar.setContentDescription(name);
            volumeBar.setFilterTouchesWhenObscured(true);
            volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){moving=true;}
                public void onProgressChanged(SeekBar b,int n,boolean user){
                    if(user)level.setText(name+" · "+n+"%");
                }
                public void onStopTrackingTouch(SeekBar b){
                    moving=false;
                    if(!closed && data!=null && !busy && b==volumeBar && app.isResumedForBoard()){
                        run(new JSONObject(java.util.Collections.singletonMap("action","volume:"+b.getProgress())));
                    }
                }
            });
            TextView title=text(16,app.ink);
            String light=t("Brillo del panel","Panel brightness","Brilho do painel");
            panel.addView(title);
            SeekBar brightness=new SeekBar(app);
            brightness.setContentDescription(light);
            brightness.setFilterTouchesWhenObscured(true);
            panel.addView(brightness,-1,dp(48));
            brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){}
                public void onProgressChanged(SeekBar b,int n,boolean user){
                    title.setText(light+" · "+(n==0?t("Sistema","System","Sistema"):Math.max(5,n)+"%"));
                    if(user){
                        prefs.edit().putInt("brightness",n).apply();
                        for(Window w:new Window[]{app.getWindow(),dialog.getWindow()}){
                            WindowManager.LayoutParams params=w.getAttributes();
                            params.screenBrightness=LocalAction.brightness(n);
                            w.setAttributes(params);
                        }
                    }
                }
            });
            title.setText(light+" · "+t("Sistema","System","Sistema"));
            brightness.setProgress(prefs.getInt("brightness",0));
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams(GridLayout.spec(0),GridLayout.spec(0,1f));
            lp.width=0;
            grid.addView(panel,lp);
        }
        if(!moving){
            level.setText(t("Volumen PC","PC volume","Volume PC")+" · "+(busy?"…":data==null?"—":pct("volume"))
                +(data!=null && data.optBoolean("muted")?t(" · Silencio"," · Muted"," · Mudo"):""));
            volumeBar.setEnabled(!busy && data!=null && !data.isNull("volume"));
            if(data!=null)volumeBar.setProgress(data.optInt("volume"));
        }
    }
    private void draw(){
        if(data==null)focus=-1;
        String next=page+"-"+(data!=null)+"-"+focus;
        if(!shape.equals(next)){grid.removeAllViews();shape=next;}
        if(page==2){grid.setColumnCount(1);controls();return;}
        moving=false;
        grid.setColumnCount(focus>=0?1:app.getResources().getConfiguration().screenWidthDp>=600?3:2);
        index=0;
        if(page==1){
            ConnectivityManager cm=app.getSystemService(ConnectivityManager.class);
            Network n=cm.getActiveNetwork();
            NetworkCapabilities caps=n==null?null:cm.getNetworkCapabilities(n);
            boolean wifi=caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            card("Wi-Fi",state(wifi));
            card("USB · HTTPS 8294",state(usb));
            card("GV Deck · HTTPS",state(data!=null));
            card("Wake-on-LAN",!prefs.contains("wakeAt")?
                (app.getString(R.string.wake_mac).isEmpty()?t("Sin configurar","Not configured","Não configurado"):t("Configurado","Configured","Configurado")):
                (prefs.getBoolean("wakeSent",false)?t("Enviado","Sent","Enviado"):t("Falló","Failed","Falhou"))+" · "+when("wakeAt"));
            NfcAdapter nfc=NfcAdapter.getDefaultAdapter(app);
            card("NFC · Experimental",nfc==null?t("No disponible","Unavailable","Indisponível"):state(nfc.isEnabled()));
            card(t("Última lectura NFC","Last NFC read","Última leitura NFC"),when("ndefAt"));
        } else if(data==null){
            card("GV Deck",t("Esperando datos","Waiting for data","Aguardando dados"));
        } else if(page==0){
            metricCard("CPU","cpu");
            metricCard("RAM","ram");
            card(t("Batería PC","PC battery","Bateria PC"),pct("battery"));
            card(t("Volumen","Volume","Volume"),data.optBoolean("muted")?t("Silencio","Muted","Mudo"):pct("volume"));
            card(t("Multimedia","Media","Mídia"),value("media")+" ›");
            View musicCard=grid.getChildAt(index-1);
            musicCard.setOnClickListener(v->media());
            musicCard.setFocusable(true);
            card(t("En primer plano","Foreground","Em primeiro plano"),value("app"));
            metricCard(t("Disco del sistema","System disk","Disco do sistema"),"disk");
            metricCard(t("↓ Entrada","↓ Incoming","↓ Entrada"),"rxMbps");
            metricCard(t("↑ Salida","↑ Outgoing","↑ Saída"),"txMbps");
            metricCard("GPU","gpu");
            metricCard("GPU °C","gpuC");
            metricCard(t("Otros discos · máximo","Other disks · highest","Outros discos · máximo"),"otherDisk");
        }
        while(grid.getChildCount()>index)grid.removeViewAt(grid.getChildCount()-1);
    }
    private void openMixer(){
        if(closed || busy || !app.isResumedForBoard())return;
        android.webkit.WebView view=new android.webkit.WebView(app);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        view.setFilterTouchesWhenObscured(true);
        android.webkit.WebSettings settings=view.getSettings();
        settings.setDomStorageEnabled(true);
        settings.setBlockNetworkLoads(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccess(false);
        settings.setJavaScriptEnabled(true);
        view.setWebChromeClient(new android.webkit.WebChromeClient(){
            @Override public boolean onJsConfirm(android.webkit.WebView source,String url,String message,android.webkit.JsResult result){
                if(closed || !app.isResumedForBoard()){result.cancel();return true;}
                app.dialog().setTitle(t("Confirmar acción","Confirm action","Confirmar ação"))
                    .setMessage(message)
                    .setPositiveButton(t("Ejecutar","Run","Executar"),(d,i)->result.confirm())
                    .setNegativeButton(android.R.string.cancel,(d,i)->result.cancel())
                    .setOnCancelListener(d->result.cancel()).show();
                return true;
            }
        });
        view.setWebViewClient(new android.webkit.WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView w,android.webkit.WebResourceRequest r){return true;}
        });
        AlertDialog popup=app.dialog().setView(view).create();
        prompt=popup;
        popup.setOnDismissListener(d->view.destroy());
        view.addJavascriptInterface(new Object(){
            @android.webkit.JavascriptInterface public void post(String action){
                main.post(()->{
                    if(closed || !popup.isShowing())return;
                    if("close".equals(action)){popup.dismiss();return;}
                    if(action!=null && action.matches("spectrum|weather:[\\p{L} .'-]{2,48}|(?:ytm:)?(?:info|(?:play|pause|previous|next):[A-F0-9]{64})")){
                        if(busy || !app.isResumedForBoard()){
                            view.evaluateJavascript("widgetResponse(null)",null);return;
                        }
                        busy=true;
                        commands.execute(()->{
                            JSONObject response=null;
                            try{response=transport.live(action);response.remove("devices");}
                            catch(IOException|JSONException|RuntimeException unavailable){/* Render unavailable without retrying commands. */}
                            String json=response==null?"null":response.toString();
                            main.post(()->{
                                busy=false;
                                if(!closed && popup.isShowing())view.evaluateJavascript("widgetResponse(JSON.parse("+JSONObject.quote(json)+"))",null);
                            });
                        });
                        return;
                    }
                    if(action==null || !action.matches("mixer|(?:mix:[A-F0-9]{64}|volume):(?:100|[0-9]{1,2})")
                        || busy || !app.isResumedForBoard()){
                        view.evaluateJavascript("receive(null)",null);return;
                    }
                    busy=true;
                    commands.execute(()->{
                        JSONObject result=null;
                        try{
                            if(!action.equals("mixer") && !transport.live(action).optBoolean("success"))throw new IOException();
                            JSONObject channels=transport.live("mixer");
                            result=new JSONObject().put("sessions",channels.getJSONArray("sessions"))
                                .put("live",transport.live(null)).put("route",Connections.USB.equals(transport.route())?"USB":"Wi-Fi");
                        }catch(IOException|JSONException|RuntimeException unavailable){result=null;}
                        String json=result==null?"null":result.toString();
                        main.post(()->{
                            busy=false;
                            if(!closed && popup.isShowing())view.evaluateJavascript("receive(JSON.parse("+JSONObject.quote(json)+"))",null);
                        });
                    });
                });
            }
        },"GVMix");
        try(java.io.InputStream in=app.getAssets().open("mixer.html");
            java.util.Scanner reader=new java.util.Scanner(in,"UTF-8")){
            String html=reader.useDelimiter("\\A").next();
            popup.show();
            // AlertDialog checks for native editors before the HTML inputs exist.
            // Allow the WebView to connect to the IME once the dialog is installed.
            popup.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            popup.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            view.requestFocus();
            popup.getWindow().setLayout((int)(app.getResources().getDisplayMetrics().widthPixels*.97),
                (int)(app.getResources().getDisplayMetrics().heightPixels*.94));
            view.loadDataWithBaseURL("https://mixer.invalid/",html,"text/html","UTF-8",null);
        }catch(IOException|RuntimeException bad){
            if(popup.isShowing())popup.dismiss();else view.destroy();
            Toast.makeText(app,t("Mezclador no disponible","Mixer unavailable","Mixagem indisponível"),Toast.LENGTH_SHORT).show();
        }
    }
    private void media(){
        if(closed || busy || data==null || !app.isResumedForBoard())return;
        busy=true;
        Toast.makeText(app,t("Consultando reproductor…","Loading player…","Consultando player…"),Toast.LENGTH_SHORT).show();
        commands.execute(()->{
            JSONObject info=null;
            try{info=transport.live("info");}
            catch(IOException|JSONException|RuntimeException e){/* Show a read failure, without replaying. */}
            JSONObject result=info;
            main.post(()->{
                busy=false;
                if(closed || !app.isResumedForBoard())return;
                if(result==null || !result.optBoolean("available")){
                    Toast.makeText(app,result==null?t("Sin respuesta","No response","Sem resposta"):
                        t("Conectá un reproductor en GV Deck de Windows","Connect a player in GV Deck on Windows",
                            "Conecte um player no GV Deck do Windows"),Toast.LENGTH_LONG).show();
                    return;
                }
                String key=result.optString("key");
                boolean playing=result.optBoolean("playing");
                java.util.List<String> labels=new java.util.ArrayList<>(), actions=new java.util.ArrayList<>();
                labels.add(playing?t("Pausa","Pause","Pausar"):t("Reproducir","Play","Reproduzir"));
                actions.add((playing?"pause:":"play:")+key);
                labels.add(t("Anterior","Previous","Anterior"));actions.add("previous:"+key);
                labels.add(t("Siguiente","Next","Próxima"));actions.add("next:"+key);
                JSONArray devices=result.optJSONArray("devices");
                if(devices!=null)for(int i=0;i<devices.length();i++){
                    JSONObject device=devices.optJSONObject(i);
                    if(device==null || device.optBoolean("isActive"))continue;
                    labels.add(t("Pasar a ","Transfer to ","Transferir para ")+device.optString("name"));
                    actions.add("device:"+key+":"+device.optString("key"));
                }
                String title=result.optString("title")+"  "+result.optString("artist");
                AlertDialog.Builder builder=app.dialog().setTitle(title.trim().isEmpty()?t("Multimedia","Media","Mídia"):title.trim());
                if(!result.isNull("cover"))try{
                    byte[] bytes=android.util.Base64.decode(result.optString("cover"),android.util.Base64.DEFAULT);
                    android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();
                    o.inJustDecodeBounds=true;
                    android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
                    if(o.outWidth>0 && o.outHeight>0 && o.outWidth<=512 && o.outHeight<=512){
                        android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                        if(bitmap!=null)builder.setIcon(new android.graphics.drawable.BitmapDrawable(app.getResources(),bitmap));
                    }
                }catch(IllegalArgumentException ignored){/* Optional thumbnail. */}
                prompt=builder.setItems(labels.toArray(new String[0]),(d,i)->{
                    java.util.Map<String,String> fields=new java.util.HashMap<>();
                    fields.put("action",actions.get(i));fields.put("name",labels.get(i));
                    JSONObject command=new JSONObject(fields);
                    confirm(command);
                }).setNegativeButton(android.R.string.cancel,null).show();
                prompt.getListView().setFilterTouchesWhenObscured(true);
            });
        });
    }
    private void confirm(JSONObject tool){
        if(busy || closed || data==null || !app.isResumedForBoard())return;
        prompt=app.dialog().setTitle(t("Confirmar","Confirm","Confirmar")+" · "+tool.optString("name"))
            .setMessage(t("Se ejecutará en tu PC.","This runs on your PC.","Será executado no PC."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Confirmar","Confirm","Confirmar"),(d,i)->run(tool)).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void run(JSONObject tool){
        if(closed || busy || data==null || !app.isResumedForBoard())return;
        busy=true;
        draw();
        commands.execute(()->{
            boolean accepted=false;
            try{accepted=transport.live(tool.optString("action")).optBoolean("success");}
            catch(IOException|JSONException|RuntimeException e){/* Ambiguous outcome. Never retry. */}
            boolean ok=accepted;
            main.post(()->{
                if(closed)return;
                busy=false;
                if(ok && data!=null && tool.optString("action").startsWith("volume:")){
                    try{data.put("volume",Integer.parseInt(tool.optString("action").substring(7)));}
                    catch(JSONException | NumberFormatException ignored){ /* next sample refreshes display */ }
                }
                draw();
                Toast.makeText(app,ok?t("Solicitud aceptada","Request accepted","Solicitação aceita"):
                    t("Sin confirmar. Revisá la PC.","Unconfirmed. Check PC.","Sem confirmação. Verifique o PC."),Toast.LENGTH_LONG).show();
            });
        });
    }
}
