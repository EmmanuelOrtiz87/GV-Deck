package app.gentlevanguard.deck;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

/** Origin-bound native board. No action is queued or retried across connections. */
final class NativeBoard extends LinearLayout {
    final Studio studio;
    private final DeckActivity app;
    private final SharedPreferences styles;
    private final String origin;
    private BoardDesign design;
    private final boolean defaultLight;
    private BoardTransport transport;
    private AlertDialog prompt;
    private String folder, lastHostFolder;
    private boolean sending, closed;
    private long lastPress;
    private JSONArray catalog;
    private List<String> draftOrder;
    private String picked;
    private TextView reorderHint;
    private void cancelOrder() { draftOrder=null; picked=null; reorderHint=null; }
    private final Map<String,List<JSONObject>> groups=new LinkedHashMap<>();
    private final Map<String,String> names=new LinkedHashMap<>();

    private String t(String es,String en,String pt) { return app.tr(es,en,pt); }
    private int dp(int n) { return app.dp(n); }

    static void brand(DeckActivity app, TextView title, boolean light) {
        title.setText("GentleVanguard");
        title.setTextSize(17);
        title.setTextColor(light ? 0xff0f172a : 0xffe8eef4);
        int icon = app.getResources().getIdentifier("gv_brand","drawable",app.getPackageName());
        Drawable logo = icon == 0 ? app.getApplicationInfo().loadIcon(app.getPackageManager()) : app.getDrawable(icon);
        logo.setBounds(0,0,app.dp(32),app.dp(32));
        title.setCompoundDrawablesRelative(logo,null,null,null);
        title.setCompoundDrawablePadding(app.dp(8));
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setTypeface(app.getResources().getFont(R.font.gv_poppins_bold));
        title.setLetterSpacing(0f);
        float x = title.getPaint().measureText("Gentle");
        float end = title.getPaint().measureText("GentleVanguard");
        int ink = title.getCurrentTextColor();
        title.getPaint().setShader(new LinearGradient(x-1,0,end,0,
            new int[]{ink, ink, 0xff6e4deb, 0xff7b63e8, 0xff06b6d4},
            new float[]{0f,.005f,.02f,.52f,1f},Shader.TileMode.CLAMP));
    }

    NativeBoard(DeckActivity owner, String wifi, boolean bright) {
        super(owner);
        app=owner;
        studio=new Studio(app,this);
        styles=app.getSharedPreferences("boardStyles",0);
        origin=wifi;
        defaultLight=bright;
        design=new BoardDesign(styles.getInt("theme",bright ? 3 : 0),styles.getInt("columns",0),styles.getInt("motion",0));
        base=design;
        setOrientation(VERTICAL);
        setClickable(true);
        setPadding(dp(8),0,dp(8),dp(4));
        background();
    }

    private void background() {
        Drawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{design.colors[1],design.colors[0]});
        String back=studio.resolve(folder,null).optString("back","");
        if(back.startsWith("#")){setBackgroundColor(Studio.color(back,design.colors[0]));return;}
        Bitmap photo=back.isEmpty()?app.photos.get(DeckPhotos.BOARD,b->{if(!closed)background();}):studio.photo(back);
        setBackground(photo==null?gradient:new DeckSurface(gradient,photo,0,0,0,dp(1)));
    }
    void refreshPhoto(){background();redraw();}
    private void photoControls(LinearLayout form,String key){
        boolean board=DeckPhotos.BOARD.equals(key);
        LinearLayout row=new LinearLayout(app);
        Button choose=control(DeckPhotos.MOSAIC.equals(key)?t("Mosaico","Mosaic","Mosaico"):board?t("Fondo del panel","Board wallpaper","Fundo do painel"):
            t("Imagen del botón","Button image","Imagem do botão"));
        choose.setTextColor(app.ink);
        choose.setOnClickListener(v->{dismissPrompt();app.pickPhoto(key);});
        row.addView(choose,new LayoutParams(0,-1,1));
        Button aurora=control("Aurora");
        aurora.setTextColor(app.ink);
        aurora.setOnClickListener(v->{dismissPrompt();app.photos.aurora(key);});
        row.addView(aurora,-2,-1);
        if(app.photos.exists(key)){
            Button clear=control(t("Quitar","Remove","Remover"));
            clear.setTextColor(app.ink);
            clear.setOnClickListener(v->{dismissPrompt();app.photos.change(key,null);});
            row.addView(clear,-2,-1);
        }
        form.addView(row,-1,dp(48));
    }

    private boolean pendingDesign;
    void openDesignWhenReady() {
        if(catalog==null) pendingDesign=true;
        else designDialog();
    }

    BoardTransport channel(){return transport;}
    String route(){return transport==null ? origin : transport.route();}
    void start() {
        if (closed || transport!=null) return;
        status(t("Conectando…","Connecting…","Conectando…"));
        transport=new BoardTransport(app,origin,new BoardTransport.Listener() {
            private boolean active() { return !closed && generation==session; }
            private final int generation=session;
            private String lastRoute=origin;
            public void catalog(String current,JSONArray entries) {
                if(!active()) return;
                if(!lastRoute.equals(route())){
                    lastRoute=route();
                    Toast.makeText(app,t("Reconectado por ","Reconnected via ","Reconectado por ")+
                        (Connections.USB.equals(lastRoute)?"USB":"Wi-Fi"),Toast.LENGTH_SHORT).show();
                }
                if(Objects.equals(current,lastHostFolder) && NativeBoard.this.catalog!=null &&
                    NativeBoard.this.catalog.toString().equals(entries.toString())) return;
                if(!Objects.equals(current,lastHostFolder)) folder=lastHostFolder=current;
                cancelOrder();
                stopMacro();NativeBoard.this.catalog=entries;
                dismissPrompt();
                redraw();
                if(pendingDesign && catalog!=null) {
                    pendingDesign=false;
                    designDialog();
                }
            }
            public void offline(String message) {
                if(!active()) return;
                stopMacro();if(sending) result(false);
                status(message);
            }
            public void result(boolean ok) {
                if(!active()) return;
                sending=false;
                if(playing!=null){
                    List<JSONObject> run=playing;
                    if(ok){postDelayed(()->macroStep(run),nextStep==run.size()?50:1000);return;}
                    stopMacro();
                }
                Toast.makeText(app,ok ? t("Solicitud aceptada","Request accepted","Solicitação aceita")
                    : t("Sin confirmar. Revisá la PC.","Unconfirmed. Check the PC.","Sem confirmação. Verifique o PC."),
                    Toast.LENGTH_SHORT).show();
            }
        });
        // A pause can tear down the stream while this board stays alive.
        // Resume only its current folder, never replay a manual selection or tap.
        transport.start(folder);studio.resume();
    }
    private BoardDesign base;
    private String activeRule="";
    private boolean touching;
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN) touching=true;
        if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) touching=false;
        return super.dispatchTouchEvent(event);
    }
    private Set<String> rules() {
        return new TreeSet<>(styles.getStringSet("focusApps",Collections.emptySet()));
    }
    boolean canRefresh(){
        return !closed && catalog!=null && !touching && !sending && draftOrder==null && hasWindowFocus()
            && app.isResumedForBoard() && (prompt==null||!prompt.isShowing());
    }
    private String matched="",returnTo="";
    private int temporaryPress,temporaryLight;
    private float previousLight;
    private void setTemporaryLight(int value){
        if(temporaryLight==value)return;
        android.view.Window w=app.getWindow();
        android.view.WindowManager.LayoutParams p=w.getAttributes();
        if(temporaryLight==0)previousLight=p.screenBrightness;
        else if(p.screenBrightness!=LocalAction.brightness(temporaryLight))previousLight=p.screenBrightness;
        temporaryLight=value;
        p.screenBrightness=value==0?previousLight:LocalAction.brightness(value);
        w.setAttributes(p);
    }
    private final BoardDesign.Sequence sequence=new BoardDesign.Sequence();
    private void focus(JSONObject data) {
        if(data==null || data.isNull("app"))sequence.reset();
        if(touching || sending || draftOrder!=null
            || !hasWindowFocus() || (prompt!=null && prompt.isShowing())) return;
        String process=data==null || data.isNull("app")?"":BoardDesign.process(data.optString("app"));
        JSONObject automation=studio.automation(process);
        String dest=automation.optString("folder");
        boolean matches=false;
        if(data!=null)switch(automation.optInt("condition")){
            case 0: matches=true;break;
            case 1: matches=data.optBoolean("muted");break;
            case 2: matches=!data.isNull("muted") && !data.optBoolean("muted");break;
            case 3: matches=data.optString("media").startsWith("▶");break;
            case 4: matches=data.optInt("cpu")>=80;break;
            case 5: matches=data.optInt("ram")>=80;break;
        }
        int step=sequence.step(process+"|"+automation.toString(),matches && groups.containsKey(dest),
            automation.optInt("delay"),automation.optInt("after"),android.os.SystemClock.elapsedRealtime());
        if(step==0)dest="";
        else if(step==2 && groups.containsKey(automation.optString("then")))dest=automation.optString("then");
        int light=automation.optInt("light"),feedback=automation.optInt("feedback");
        setTemporaryLight(!dest.isEmpty() && light>=5 && light<=100?light:0);
        int before=temporaryPress;
        temporaryPress=!dest.isEmpty() && feedback>=1 && feedback<=4?feedback:0;
        if(!matched.equals(dest)){
            if(matched.isEmpty())returnTo=folder;
            matched=dest;
            String next=dest.isEmpty()?returnTo:dest;
            if(groups.containsKey(next) && !next.equals(folder)){choose(next);return;}
        }
        String rule=rules().contains(process)?process:"";
        if(rule.equals(activeRule) && before==temporaryPress) return;
        activeRule=rule;
        design=rule.isEmpty()?base:BoardDesign.unpack(styles.getInt("focus:"+rule,-1),base);
        background();
        redraw();
    }
    private void startSampler() {
        if(sampler!=null) return;
        sampler=java.util.concurrent.Executors.newSingleThreadExecutor();
        post(refresh);
    }
    private void ruleDialog(BoardDesign selected) {
        dismissPrompt();
        LinearLayout content=new LinearLayout(app);
        content.setOrientation(VERTICAL);
        content.setPadding(dp(20),dp(8),dp(20),dp(8));
        TextView hint=new TextView(app);
        hint.setTextColor(app.ink);
        hint.setText(t("Este diseño se aplicará mientras la app esté al frente en Windows. Tocá una regla para quitarla.",
            "Use this design while the app is in front on Windows. Tap a rule to remove it.",
            "Use este design com o app em primeiro plano no Windows. Toque numa regra para removê-la."));
        content.addView(hint);
        EditText entry=new EditText(app.dialog().getContext());
        entry.setSingleLine();
        entry.setHint("chrome.exe");
        content.addView(entry);
        Set<String> saved=rules();
        for(String id:saved) {
            Button row=control(id+"   ×");
            row.setTextColor(app.ink);
            row.setOnClickListener(v->{
                dismissPrompt();
                prompt=app.dialog().setTitle(t("Quitar regla","Remove rule","Remover regra")+" · "+id)
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(android.R.string.ok,(d,i)->{
                        saved.remove(id);
                        styles.edit().putStringSet("focusApps",saved).remove("focus:"+id).apply();
                        if(id.equals(activeRule)){activeRule="";design=base;background();}
                        redraw();
                    }).show();
            });
            content.addView(row,-1,dp(48));
        }
        ScrollView scroll=new ScrollView(app);
        scroll.addView(content);
        AlertDialog dialog=prompt=app.dialog().setTitle(t("Diseño por aplicación","Design by app","Design por aplicativo"))
            .setView(scroll).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Vincular","Link","Vincular"),null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String id=BoardDesign.process(entry.getText().toString());
            if(id.isEmpty() || (!saved.contains(id) && saved.size()>=24)){
                entry.setError(t("Revisá el nombre. Máximo 24 reglas.","Check the name. Limit 24 rules.","Confira o nome. Máximo de 24 regras."));
                return;
            }
            saved.add(id);
            styles.edit().putStringSet("focusApps",saved).putInt("focus:"+id,selected.pack()).apply();
            if(id.equals(activeRule)){design=selected;background();}
            dialog.dismiss();
            redraw();
        });
        BoardTransport source=transport;
        if(source!=null) new Thread(()->{
            try {
                String current=BoardDesign.process(source.live(null).optString("app",""));
                app.runOnUiThread(()->{
                    if(dialog.isShowing() && entry.length()==0 && !current.isEmpty())entry.setText(current);
                });
            } catch(java.io.IOException | JSONException unavailable) { /* Manual entry remains available. */ }
        },"GV-focus").start();
    }
    private final Map<TextView,String> indicators=new LinkedHashMap<>();
    private java.util.concurrent.ExecutorService sampler;
    private final Runnable expire=()->display(null);
    private void clearIndicators() {
        removeCallbacks(expire);
        removeCallbacks(refresh);
        if(sampler!=null) sampler.shutdownNow();
        sampler=null;
        indicators.clear();
    }
    private final Runnable refresh=new Runnable() {
        public void run() {
            if(closed || transport==null || sampler==null) return;
            BoardTransport source=transport;
            java.util.concurrent.ExecutorService worker=sampler;
            worker.execute(()->{
                JSONObject value=null;
                try { value=source.live(null); }
                catch(java.io.IOException | JSONException unavailable) { /* Clear stale readings below. */ }
                JSONObject snapshot=value;
                app.runOnUiThread(()->{
                    if(worker!=sampler || source!=transport || closed) return;
                    removeCallbacks(expire);
                    display(snapshot);
                    focus(snapshot);
                    if(worker!=sampler) return;
                    postDelayed(expire,12000);
                    postDelayed(this,snapshot==null?5000:studio.hasProfiles()?1250:3000);
                });
            });
        }
    };
    private void display(JSONObject data) {
        indicators.forEach((badge,metric)->{
            int value=data==null?-1:data.optInt(metric,-1);
            String title=metric.equals("battery")?"▰":metric.equals("volume")?"♪":metric.toUpperCase(Locale.ROOT);
            String reading=value<0 || value>100?"—":value+"%";
            if(metric.equals("volume") && data!=null && data.optBoolean("muted")) reading=t("Mudo","Mute","Mudo");
            if(metric.equals("media")){title="";reading=data==null||data.isNull("media")?"—":data.optString("media").startsWith("▶")?"▶ Play":"Ⅱ";}
            if(metric.equals("app")){title="";reading=data==null||data.isNull("app")?"—":data.optString("app");}
            if(metric.equals("route")){title="";reading=data==null?"—":Connections.USB.equals(route())?"USB":"Wi-Fi";}
            if(metric.equals("disk")) title=t("Disco","Disk","Disco");
            if(metric.equals("otherDisk")) title=t("Otros","Others","Outros");
            if(metric.equals("gpuC")){title="GPU";reading=BoardDesign.temperature(value);}
            if(metric.endsWith("Mbps")){
                title=metric.equals("rxMbps")?"↓":"↑";
                reading=BoardDesign.rate(data==null?Double.NaN:data.optDouble(metric,Double.NaN));
                value=-1;
            }
            badge.setText((title+" "+reading).trim());
            GradientDrawable fill=new GradientDrawable();
            fill.setColor(BoardDesign.accent(metric,value));
            fill.setCornerRadius(dp(10));
            badge.setBackground(fill);
            View key=((FrameLayout)badge.getParent()).getChildAt(0);
            key.setContentDescription(badge.getTag()+" · "+metricLabels()[Arrays.asList(BoardDesign.METRICS).indexOf(metric)]+" "+reading);
        });
    }
    private String[] metricLabels() {
        return new String[]{t("Ninguno","None","Nenhum"),"CPU","RAM",t("Batería PC","PC battery","Bateria PC"),t("Volumen","Volume","Volume"),t("Reproducción","Playback","Reprodução"),"App",t("Conexión","Connection","Conexão"),
            t("Ocultar","Hide","Ocultar"),t("Disco del sistema","System disk","Disco do sistema"),
            t("Red · entrada","Network · in","Rede · entrada"),t("Red · salida","Network · out","Rede · saída"),
            "GPU","GPU °C",t("Otros discos · máximo","Other disks · highest","Outros discos · máximo")};
    }
    private void addIndicator(FrameLayout cell,String key,View tile) {
        int chosen=studio.resolve(folder,key).optInt("metric",0);
        String metric=BoardDesign.metric(chosen==0?styles.getInt("metric:"+key,0):chosen);
        if(metric.isEmpty()) return;
        TextView badge=new TextView(app);
        badge.setTag(tile.getContentDescription());badge.setSingleLine(true);badge.setEllipsize(android.text.TextUtils.TruncateAt.END);badge.setMaxWidth(dp(99));
        badge.setTextSize(10);
        badge.setTextColor(0xff09172a);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(6),dp(2),dp(6),dp(2));
        badge.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin=dp(3);
        cell.addView(badge,lp);
        indicators.put(badge,metric);
        startSampler();
        display(null);
    }

    private int session;
    private void dismissPrompt() {
        if(prompt!=null) prompt.dismiss();
        prompt=null;
    }
    void stop() {
        stopMacro();
        setTemporaryLight(0);temporaryPress=0;
        studio.pause();sequence.reset();clearIndicators();
        session++;
        cancelOrder();
        dismissPrompt();
        if(transport!=null) transport.close();
        transport=null;
        catalog=null;
        sending=false;
    }
    void close() {
        closed=true;
        studio.close();
        stop();
    }
    private void status(String message) {
        setTemporaryLight(0);temporaryPress=0;
        dismissPrompt();
        cancelOrder();
        catalog=null;
        clearIndicators();
        removeAllViews();
        TextView text = new TextView(app);
        text.setText(message);
        text.setTextSize(16);
        text.setTextColor(design.colors[4]);
        text.setGravity(Gravity.CENTER);
        addView(text,new LayoutParams(-1,0,1));
        Button classic=settingsButton();
        addView(classic,-1,dp(56));
    }
    private Button settingsButton() {
        Button button=control(t("Ajustes","Settings","Ajustes"));
        button.setOnClickListener(v->{if(!sending && !closed) app.returnToSettings();});
        button.setOnLongClickListener(v->{ manageTaps(); return true; });
        return button;
    }
    private void redraw() {
        if(closed || catalog==null) return;
        try { render(catalog); }
        catch (JSONException bad) { status(t("Panel no disponible","Deck unavailable","Painel indisponível")); }
    }

    @Override protected void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        dismissPrompt();
        redraw();
    }

    // Intercept before child buttons can turn a horizontal gesture into a click.
    private float downX,downY;
    private boolean swipe,blocked;
    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        if(catalog==null || draftOrder!=null) return false;
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX=event.getX(); downY=event.getY(); swipe=false; blocked=false; break;
            case MotionEvent.ACTION_POINTER_DOWN:
                blocked=true; swipe=true; return true;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                float dx=event.getX()-downX,dy=event.getY()-downY;
                if(Math.abs(dx)>dp(14) && Math.abs(dx)>1.5f*Math.abs(dy)) {
                    swipe=true;
                    return true;
                }
                if(Math.abs(dy)>dp(14)) blocked=true;
                // A vertical drag can stay inside a tall key when there is nothing to scroll.
                if(blocked && event.getActionMasked()==MotionEvent.ACTION_UP) return true;
                break;
        }
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        if(!swipe) return super.onTouchEvent(event);
        if(event.getPointerCount()!=1) blocked=true;
        if(event.getActionMasked()==MotionEvent.ACTION_UP && !blocked && !sending && catalog!=null) {
            int step=BoardDesign.swipe(event.getX()-downX,event.getY()-downY,getResources().getDisplayMetrics().density);
            List<String> ids=new ArrayList<>(groups.keySet());
            int index=ids.indexOf(folder)+step;
            if(step!=0 && index>=0 && index<ids.size()) {
                choose(ids.get(index));
            }
        }
        return true;
    }

    private void choose(String id) {
        if(closed || sending || transport==null || catalog==null || id.equals(folder)) return;
        folder=id;
        background();redraw();
        transport.select(id);
    }

    private Button control(String text) {
        Button button=new Button(app);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(design.colors[4]);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setSingleLine();
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(6),0,dp(6),0);
        return button;
    }

    private void render(JSONArray list) throws JSONException {
        groups.clear();
        names.clear();
        boolean light=design.theme==3;
        if (list.length()>256) throw new JSONException("catalog");
        for(int i=0;i<list.length();i++) {
            JSONObject entry=list.getJSONObject(i);
            String key=entry.getString("key");
            if(!key.matches("b/[a-fA-F0-9-]{36}/[a-fA-F0-9-]{36}")) continue;
            String id=key.split("/")[1];
            groups.computeIfAbsent(id,ignored->new ArrayList<>()).add(entry);
            names.put(id,entry.getString("label").split(" · ",2)[0]);
        }
        if(groups.isEmpty()) throw new JSONException("empty");
        if(!groups.containsKey(folder)) folder=groups.keySet().iterator().next();
        removeAllViews();
        LinearLayout bar=new LinearLayout(app);
        TextView mark=new TextView(app);
        if(styles.getBoolean("title",false) && draftOrder==null){
        brand(app,mark,light);
        if(draftOrder==null && getResources().getConfiguration().screenWidthDp < 680) {
            mark.setText("GentleVanguard  ·  GV Deck");
            mark.setTextSize(14);
            mark.setGravity(Gravity.CENTER);
            addView(mark,-1,dp(36));
        }
        if(getResources().getConfiguration().screenWidthDp>=680) bar.addView(mark,-2,-1);
        if (draftOrder==null && getResources().getConfiguration().screenWidthDp >= 680) {
            TextView context = new TextView(app);
            context.setText("GV Deck");
            context.setTextColor(light ? 0xff415372 : 0xffb1bfd6);
            context.setPadding(dp(12),0,0,0);
            context.setGravity(Gravity.CENTER_VERTICAL);
            bar.addView(context,-2,-1);
        }
        }
        if(draftOrder!=null) {
            TextView hint=reorderHint=new TextView(app);
            hint.setGravity(Gravity.CENTER);
            hint.setTextColor(design.colors[4]);
            hint.setText(picked==null ? t("Arrastrá o tocá dos teclas","Drag or tap two keys","Arraste ou toque duas teclas")
                : t("Elegí el destino","Pick a target","Escolha o destino"));
            bar.addView(hint,new LayoutParams(0,-1,1));
            Button cancel=control(t("Cancelar","Cancel","Cancelar"));
            cancel.setOnClickListener(v->{ cancelOrder(); redraw(); });
            bar.addView(cancel,-2,-1);
            Button save=control(t("Guardar","Save","Salvar"));
            save.setOnClickListener(v->{
                if(draftOrder==null) return;
                styles.edit().putBoolean("windows",false).putString("order:"+folder,String.join(",",draftOrder)).apply();
                cancelOrder();
                redraw();
            });
            bar.addView(save,-2,-1);
        } else addControls(bar);
        addView(bar,-1,dp(48));
        renderGrid();
        if(draftOrder==null && (!rules().isEmpty() || studio.hasProfiles() || !matched.isEmpty())) startSampler();
    }

    // A macro is a local list of already approved keys, never a list of commands.
    private AlertDialog runningMacro;
    private List<JSONObject> playing;
    private int nextStep;
    private String runRoute;
    private void stopMacro(){
        playing=null;
        AlertDialog old=runningMacro;
        runningMacro=null;
        if(old!=null)old.dismiss();
    }
    private String macroName(JSONObject entry){
        JSONObject art=entry.optJSONObject("artwork");
        String name=art==null?"":art.optString("ActionTitle","");
        if(name.isEmpty() && art!=null)name=art.optString("Title","");
        return name;
    }
    private boolean allowedStep(JSONObject entry){
        String key=entry.optString("key"),action=entry.optString("window");
        return key.startsWith("b/"+folder+"/") && !macroName(entry).isEmpty() &&
            !"close".equals(action) && direct(key,entry.optString("digest"),action);
    }
    private String macroId(){return "macro25:"+PcSession.fingerprint(app)+":"+folder;}
    private void macros(){
        if(closed||sending||catalog==null||playing!=null)return;
        List<JSONObject> steps=new ArrayList<>();
        String saved=styles.getString(macroId(),"");
        if(!saved.isEmpty()){
            for(String pair:saved.split(",")){
                JSONObject found=null;
                for(JSONObject e:groups.get(folder))
                    if(allowedStep(e)&&pair.equals(e.optString("key")+"@"+e.optString("digest")))found=e;
                if(found==null || steps.size()>=6){
                    Toast.makeText(app,"Revisá las teclas y sus permisos. La macro guardada cambió.",Toast.LENGTH_LONG).show();
                    steps.clear();break;
                }
                steps.add(found);
            }
        }
        macroEditor(steps);
    }
    private void macroEditor(List<JSONObject> steps){
        List<JSONObject> choices=new ArrayList<>();
        List<String> labels=new ArrayList<>();
        for(JSONObject entry:groups.get(folder))if(allowedStep(entry)){
            choices.add(entry);labels.add(macroName(entry));
        }
        LinearLayout body=new LinearLayout(app);
        body.setOrientation(VERTICAL);body.setPadding(dp(18),dp(5),dp(18),0);
        TextView list=new TextView(app.dialog().getContext());
        list.setTextSize(15);
        StringBuilder summary=new StringBuilder();
        for(JSONObject item:steps)summary.append(summary.length()==0?"":" → ").append(macroName(item));
        list.setText(steps.isEmpty()?"Elegí hasta seis teclas con Un toque. Se ejecutarán en orden, con un segundo entre pasos.":summary.toString());

        body.addView(list);
        LinearLayout tools=new LinearLayout(app);
        Button add=control("+ Paso"),undo=control("Quitar último"),save=control("Guardar");
        for(Button b:new Button[]{add,undo,save})tools.addView(b,new LayoutParams(0,dp(46),1));
        body.addView(tools);
        AlertDialog editor=prompt=app.dialog().setTitle("Macros · "+names.get(folder)).setView(body)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton("Ejecutar",(d,i)->{
                if(steps.isEmpty()||closed||sending||transport==null||playing!=null)return;
                playing=new ArrayList<>(steps);nextStep=0;runRoute=route();
                runningMacro=app.dialog().setTitle("Macro en curso").setMessage("Preparando…")
                    .setNegativeButton("Detener",(cancel,which)->stopMacro())
                    .setOnCancelListener(cancel->stopMacro()).show();
                List<JSONObject> run=playing;postDelayed(()->macroStep(run),350);
            }).show();
        Button run=editor.getButton(AlertDialog.BUTTON_POSITIVE);
        run.setFilterTouchesWhenObscured(true);
        run.setEnabled(!steps.isEmpty());
        add.setEnabled(!choices.isEmpty()&&steps.size()<6);
        add.setOnClickListener(v->{
            editor.dismiss();
            prompt=app.dialog().setTitle("Agregar paso").setItems(labels.toArray(new String[0]),(d,i)->{
                steps.add(choices.get(i));macroEditor(steps);
            }).setNegativeButton(android.R.string.cancel,(d,i)->macroEditor(steps)).show();
        });
        undo.setEnabled(!steps.isEmpty());
        undo.setOnClickListener(v->{editor.dismiss();steps.remove(steps.size()-1);macroEditor(steps);});
        save.setOnClickListener(v->{
            List<String> ids=new ArrayList<>();
            for(JSONObject e:steps)ids.add(e.optString("key")+"@"+e.optString("digest"));
            styles.edit().putString(macroId(),String.join(",",ids)).apply();
            editor.dismiss();Toast.makeText(app,steps.isEmpty()?"Macro eliminada":"Macro guardada para esta botonera",Toast.LENGTH_SHORT).show();
        });
    }
    private void macroStep(List<JSONObject> run){
        if(playing!=run)return;
        if(nextStep>=run.size()){stopMacro();Toast.makeText(app,"Macro completada",Toast.LENGTH_SHORT).show();return;}
        JSONObject step=run.get(nextStep);
        if(closed||sending||transport==null||!Objects.equals(runRoute,route())||
           !app.isResumedForBoard()||!runningMacro.isShowing()||!runningMacro.getWindow().getDecorView().hasWindowFocus()||
           !allowedStep(step)||!groups.get(folder).contains(step)){
            stopMacro();return;
        }
        nextStep++;
        runningMacro.setMessage(nextStep+" / "+run.size()+" · "+macroName(step));
        press(step.optString("key"),step.optString("digest"));
        if(!sending)stopMacro();
    }

    private void addControls(LinearLayout bar) {
        Button select=control((activeRule.isEmpty()?"":activeRule+" · ")+names.get(folder)+"  ▾");
        bar.addView(select,new LayoutParams(0,-1,1));
        select.setOnClickListener(v->{
            String[] ids=groups.keySet().toArray(new String[0]);
            prompt=app.dialog().setItems(names.values().toArray(new String[0]),(d,i)->{
                choose(ids[i]);
            }).show();
        });
        Button macros=control("Macros");
        macros.setOnClickListener(v->macros());
        bar.addView(macros,-2,-1);
        Button live=control(t("Vivo","Live","Ao vivo"));
        live.setContentDescription(t("Indicadores en vivo","Live indicators","Indicadores ao vivo"));
        GradientDrawable pill=new GradientDrawable();
        pill.setCornerRadius(dp(16));
        pill.setColor((design.colors[4]&0xffffff)|0x1f000000);
        live.setBackground(pill);
        live.setOnClickListener(v->{ if(!sending && !closed) app.openLive(); });
        LayoutParams chip=new LayoutParams(-2,dp(34));
        chip.gravity=Gravity.CENTER_VERTICAL;
        live.setMinimumWidth(dp(48));
        bar.addView(live,chip);
        Button customize=control(t("Diseño","Design","Design")+" ▾");
        customize.setContentDescription(t("Diseño","Design","Design"));
        customize.setOnClickListener(v->openStudio());
        bar.addView(customize,-2,-1);
        bar.addView(settingsButton(),-2,-1);
    }

    void applyStudio(boolean title){
        styles.edit().putBoolean("title",title).apply();
        refreshPhoto();
    }
    private void openStudio(){
        if(catalog==null||sending)return;
        try{
            JSONArray list=new JSONArray();
            Map<Integer,String> icons=new HashMap<>();
            int budget=1700000;
            for(int i=0;i<catalog.length();i++){
                JSONObject e=catalog.getJSONObject(i);
                String key=e.getString("key");
                String[] parts=key.split("/");
                if(parts.length!=3||!names.containsKey(parts[1]))continue;
                JSONObject art=e.optJSONObject("artwork");
                String title=art==null?"":art.optString("Title","");
                if(title.isEmpty()&&art!=null)title=art.optString("ActionTitle","");
                if(title.isEmpty())title=e.optString("window","");
                if(title.isEmpty())title=e.getString("label");
                JSONObject item=new JSONObject().put("key",key).put("name",title).put("group",names.get(parts[1]))
                    .put("protected",java.util.Arrays.asList("close","minimize","maximize").contains(e.optString("window"))).put("width",e.optInt("width",1)).put("height",e.optInt("height",1)).put("x",e.optInt("x")).put("y",e.optInt("y")).put("cols",e.optInt("columns",5)).put("rows",e.optInt("rows",3));
                int id=getResources().getIdentifier("board_"+parts[2].replace("-","").toLowerCase(Locale.ROOT),"drawable",app.getPackageName());
                Bitmap dynamic=art==null?null:transport.icon(art.optString("Icon",""));
                if((dynamic!=null||id!=0)&&budget>0){
                    String img=dynamic!=null?Studio.encode(dynamic,true):icons.computeIfAbsent(id,n->Studio.encode(Studio.logo(app.getDrawable(n),false),true));
                    budget-=img.length();if(budget>=0)item.put("icon",img);
                }
                list.put(item);
            }
            studio.open(list,folder,styles.getBoolean("title",false),styles.getBoolean("fit",true),
                styles.getBoolean("depth",true)?styles.getInt("finish",1)+1:0,this::designDialog);
        }catch(JSONException bad){Toast.makeText(app,"Diseño no disponible",Toast.LENGTH_SHORT).show();}
    }

    private Bitmap mosaic;
    private MatrixGrid matrix;
    private boolean mirrored;
    private final class MatrixGrid extends ViewGroup {
        final int cols;
        int rows;
        final List<Rect> cells=new ArrayList<>();
        MatrixGrid(int cols,int rows){super(app);this.cols=cols;this.rows=rows;}
        void place(View child,int x,int y,int w,int h){
            cells.add(new Rect(x,y,x+w,y+h));
            addView(child,new ViewGroup.LayoutParams(-1,-1));
        }
        @Override protected void onMeasure(int width,int height){
            int w=MeasureSpec.getSize(width);
            int h=resolveSize(dp(68)*rows,height);
            setMeasuredDimension(w,h);
            for(int i=0;i<cells.size();i++){
                Rect r=cells.get(i);
                getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w*r.right/cols-w*r.left/cols,MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h*r.bottom/rows-h*r.top/rows,MeasureSpec.EXACTLY));
            }
        }
        @Override protected void onLayout(boolean changed,int l,int t,int right,int bottom){
            for(int i=0;i<cells.size();i++){
                Rect r=cells.get(i);
                getChildAt(i).layout(getWidth()*r.left/cols,getHeight()*r.top/rows,
                    getWidth()*r.right/cols,getHeight()*r.bottom/rows);
            }
        }
    }

    private void renderGrid() throws JSONException {
        clearIndicators();
        List<JSONObject> entries=groups.get(folder);
        entries.sort(Comparator.comparingInt(e->position(e.optString("label"))));
        JSONObject first=entries.get(0);
        int cols=first.optInt("columns"),rows=first.optInt("rows");
        mirrored=draftOrder==null && styles.getBoolean("windows",true)
            && cols>0 && rows>0 && cols<=32 && rows<=32 && cols*rows<=256;
        boolean[] filled=new boolean[mirrored?cols*rows:0];
        if(mirrored)for(JSONObject e:entries){
            if(!BoardDesign.reserve(filled,cols,e.optInt("x",-1),e.optInt("y",-1),e.optInt("width",1),e.optInt("height",1))){
                mirrored=false;break;
            }
        }
        background();
        String surface=studio.resolve(folder,null).optString("face","");
        mosaic=surface.isEmpty()?app.photos.get(DeckPhotos.MOSAIC,b->{if(!closed)redraw();}):studio.photo(surface);
        ScrollView scroll=new ScrollView(app);
        scroll.setFillViewport(true);
        addView(scroll,-1,-1);
        if(mirrored){
            matrix=new MatrixGrid(cols,rows);
            boolean[] custom=new boolean[cols*rows];
            List<int[]> cells=new ArrayList<>();
            for(JSONObject e:entries){
                JSONArray cell=studio.resolve(folder,e.getString("key")).optJSONArray("cell");
                int x=e.getInt("x"),y=e.getInt("y"),w=e.optInt("width",1),h=e.optInt("height",1);
                if(cell!=null){
                    if(cell.length()!=4)break;
                    x=cell.optInt(0,-1);y=cell.optInt(1,-1);w=cell.optInt(2,-1);h=cell.optInt(3,-1);
                }
                if(!BoardDesign.reserve(custom,cols,x,y,w,h))break;
                cells.add(new int[]{x,y,w,h});
            }
            for(int i=0;i<entries.size();i++){
                JSONObject e=entries.get(i);
                if(cells.size()==entries.size()){
                    int[] r=cells.get(i);matrix.place(tile(e),r[0],r[1],r[2],r[3]);
                } else matrix.place(tile(e),e.getInt("x"),e.getInt("y"),e.optInt("width",1),e.optInt("height",1));
            }
        }else{
            cols=design.count(getResources().getConfiguration().screenWidthDp);
            Map<String,JSONObject> keys=new LinkedHashMap<>();
            for(JSONObject entry:entries) keys.put(entry.getString("key"),entry);
            List<String> order=draftOrder!=null ? draftOrder :
                BoardDesign.ordered(new ArrayList<>(keys.keySet()),styles.getString("order:"+folder,""));
            matrix=new MatrixGrid(cols,1);
            filled=new boolean[cols*order.size()];
            int cursor=0;
            for(String key:order){
                int span=BoardDesign.span(styles.getBoolean("wide:"+key,false)?3:0,cols);
                if(cursor%cols+span>cols)cursor+=cols-cursor%cols;
                matrix.place(tile(keys.get(key)),cursor%cols,cursor/cols,span,1);
                Arrays.fill(filled,cursor,cursor+span,true);
                cursor+=span;
            }
            rows=matrix.rows=(cursor+cols-1)/cols;
        }
        for(int i=0;i<cols*rows;i++)if(!filled[i]){
            FrameLayout cell=new FrameLayout(app);
            View blank=new View(app);
            cell.addView(blank,-1,-1);
            cell.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if(mosaic!=null||surface.startsWith("#"))style(cell,"");
            else{
                GradientDrawable outline=new GradientDrawable();
                outline.setCornerRadius(dp(14));
                outline.setStroke(dp(1),0x40a1adc2,dp(5),dp(4));
                cell.setPadding(dp(5),dp(5),dp(5),dp(5));
                blank.setBackground(outline);
            }
            matrix.place(cell,i%cols,i/cols,1,1);
        }
        scroll.addView(matrix);
    }

    private void swap(String from,String to) {
        if(draftOrder==null) return;
        BoardDesign.swap(draftOrder,from,to);
        picked=null;
        int scrollY=getChildAt(1).getScrollY();
        redraw();
        View grid=getChildAt(1);
        if(grid!=null) grid.post(()->grid.scrollTo(0,scrollY));
    }

    private void arrange(View tile,String key) {
        tile.setAlpha(key.equals(picked)?.55f:1f);
        tile.setOnClickListener(v->{
            if(draftOrder==null) return;
            if(picked!=null) { swap(picked,key); return; }
            picked=key;
            tile.setAlpha(.55f);
            reorderHint.setText(t("Elegí el destino","Pick a target","Escolha o destino"));
            tile.announceForAccessibility(reorderHint.getText());
        });
        tile.setOnLongClickListener(v->{
            if(draftOrder!=null) v.startDragAndDrop(ClipData.newPlainText("GV Deck",""),new DragShadowBuilder(v),key,0);
            return true;
        });
        tile.setOnDragListener((v,e)->{
            Object source=e.getLocalState();
            if(draftOrder==null || !(source instanceof String) || !draftOrder.contains(source)) return false;
            switch(e.getAction()) {
                case DragEvent.ACTION_DRAG_ENTERED: v.setAlpha(.55f); break;
                case DragEvent.ACTION_DRAG_EXITED:
                case DragEvent.ACTION_DRAG_ENDED: v.setAlpha(key.equals(picked)?.55f:1f); break;
                case DragEvent.ACTION_DROP: swap((String)source,key); break;
            }
            return true;
        });
    }

    static int position(String label) {
        java.util.regex.Matcher m=java.util.regex.Pattern.compile(" · ([0-9]{1,4}) × ([0-9]{1,4})(?: · |$)").matcher(label);
        return m.find() ? Integer.parseInt(m.group(1))*10000+Integer.parseInt(m.group(2)) : Integer.MAX_VALUE;
    }

    private View tile(JSONObject entry) throws JSONException {
        String key=entry.getString("key"), label=entry.getString("label");
        int id=getResources().getIdentifier("board_"+key.split("/")[2].replace("-","").toLowerCase(Locale.ROOT),"drawable",app.getPackageName());
        FrameLayout cell=new FrameLayout(app);
        View tile;
        JSONObject art=entry.optJSONObject("artwork");
        String title=art==null?"":art.optString("Title","");
        Bitmap dynamic=art==null?null:transport.icon(art.optString("Icon",""));
        Bitmap customLogo=studio.photo(studio.resolve(folder,key).optString("logo",""));
        if(customLogo!=null)dynamic=customLogo;
        String action=entry.optString("window","");
        String caption="minimize".equals(action)?t("Minimizar","Minimize","Minimizar"):
            "maximize".equals(action)?t("Maximizar","Maximize","Maximizar"):
            "close".equals(action)?t("Cerrar","Close","Fechar"):"";
        if(!caption.isEmpty()) {
            String glyph="minimize".equals(action)?"━":"maximize".equals(action)?"□":"×";
            Button b=control(glyph+"\n"+caption);
            b.setSingleLine(false);
            b.setMaxLines(2);
            b.setTextSize(15);
            b.setTextColor("close".equals(action)?0xffffb4bb:Color.WHITE);
            tile=b;
        } else if(dynamic!=null || (id!=0 && (art==null || !art.isNull("Icon")))) {
            int animation=design.motion==2?0:studio.resolve(folder,key).optInt("anim");
            ImageButton image=new ImageButton(app){
                @Override protected void onDraw(Canvas canvas){
                    if((animation!=1 && animation!=2) || !isShown() || !hasWindowFocus()
                        || !android.animation.ValueAnimator.areAnimatorsEnabled()){super.onDraw(canvas);return;}
                    double phase=android.os.SystemClock.uptimeMillis()%3000*Math.PI/1500;
                    float wave=(float)Math.sin(phase);
                    int save=canvas.save();
                    if(animation==1)canvas.translate(0,wave*getHeight()*.035f);
                    else canvas.rotate(6f*wave,getWidth()/2f,getHeight()/2f);
                    super.onDraw(canvas);canvas.restoreToCount(save);
                    postInvalidateDelayed(40);
                }
                @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)invalidate();}
            };
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if(dynamic!=null)image.setImageBitmap(dynamic);else image.setImageResource(id);
            image.setAdjustViewBounds(true);
            if(!title.isEmpty())image.setTooltipText(title);
            tile=image;
        } else {
            Button b=control(title.isEmpty()?label:title);
            b.setSingleLine(false);
            b.setTextColor(Color.WHITE);
            tile=b;
        }
        cell.addView(tile,-1,-1);
        String spoken=caption.isEmpty()?(title.isEmpty()?label:title+" · "+label):caption+" · "+label;
        tile.setContentDescription(spoken);
        tile.setFilterTouchesWhenObscured(true);
        style(cell,key);
        String digest=entry.optString("digest","");
        int slot=trusted(key,digest);
        if(slot>0) tile.setContentDescription(ActionWidget.title(app,slot)+" · "+label);
        if(direct(key,digest,action)) {
            if(styles.getBoolean("showDirectBadge",false)) {
                TextView badge=new TextView(app);
                badge.setText("⚡");
                badge.setTextSize(12);
                badge.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                cell.addView(badge,new FrameLayout.LayoutParams(dp(19),dp(21),Gravity.TOP|Gravity.END));
            }
            tile.setContentDescription((slot>0?ActionWidget.title(app,slot):spoken)+" · "+t("Directo","Direct","Direto"));
        }
        if(draftOrder!=null) { arrange(tile,key); return cell; }
        addIndicator(cell,key,tile);
        int motion=styles.getInt("motion:"+key,0);
        if(design.motion!=2) animateGrid(cell,motion==0 ? design.motion : motion-1);
        boolean doubleTap=styles.getBoolean("double:"+PcSession.fingerprint(app)+":"+key,false);
        long[] first={-1};
        if(doubleTap) tile.setContentDescription(tile.getContentDescription()+" · "+t("Doble toque","Double tap","Toque duplo"));
        tile.setOnLongClickListener(v->{ first[0]=-1; if(!sending) edit(key,label,digest,slot,action); return true; });
        tile.setOnClickListener(v->{
            if(draftOrder!=null || closed || sending || transport==null || !hasWindowFocus() || catalog==null || !v.isAttachedToWindow()) return;
            if(doubleTap) {
                long now=android.os.SystemClock.uptimeMillis();
                if(first[0]<0 || now-first[0]>500) {
                    first[0]=now;
                    v.announceForAccessibility(t("Tocá otra vez","Tap again","Toque novamente"));
                    if(design.motion!=2) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    return;
                }
                first[0]=-1;
            }
            if("close".equals(action) && art!=null){
                BoardTransport channel=transport;
                channel.previewClose(preview->{
                    if(channel!=transport || closed || !v.isAttachedToWindow() || !hasWindowFocus() || !app.isResumedForBoard())return;
                    String token=preview==null?"":preview.optString("token","");
                    String target=preview==null?"":preview.optString("title","");
                    if(token.isEmpty() || target.isEmpty()){
                        Toast.makeText(app,t("Sin ventana disponible","No available window","Sem janela disponível"),Toast.LENGTH_SHORT).show();
                        return;
                    }
                    AlertDialog dialog=app.dialog().setTitle(t("¿Cerrar esta ventana?","Close this window?","Fechar esta janela?"))
                        .setMessage(target).setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(caption,(d,i)->{if(channel==transport && v.isAttachedToWindow())press(key,null,token);}).show();
                    prompt=dialog;
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
                    v.postDelayed(dialog::dismiss,14000);
                });
                return;
            }
            if(direct(key,digest,action)) {
                press(key,digest);
                return;
            }
            prompt=app.dialog().setTitle(t("¿Ejecutar en la PC?","Run on PC?","Executar no PC?"))
                .setMessage(slot>0?ActionWidget.title(app,slot)+" · "+label:spoken)
                .setNegativeButton(android.R.string.cancel,null)
                .setNeutralButton(t("Un toque","One tap","Um toque"),(d,i)->manageTaps())
                .setPositiveButton(android.R.string.ok,(d,i)->press(key,null)).show();
            prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
        });
        return cell;
    }
    private boolean direct(String key,String digest,String action) {
        String pc=PcSession.fingerprint(app);
        return BoardDesign.eligible(pc,digest,action) &&
            (digest.equals(styles.getString(BoardDesign.permission(pc,key),null))
            || (trusted(key,digest)>0 && digest.equals(styles.getString("direct:"+key,null))));
    }

    private void manageTaps(){
        if(closed || sending || catalog==null)return;
        String pc=PcSession.fingerprint(app);
        java.util.Map<String,String> pins=new java.util.LinkedHashMap<>();
        StringBuilder list=new StringBuilder();
        for(int i=0;i<catalog.length();i++){
            JSONObject e=catalog.optJSONObject(i);
            if(e==null || !BoardDesign.eligible(pc,e.optString("digest"),e.optString("window")))continue;
            pins.put(e.optString("key"),e.optString("digest"));
            JSONObject art=e.optJSONObject("artwork");
            list.append("\n").append(e.optString("label"));
            if(art!=null)list.append(" ").append(art.optString("Title",""));
        }
        if(pins.isEmpty())return;
        Switch marker=new Switch(app.dialog().getContext());
        marker.setText(t("Mostrar rayo en teclas autorizadas","Show lightning on approved keys","Mostrar raio nas teclas autorizadas"));
        marker.setChecked(styles.getBoolean("showDirectBadge",false));
        marker.setPadding(dp(20),dp(8),dp(20),dp(8));
        marker.setOnCheckedChangeListener((v,on)->{
            styles.edit().putBoolean("showDirectBadge",on).apply();
            redraw();
        });
        ScrollView scroll=new ScrollView(app);
        LinearLayout options=new LinearLayout(app);
        options.setOrientation(VERTICAL);
        options.addView(marker,-1,dp(52));
        TextView description=new TextView(marker.getContext());
        description.setPadding(dp(20),dp(6),dp(20),dp(8));
        description.setTextSize(15);
        description.setText(t("Estas teclas de la PC vinculada se ejecutarán sin preguntar. Cerrar ventana y las acciones modificadas requieren confirmación.\n",
                "Run these paired PC keys without asking. Closing windows and changed actions require confirmation.\n",
                "Execute estas teclas do PC vinculado sem perguntar. Fechar janelas e ações alteradas exigem confirmação.\n")+list);
        options.addView(description);
        scroll.addView(options);
        prompt=app.dialog().setTitle(t("Un toque","One tap","Um toque")+" · "+pins.size())
            .setView(scroll)
            .setNegativeButton(t("Listo","Done","Pronto"),null)
            .setNeutralButton(t("Revocar","Revoke","Revogar"),(d,i)->{
                SharedPreferences.Editor change=styles.edit();
                for(String k:styles.getAll().keySet())
                    if(k.startsWith(BoardDesign.permission(pc,"")) || k.startsWith("direct:"))change.remove(k);
                change.apply();
                redraw();
            })
            .setPositiveButton(t("Activar","Enable","Ativar"),(d,i)->{
                if(closed || !pc.equals(PcSession.fingerprint(app)))return;
                SharedPreferences.Editor change=styles.edit();
                pins.forEach((k,v)->change.putString(BoardDesign.permission(pc,k),v));
                change.apply();
                redraw();
            }).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private int trusted(String key,String digest) {
        String[] keys=getResources().getStringArray(R.array.keys);
        String[] pins=getResources().getStringArray(R.array.digests);
        for(int i=0;i<Math.min(keys.length,pins.length);i++) {
            if(BoardDesign.trusted(key,digest,keys[i],pins[i]) && WidgetPress.allowed(app,i+1)) return i+1;
        }
        return 0;
    }
    private void press(String key,String digest){press(key,digest,null);}
    private void press(String key,String digest,String token) {
        if(closed || sending || transport==null || catalog==null || !app.isResumedForBoard()
            || app.getSystemService(KeyguardManager.class).isKeyguardLocked()
            || !app.getSystemService(android.os.PowerManager.class).isInteractive()) return;
        long now=android.os.SystemClock.elapsedRealtime();
        if(digest!=null && now-lastPress<220) return;
        lastPress=now;
        sending=true;
        transport.press(key,digest,token);
    }

    private static final String[] MARKS={"","★","◆","♥","♪","✦","✓"};
    private void style(FrameLayout cell,String key) {
        decorate(cell,key,styles.getInt(key,0),styles.getInt("blend:"+key,0),styles.getInt("opacity:"+key,0),
            styles.getInt("edge:"+key,0),styles.getInt("mark:"+key,0));
    }
    private void decorate(FrameLayout cell,String key,int value,int gradient,int opacity,int edge,int mark) {
        boolean preview="preview".equals(cell.getTag());
        JSONObject look=preview?new JSONObject():studio.resolve(folder,key);
        String faceValue=look.optString("face","");
        boolean individual=!preview&&studio.own(key);
        boolean shared=!individual&&mosaic!=null && !"preview".equals(cell.getTag());
        int gap=shared?dp(2):dp(new int[]{4,9,2}[value%3]);
        cell.setPadding(gap,gap,gap,gap);
        View tile=cell.getChildAt(0);
        int color=new int[]{design.colors[2],0xff115569,0xff5b309d,0xff90385b}[value/3%4];
        GradientDrawable shape=new GradientDrawable();

        if(faceValue.startsWith("#"))shape.setColor(Studio.color(faceValue,color));
        else if(gradient>0) {
            shape.setOrientation(GradientDrawable.Orientation.TL_BR);
            shape.setColors(new int[]{color,new int[]{0,0xff096a7a,0xff58209a,0xff963c48}[gradient]});
        } else if(value/3%4==0) {
            shape.setOrientation(GradientDrawable.Orientation.TL_BR);
            shape.setColors(new int[]{color,design.colors[3]});
        } else shape.setColor(color);
        shape.setCornerRadius(dp(new int[]{17,6,32,17}[edge]));
        shape.setStroke(dp(edge==3?2:1),edge==3?design.colors[4]:0x44ffffff);
        if(mark>0 && mark<MARKS.length) {
            TextView stamp=new TextView(app);
            stamp.setGravity(Gravity.CENTER);
            stamp.setText(MARKS[mark]);
            stamp.setTextSize(13);
            stamp.setTextColor(0xff10182a);
            GradientDrawable disc=new GradientDrawable();
            disc.setShape(GradientDrawable.OVAL);
            disc.setColor(design.theme==3?0xffbceeff:design.colors[4]);
            stamp.setBackground(disc);
            stamp.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams layout=new FrameLayout.LayoutParams(dp(21),dp(21),Gravity.TOP|Gravity.START);
            layout.setMargins(dp(3),dp(3),0,0);
            cell.addView(stamp,layout);
        }
        // Fade the surface only. Keep labels and icons crisp.

        shape.setAlpha(new int[]{255,204,153,102}[opacity]);
        if(tile instanceof Button && design.theme==3 && opacity>=2)
            ((Button)tile).setShadowLayer(dp(3),0,0,Color.BLACK);
        int effect=value/12;
        int press=temporaryPress==0?look.optInt("press",0):temporaryPress;
        boolean motionAllowed=design.motion!=2 && android.animation.ValueAnimator.areAnimatorsEnabled();
        boolean wave=motionAllowed && (press==0 ? look.optBoolean("pulse",true)&&effect!=2 : press==1||press==3);
        boolean travel=motionAllowed && press!=4;
        int finish=look.optInt("finish",styles.getBoolean("depth",true)?styles.getInt("finish",1)+1:0);
        boolean depth=finish>0;
        int accent=Studio.color(look.optString("rgb",""),design.colors[4]);
        if(tile instanceof ImageButton){
            ImageButton icon=(ImageButton)tile;
            icon.setImageAlpha(Math.max(51,Math.min(255,look.optInt("alpha",100)*255/100)));
            if(!preview && (look.optBoolean("relief")||look.optBoolean("glow")) && icon.getDrawable()!=null)
                icon.setImageBitmap(Studio.logo(icon.getDrawable(),look.optBoolean("relief"),look.optBoolean("glow")?accent:0));
        }else if(tile instanceof Button && look.optBoolean("relief")){
            ((Button)tile).setShadowLayer(dp(2),0,dp(3),Color.BLACK);
        }
        int radius=shared?dp(11):dp(new int[]{17,6,32,17}[edge]);
        java.util.function.Consumer<Bitmap> apply=photo->{
            DeckSurface face=new DeckSurface(shape,photo,radius,accent,depth?dp(7):0,getResources().getDisplayMetrics().density)
                .travelEnabled(travel).finish(finish-1).crop(look.optInt("zoom",100),look.optInt("x",50),look.optInt("y",50));
            if(shared)face.mosaic(tile,matrix,look.optBoolean("fit",styles.getBoolean("fit",true)));
            Drawable surface=depth || photo!=null ? face:shape;
            tile.setBackground(!wave ? surface :
                new RippleDrawable(ColorStateList.valueOf(look.has("rgb")?(accent&0xffffff)|0x90000000:effect==0 ? 0x9067e8f9 : 0x99ff89dc),surface,null));
        };
        apply.accept(shared?mosaic:!faceValue.isEmpty()?studio.photo(faceValue):app.photos.get(key,apply));
        if(shared && tile instanceof Button)((Button)tile).setShadowLayer(dp(3),0,dp(1),Color.BLACK);
        tile.setStateListAnimator(null);
        boolean bounce=motionAllowed && (press==0 ? look.optBoolean("bounce") : press==2||press==3);
        if(depth||bounce){
            tile.setOnTouchListener((v,e)->{
                int type=e.getActionMasked();
                if(type==MotionEvent.ACTION_DOWN || type==MotionEvent.ACTION_UP || type==MotionEvent.ACTION_CANCEL){
                    boolean down=type==MotionEvent.ACTION_DOWN;
                    if(bounce){
                        float scale=down?.9f:1f;
                        v.animate().scaleX(scale).scaleY(scale).setDuration(down?70:240)
                            .setInterpolator(down?new android.view.animation.DecelerateInterpolator():new android.view.animation.OvershootInterpolator(1.7f)).start();
                    }
                    int shift=depth&&travel&&down?dp(6):0;
                    v.scrollTo(0,-shift);
                }
                return false;
            });
        }

        int pad=dp(tile instanceof ImageButton ? (shared?20:15) : 10);
        tile.setPadding(pad,pad,pad,pad+(depth?dp(5):0));
        if(tile instanceof ImageButton && look.has("size")){
            float size=Math.max(45,Math.min(125,look.optInt("size",100)))/100f;
            tile.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                int inset=Math.max(dp(3),Math.round((Math.min(r-l,b-t)*(1-size)+2*pad*size)/2));
                if(v.getPaddingLeft()!=inset)v.setPadding(inset,inset,inset,inset+(depth?dp(5):0));
            });
        }
    }

    private DeckSurface keycap(GradientDrawable face,int radius,int accent,int depth) {
        return new DeckSurface(face,null,radius,accent,depth,getResources().getDisplayMetrics().density);
    }

    private void edit(String key,String label,String digest,int slot,String action) {
        String pc=PcSession.fingerprint(app);
        int value=styles.getInt(key,0);
        String[][] choices={
            {t("Normal","Standard","Normal"),t("Compacto","Compact","Compacto"),t("Grande","Large","Grande"),t("Doble ancho","Double width","Largura dupla")},
            {t("Del tema","Theme","Do tema"),"Aqua",t("Violeta","Violet","Violeta"),t("Rosa","Pink","Rosa")},
            {t("Onda azul","Blue ripple","Onda azul"),t("Onda rosa","Pink ripple","Onda rosa"),t("Sin efecto","No effect","Sem efeito")},
            {t("Original","Original","Original"),"Laguna","Iris","Coral"},
            {"100 %","80 %","60 %","40 %"},
            {t("Del panel","Board","Do painel"),"Zoom",t("Deslizar","Slide","Deslizar"),t("Sin movimiento","Still","Sem movimento"),t("Ascenso","Rise","Subir")},metricLabels(),
            {t("Suave","Soft","Suave"),t("Recto","Square","Reto"),t("Redondo","Round","Redondo"),t("Acento","Accent","Destaque")},
            {t("Ninguna","None","Nenhuma"),"★","◆","♥","♪","✦","✓"}
        };
        String[] labels={t("Tamaño","Size","Tamanho"),t("Fondo","Background","Fundo"),t("Efecto","Effect","Efeito"),
            t("Degradado","Gradient","Gradiente"),t("Opacidad","Opacity","Opacidade"),t("Animación","Animation","Animação"),t("Indicador","Indicator","Indicador"),t("Borde","Edge","Borda"),t("Insignia","Badge","Emblema")};
        int[] values={styles.getBoolean("wide:"+key,false)?3:value%3,value/3%4,value/12,
            styles.getInt("blend:"+key,0),styles.getInt("opacity:"+key,0),styles.getInt("motion:"+key,0),styles.getInt("metric:"+key,0),styles.getInt("edge:"+key,0),styles.getInt("mark:"+key,0)};
        LinearLayout form=new LinearLayout(app);
        form.setOrientation(VERTICAL);
        photoControls(form,key);
        Spinner[] fields=new Spinner[choices.length];
        for(int i=0;i<fields.length;i++) {
            Spinner field=fields[i]=new Spinner(app.dialog().getContext());
            field.setAdapter(new ArrayAdapter<String>(field.getContext(),android.R.layout.simple_spinner_dropdown_item,choices[i]));
            field.setContentDescription(labels[i]);
            field.setSelection(values[i]);
            LinearLayout row = new LinearLayout(app);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(21),0,dp(10),0);
            TextView name = new TextView(app);
            name.setText(labels[i]);
            name.setTextColor(defaultLight ? 0xff415372 : 0xffb1bfd6);
            row.addView(name,new LayoutParams(0,-2,2));
            row.addView(field,new LayoutParams(0,-1,4));
            form.addView(row,-1,dp(48));
        }
        FrameLayout sample=new FrameLayout(app);
        sample.setContentDescription(t("Vista previa","Preview","Prévia"));
        int icon=getResources().getIdentifier("board_"+key.split("/")[2].replace("-","").toLowerCase(Locale.ROOT),"drawable",app.getPackageName());
        Runnable update=()->{
            sample.removeAllViews();
            ImageView image=new ImageView(app);
            image.setImageResource(icon!=0?icon:app.getApplicationInfo().icon);
            sample.addView(image,-1,-1);
            sample.setTag("preview");
            decorate(sample,key,values[0]%3+3*values[1]+12*values[2],values[3],values[4],values[7],values[8]);
            sample.getLayoutParams().width=dp(values[0]==3?156:88);
            sample.requestLayout();
            if(design.motion!=2) animateGrid(sample,values[5]==0?design.motion:values[5]-1);
        };
        for(int i=0;i<fields.length;i++) {
            int index=i;
            fields[i].setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
                public void onNothingSelected(AdapterView<?> p) {}
                public void onItemSelected(AdapterView<?> p,View v,int pos,long id) {
                    if(values[index]!=pos) {values[index]=pos;update.run();}
                }
            });
        }
        String doubleKey="double:"+pc+":"+key;
        CheckBox twice=new CheckBox(app.dialog().getContext());
        twice.setText(t("Pedir doble toque (0,5 s)","Require double tap (0.5 s)","Exigir toque duplo (0,5 s)"));
        twice.setChecked(styles.getBoolean(doubleKey,false));
        twice.setMinHeight(dp(48));
        form.addView(twice);
        CheckBox direct=new CheckBox(app.dialog().getContext());
        if(BoardDesign.eligible(pc,digest,action)) {
            direct.setText(t("Un toque sin confirmar","One tap without confirmation","Um toque sem confirmar")+(slot>0?" · "+ActionWidget.title(app,slot):""));
            direct.setChecked(direct(key,digest,action));
            direct.setFilterTouchesWhenObscured(true);
            direct.setMinHeight(dp(48));
            form.addView(direct);
        }
        ScrollView scroll=new ScrollView(app);
        scroll.addView(form);
        LinearLayout editor=new LinearLayout(app);
        editor.setOrientation(VERTICAL);
        LayoutParams bounds=new LayoutParams(dp(88),dp(68));
        bounds.gravity=Gravity.CENTER_HORIZONTAL;
        editor.addView(sample,bounds);
        editor.addView(scroll,new LayoutParams(-1,0,1));
        update.run();
        prompt=app.dialog().setTitle(label).setView(editor)
            .setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton(t("Restaurar","Reset","Restaurar"),(d,i)->{
                styles.edit().remove(doubleKey).remove(key).remove(BoardDesign.permission(pc,key)).remove("direct:"+key).remove("blend:"+key).remove("opacity:"+key)
                    .remove("wide:"+key).remove("motion:"+key).remove("metric:"+key).remove("edge:"+key).remove("mark:"+key).apply();
                redraw();
            })
            .setPositiveButton(android.R.string.ok,(d,i)->{
                SharedPreferences.Editor change=styles.edit();
                change.putBoolean(doubleKey,twice.isChecked());
                change.putInt("edge:"+key,fields[7].getSelectedItemPosition());
                change.putInt("mark:"+key,fields[8].getSelectedItemPosition());
                change.putInt("metric:"+key,fields[6].getSelectedItemPosition());
                int size=fields[0].getSelectedItemPosition();
                change.putInt(key,size%3+3*fields[1].getSelectedItemPosition()+12*fields[2].getSelectedItemPosition());
                change.putBoolean("wide:"+key,size==3);
                change.putInt("blend:"+key,fields[3].getSelectedItemPosition());
                change.putInt("opacity:"+key,fields[4].getSelectedItemPosition());
                change.putInt("motion:"+key,fields[5].getSelectedItemPosition());
                change.remove("direct:"+key);
                if(direct.isChecked() && BoardDesign.eligible(pc,digest,action))
                    change.putString(BoardDesign.permission(pc,key),digest);
                else change.remove(BoardDesign.permission(pc,key));
                change.apply();
                redraw();
            }).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void animateGrid(View grid,int motion) {
        if(motion==2 || !android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        grid.setAlpha(.5f);
        if(motion==0) {grid.setScaleX(.96f);grid.setScaleY(.96f);}
        else if(motion==3) grid.setTranslationY(dp(15));
        else grid.setTranslationX(dp(22));
        grid.animate().scaleX(1).scaleY(1).translationX(0).translationY(0).alpha(1).setDuration(190).start();
    }

    private void designDialog() {
        LinearLayout form=new LinearLayout(app);
        form.setOrientation(VERTICAL);
        form.setPadding(dp(18),dp(6),dp(18),dp(4));
        LinearLayout preview=new LinearLayout(app);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(4),dp(4),dp(4),dp(4));
        form.addView(preview,-1,dp(64));
        Spinner viewMode=new Spinner(app.dialog().getContext());
        String size=mirrored?" · "+matrix.rows+" × "+matrix.cols:"";
        viewMode.setAdapter(new ArrayAdapter<String>(viewMode.getContext(),android.R.layout.simple_spinner_dropdown_item,
            new String[]{t("Vista Windows","Windows layout","Vista Windows")+size,t("Personalizada","Custom layout","Personalizada")}));
        viewMode.setSelection(styles.getBoolean("windows",true)?0:1);
        form.addView(viewMode,-1,dp(48));
        photoControls(form,DeckPhotos.MOSAIC);
        Spinner fit=new Spinner(app.dialog().getContext());
        fit.setAdapter(new ArrayAdapter<String>(fit.getContext(),android.R.layout.simple_spinner_dropdown_item,
            new String[]{t("Foto completa","Fit photo","Foto inteira"),t("Llenar","Fill","Preencher")}));
        fit.setSelection(styles.getBoolean("fit",true)?0:1);
        form.addView(fit,-1,dp(48));
        Switch title=new Switch(app);
        title.setText(t("Mostrar título","Show title","Mostrar título"));
        title.setTextColor(app.ink);
        title.setChecked(styles.getBoolean("title",false));
        form.addView(title,-1,dp(48));
        Spinner finish=new Spinner(app.dialog().getContext());
        finish.setAdapter(new ArrayAdapter<String>(finish.getContext(),android.R.layout.simple_spinner_dropdown_item,
            new String[]{t("Clásico","Classic","Clássico"),t("Cristal","Glass","Vidro"),t("Aluminio mate","Matte aluminum","Alumínio fosco"),
                t("Retroiluminado","Backlit","Retroiluminado")}));
        finish.setSelection(styles.getInt("finish",1));
        Switch depth=new Switch(app);
        depth.setText(t("Botones 3D","3D buttons","Botões 3D"));
        depth.setTextColor(app.ink);
        depth.setChecked(styles.getBoolean("depth",true));
        form.addView(depth,-1,dp(48));
        form.addView(finish,-1,dp(48));
        photoControls(form,DeckPhotos.BOARD);
        int[] selection={design.theme,design.columns==0?0:design.columns-2,design.motion};
        String[] labels={t("Tema","Theme","Tema"),t("Columnas","Columns","Colunas"),t("Animación","Animation","Animação")};
        String[][] choices={
            {"Pulso","Aqua",t("Ocaso","Dusk","Pôr do sol"),t("Luz","Light","Luz")},
            {"Auto","3","4","5","6"},
            {t("Zoom","Zoom","Zoom"),t("Deslizar","Slide","Deslizar"),t("Sin movimiento","Still","Sem movimento")}
        };
        java.util.function.Supplier<BoardDesign> draft=()->new BoardDesign(selection[0],selection[1]==0?0:selection[1]+2,selection[2]);
        Runnable update=()->{
            BoardDesign active=draft.get();
            preview.removeAllViews();
            GradientDrawable bg=new GradientDrawable();
            bg.setColor(active.colors[0]);
            bg.setCornerRadius(dp(14));
            preview.setBackground(bg);
            int cols=active.count(getResources().getConfiguration().screenWidthDp);
            for(int i=0;i<cols;i++) {
                TextView sample=new TextView(app);
                sample.setText(new String[]{"▶","Ⅱ","■","●","♪","◆"}[i]);
                sample.setGravity(Gravity.CENTER);
                sample.setTextColor(active.theme==3 ? Color.WHITE : active.colors[4]);
                GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{active.colors[2],active.colors[3]});
                fill.setCornerRadius(dp(10));
                sample.setBackground(depth.isChecked()?keycap(fill,dp(10),active.colors[4],dp(4)).finish(finish.getSelectedItemPosition()):fill);
                LayoutParams lp=new LayoutParams(0,-1,1);
                lp.setMargins(dp(3),dp(3),dp(3),dp(3));
                preview.addView(sample,lp);
                animateGrid(sample,active.motion);
            }
        };
        finish.setEnabled(depth.isChecked());
        finish.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){update.run();}
        });
        depth.setOnCheckedChangeListener((button,checked)->{finish.setEnabled(checked);update.run();});
        Spinner[] options=new Spinner[3];
        HorizontalScrollView strip=new HorizontalScrollView(app);
        LinearLayout cards=new LinearLayout(app);
        strip.addView(cards);
        strip.setHorizontalScrollBarEnabled(false);
        form.addView(strip,-1,dp(58));
        java.util.function.Consumer<BoardDesign> select=preset->{
            selection[0]=preset.theme;
            selection[1]=preset.columns==0?0:preset.columns-2;
            selection[2]=preset.motion;
            for(int j=0;j<options.length;j++) options[j].setSelection(selection[j]);
            update.run();
        };
        Button fetch=control(t("Traer de Windows","Load from Windows","Carregar do Windows"));
        fetch.setTextColor(app.ink);
        fetch.setOnClickListener(v->{
            BoardTransport source=transport;
            AlertDialog current=prompt;
            if(source==null || current==null) return;
            fetch.setEnabled(false);
            current.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            new Thread(()->{
                int code=-1;
                try { code=source.live(null).optInt("design",-1); }
                catch(java.io.IOException | JSONException unavailable) { code=-2; }
                final int result=code;
                app.runOnUiThread(()->{
                    if(closed || prompt!=current || !current.isShowing() || source!=transport) return;
                    fetch.setEnabled(true);
                    current.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    BoardDesign shared=BoardDesign.unpack(result,null);
                    if(shared!=null) {
                        select.accept(shared);
                        current.setTitle(t("Diseño de Windows","Windows design","Design do Windows"));
                        current.getButton(AlertDialog.BUTTON_POSITIVE).setText(t("Aplicar","Apply","Aplicar"));
                    }
                    String message=result==-2?t("Sin conexión","Offline","Sem conexão"):
                        shared==null?t("Compartí un diseño desde Windows","Share a design from Windows","Compartilhe um design no Windows"):
                        t("Tocá Aplicar para aceptar","Tap Apply to accept","Toque em Aplicar para aceitar");
                    android.widget.Toast.makeText(app,message,android.widget.Toast.LENGTH_SHORT).show();
                });
            },"GV-design").start();
        });
        form.addView(fetch,-1,dp(48));
        String[] titles={ t("Desarrollo","Development","Desenvolvimento"),t("Productividad","Productivity","Produtividade"),
            t("Reuniones","Meetings","Reuniões"),t("Entretenimiento","Entertainment","Entretenimento"),
            "Pulso", "Aqua", choices[0][2], choices[0][3], t("Anterior","Previous","Anterior") };
        for(int i=0;i<(styles.contains("lastTheme")?9:8);i++) {
            BoardDesign preset=i<4 ? BoardDesign.unpack(BoardDesign.PROFILES[i],design) : i<8 ? BoardDesign.preset(i-4) :
                new BoardDesign(styles.getInt("lastTheme",0),styles.getInt("lastCols",0),styles.getInt("lastMotion",0));
            Button card=control(titles[i]);
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{preset.colors[1],preset.colors[0]});
            bg.setCornerRadius(dp(12));
            bg.setStroke(dp(1),preset.colors[4]);
            card.setTextColor(preset.colors[4]);
            card.setBackground(bg);
            card.setOnClickListener(v->select.accept(preset));
            LayoutParams bounds=new LayoutParams(-2,dp(48));
            bounds.setMargins(dp(2),dp(6),dp(3),0);
            card.setMinWidth(dp(76));
            cards.addView(card,bounds);
        }
        for(int i=0;i<3;i++) {
            int index=i;
            LinearLayout row=new LinearLayout(app);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=new TextView(app);
            name.setTextColor(defaultLight?0xff415372:0xffc7d5ee);
            name.setText(labels[i]);
            row.addView(name,new LayoutParams(0,-2,2));
            Spinner spinner=options[i]=new Spinner(app.dialog().getContext());
            spinner.setContentDescription(labels[i]);
            spinner.setAdapter(new ArrayAdapter<String>(spinner.getContext(),android.R.layout.simple_spinner_dropdown_item,choices[i]));
            spinner.setSelection(selection[i]);
            spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
                public void onNothingSelected(AdapterView<?> parent) {}
                public void onItemSelected(AdapterView<?> parent,View view,int position,long id) {
                    if(selection[index]!=position) {
                        selection[index]=position;
                        update.run();
                    }
                }
            });
            row.addView(spinner,new LayoutParams(0,-1,3));
            form.addView(row,-1,dp(48));
        }
        viewMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){options[1].setEnabled(pos==1);}
        });
        Button focusButton=control(t("Diseño por aplicación","Design by app","Design por aplicativo")+"   ›");
        focusButton.setTextColor(app.ink);
        focusButton.setOnClickListener(v->ruleDialog(draft.get()));
        form.addView(focusButton,-1,dp(48));
        update.run();
        ScrollView scroll=new ScrollView(app);
        scroll.addView(form);
        prompt=app.dialog().setTitle(t("Diseño del panel","Board design","Design do painel")).setView(scroll)
            .setNeutralButton(t("Ordenar","Reorder","Ordenar"),(d,i)->{
                if(sending || closed || catalog==null) return;
                List<String> keys=new ArrayList<>();
                for(JSONObject item:groups.get(folder)) keys.add(item.optString("key"));
                draftOrder=BoardDesign.ordered(keys,styles.getString("order:"+folder,""));
                redraw();
            })
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Guardar","Save","Salvar"),(d,i)->{
                BoardDesign next=draft.get();
                styles.edit().putBoolean("windows",viewMode.getSelectedItemPosition()==0)
                    .putBoolean("fit",fit.getSelectedItemPosition()==0).putBoolean("title",title.isChecked()).putBoolean("depth",depth.isChecked())
                    .putInt("finish",finish.getSelectedItemPosition()).apply();
                redraw();
                if(next.theme==design.theme && next.motion==design.motion && next.columns==design.columns) return;
                if(!activeRule.isEmpty()) {
                    styles.edit().putInt("focus:"+activeRule,next.pack()).apply();
                    design=next;
                    background();
                    redraw();
                    return;
                }
                base=next;
                SharedPreferences.Editor edit=styles.edit().putInt("lastTheme",design.theme)
                    .putInt("lastCols",design.columns).putInt("lastMotion",design.motion);
                design=next;
                edit.putInt("theme",design.theme).putInt("columns",design.columns).putInt("motion",design.motion).apply();
                background();
                redraw();
            }).show();
    }
}
