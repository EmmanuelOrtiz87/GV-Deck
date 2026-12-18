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
        String[] titles={t("En vivo","Live","Ao vivo"),"Stack",t("Diagnóstico","Diagnostics","Diagnóstico")};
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
    private static boolean usbReady(){
        HttpURLConnection c=null;
        try {
            c=(HttpURLConnection)new URL(Connections.USB+"/").openConnection();
            c.setConnectTimeout(900);
            c.setReadTimeout(1200);
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestMethod("HEAD");
            return c.getResponseCode()==200;
        }catch(IOException e){return false;}
        finally{if(c!=null)c.disconnect();}
    }
    private void refresh(){
        if(closed)return;
        reads.execute(()->{
            long start=SystemClock.elapsedRealtime();
            String message;
            JSONObject result=null;
            try {
                result=transport.live(null,null);
                message="Wi-Fi  ·  HTTPS   "+(SystemClock.elapsedRealtime()-start)+" ms";
            }catch(BoardTransport.LoginRequired e){
                message=t("Abrí Clásico para renovar tu sesión","Open Classic to renew your session","Abra Clássico para renovar sua sessão");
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
                if(activityDialog!=null)activityDialog.setMessage(summary());
                draw();
                main.postDelayed(this::refresh,frame==null?5000:3000);
            });
        });
    }
    private String pct(String key){return data.isNull(key)?"—":data.optInt(key)+"%";}
    private String value(String key){return data.isNull(key)?"—":data.optString(key);}
    private int index;
    private int focus=-1;
    private AlertDialog activityDialog;
    private String sessions(){
        JSONObject activity=data==null?null:data.optJSONObject("activity");
        if(activity==null || activity.isNull("recentSessions"))return t("Sin datos","No data","Sem dados");
        int sessions=activity.optInt("recentSessions");
        if(sessions==1)return t("1 sesión · 5 min","1 session · 5 min","1 sessão · 5 min");
        return sessions+t(" sesiones · 5 min"," sessions · 5 min"," sessões · 5 min");
    }
    private String startup(JSONObject activity){
        JSONObject boot=activity==null?null:activity.optJSONObject("boot");
        if(boot==null)return t("Inicio del stack sin datos","No startup data","Inicialização sem dados");
        String state;
        switch(boot.optString("status")){
            case "running": state=t("En curso","Running","Em andamento"); break;
            case "failed": state=t("Falló","Failed","Falhou"); break;
            case "done": state=t("Finalizado","Finished","Finalizado"); break;
            default: state=t("Sin actualización","Stale","Desatualizado");
        }
        int seconds=boot.optInt("ageSeconds");
        String age=seconds<60?seconds+" s":seconds<3600?seconds/60+" min":seconds<86400?seconds/3600+" h":seconds/86400+" d";
        return t("Inicio del stack","Stack startup","Inicialização do stack")+" · "+state+" · "+age+
            "\n"+t("Paso","Step","Etapa")+" "+boot.optInt("step")+"/"+boot.optInt("total")+
            "   ·   "+t("Fallos","Failures","Falhas")+" "+boot.optInt("failures")+
            "\n"+t("Tareas de fondo lanzadas","Background tasks launched","Tarefas em segundo plano iniciadas")+
            " "+boot.optInt("launched")+"/"+boot.optInt("lazyTotal");
    }
    private String summary(){
        JSONObject activity=data==null?null:data.optJSONObject("activity");
        StringBuilder message=new StringBuilder(startup(activity)).append("\n\n").append(sessions());
        if(activity!=null && !activity.isNull("recentTurns"))
            message.append("\n").append(t("Turnos","Turns","Turnos")).append(" ").append(activity.optInt("recentTurns"))
                .append("   ·   ").append(t("Llamadas a herramientas","Tool calls","Chamadas de ferramentas"))
                .append(" ").append(activity.optLong("recentTools"));
        JSONArray jobs=activity==null?null:activity.optJSONArray("tasks");
        if(jobs!=null && jobs.length()>0){
            message.append("\n\n").append(t("Últimos registros · 24 h","Latest records · 24 h","Últimos registros · 24 h"));
            for(int i=0;i<jobs.length();i++){
                JSONObject job=jobs.optJSONObject(i);
                if(job==null)continue;
                String state;
                switch(job.optString("status")){
                    case "ok": state="✓";break;
                    case "failed": state=t("Fallo","Failed","Falha");break;
                    case "timeout": state=t("Tiempo agotado","Timeout","Tempo esgotado");break;
                    case "running": state=t("Iniciada","Started","Iniciada");break;
                    default: state=t("Sin cierre","No completion","Sem conclusão");
                }
                int age=job.optInt("ageSeconds");
                message.append("\n").append(state).append("  ").append(job.optString("name"))
                    .append(" · ").append(age<60?age+" s":age<3600?age/60+" min":age/3600+" h");
                if(!job.isNull("durationMs"))message.append("  (").append(job.optLong("durationMs")).append(" ms)");
            }
        }
        JSONArray entries=data==null?null:data.optJSONArray("agents");
        if(entries==null || entries.length()==0)return message.toString();
        message.append("\n\n").append(entries.length()).append(t(" agentes configurados"," configured agents"," agentes configurados"));
        JSONArray results=activity==null?null:activity.optJSONArray("results");
        message.append("\n\n").append(t("Última delegación · 30 días","Latest delegation · 30 days","Última delegação · 30 dias"));
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        if(results!=null)for(int i=0;i<results.length();i++){
            JSONObject event=results.optJSONObject(i);
            if(event==null)continue;
            String name=event.optString("name");
            int age=event.optInt("ageSeconds");
            String elapsed=age<60?age+" s":age<3600?age/60+" min":age<86400?age/3600+" h":age/86400+" d";
            message.append("\n").append(name).append(" · ").append("ok".equals(event.optString("result"))?"OK":t("Error","Failed","Erro")).append(" · ").append(elapsed);
            seen.add(name);
        }
        if(seen.isEmpty())message.append("  —");
        if(seen.size()<entries.length()){
            message.append("\n\n").append(t("Sin registro reciente","No recent record","Sem registro recente"));
            for(int i=0;i<entries.length();i++)if(!seen.contains(entries.optString(i)))message.append("\n").append(entries.optString(i));
        }
        return message.toString();
    }
    private void agents(){
        prompt=activityDialog=app.dialog().setTitle(t("Astra · Operaciones","Astra · Operations","Astra · Operações"))
            .setMessage(summary()).setNegativeButton(t("Cerrar","Close","Fechar"),null).show();
        activityDialog.setOnDismissListener(d->activityDialog=null);
    }
    private void card(String title,String detail,JSONObject tool){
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
        if(tool!=null){
            box.setOnClickListener(v->confirm(tool));
            box.setEnabled(!busy);
            box.setFocusable(true);
        }else{
            if(page==0 && data!=null) {
                box.setOnClickListener(v->{ focus=focus==slot?-1:slot; draw(); });
                box.setFocusable(true);
                return;
            }
            box.setOnClickListener(null);
            box.setClickable(false);
            box.setFocusable(false);
        }
    }
    private String state(boolean ok){return ok?t("Activo","Active","Ativo"):t("Inactivo","Inactive","Inativo");}
    private String when(String key){
        long ts=prefs.getLong(key,0);
        return ts==0?"—":java.text.DateFormat.getDateTimeInstance(3,3).format(new Date(ts));
    }
    private void draw(){
        if(data==null)focus=-1;
        String next=page+"-"+(data!=null)+"-"+focus;
        if(!shape.equals(next)){grid.removeAllViews();shape=next;}
        grid.setColumnCount(focus>=0?1:app.getResources().getConfiguration().screenWidthDp>=600?3:2);
        index=0;
        if(page==2){
            ConnectivityManager cm=app.getSystemService(ConnectivityManager.class);
            Network n=cm.getActiveNetwork();
            NetworkCapabilities caps=n==null?null:cm.getNetworkCapabilities(n);
            boolean wifi=caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            card("Wi-Fi",state(wifi),null);
            card("USB · HTTP 8293",state(usb),null);
            card("GV Deck · HTTPS",state(data!=null),null);
            card("Wake-on-LAN",!prefs.contains("wakeAt")?
                (app.getString(R.string.wake_mac).isEmpty()?t("Sin configurar","Not configured","Não configurado"):t("Configurado","Configured","Configurado")):
                (prefs.getBoolean("wakeSent",false)?t("Enviado","Sent","Enviado"):t("Falló","Failed","Falhou"))+" · "+when("wakeAt"),null);
            NfcAdapter nfc=NfcAdapter.getDefaultAdapter(app);
            card("NFC · Experimental",nfc==null?t("No disponible","Unavailable","Indisponível"):state(nfc.isEnabled()),null);
            card(t("Última lectura NFC","Last NFC read","Última leitura NFC"),when("ndefAt"),null);
        } else if(data==null){
            card("GV Deck",t("Esperando datos","Waiting for data","Aguardando dados"),null);
        } else if(page==0){
            card("CPU",pct("cpu"),null);
            card("RAM",pct("ram"),null);
            card(t("Batería PC","PC battery","Bateria PC"),pct("battery"),null);
            card(t("Volumen","Volume","Volume"),data.optBoolean("muted")?t("Silencio","Muted","Mudo"):pct("volume"),null);
            card(t("Multimedia","Media","Mídia"),value("media")+" ›",null);
            View musicCard=grid.getChildAt(index-1);
            musicCard.setOnClickListener(v->media());
            musicCard.setFocusable(true);
            card(t("En primer plano","Foreground","Em primeiro plano"),value("app"),null);
        } else {
            JSONArray tools=data.optJSONArray("tools");
            if(tools!=null)for(int i=0;i<tools.length();i++){
                JSONObject tool=tools.optJSONObject(i);
                if(tool==null)continue;
                String verb=verb(tool);
                card(tool.optString("name"),state(tool.optBoolean("online"))+(verb.isEmpty()?"":" · "+verb+" ›"),verb.isEmpty()?null:tool);
            }
            card(t("Astra · Operaciones","Astra · Operations","Astra · Operações"),sessions()+" ›",null);
            View item=grid.getChildAt(index-1);
            item.setOnClickListener(v->agents());
            item.setFocusable(true);
        }
        while(grid.getChildCount()>index)grid.removeViewAt(grid.getChildCount()-1);
    }
    private void media(){
        if(closed || busy || data==null || !app.isResumedForBoard())return;
        busy=true;
        Toast.makeText(app,t("Consultando reproductor…","Loading player…","Consultando player…"),Toast.LENGTH_SHORT).show();
        commands.execute(()->{
            JSONObject info=null;
            try{info=transport.live("media","info");}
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
                    fields.put("id","media");fields.put("action",actions.get(i));fields.put("name",labels.get(i));
                    JSONObject command=new JSONObject(fields);
                    confirm(command);
                }).setNegativeButton(android.R.string.cancel,null).show();
                prompt.getListView().setFilterTouchesWhenObscured(true);
            });
        });
    }
    private String verb(JSONObject tool){
        if("media".equals(tool.optString("id")))return t("Confirmar","Confirm","Confirmar");
        switch(tool.optString("action")){
            case "start":return t("Iniciar","Start","Iniciar");
            case "open":return t("Abrir","Open","Abrir");
            default:return "";
        }
    }
    private void confirm(JSONObject tool){
        if(busy || closed || data==null || !app.isResumedForBoard())return;
        prompt=app.dialog().setTitle(verb(tool)+" · "+tool.optString("name"))
            .setMessage(t("Se ejecutará en tu PC.","This runs on your PC.","Será executado no PC."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(verb(tool),(d,i)->run(tool)).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void run(JSONObject tool){
        if(closed || busy || data==null || !app.isResumedForBoard())return;
        busy=true;
        draw();
        commands.execute(()->{
            boolean accepted=false;
            try{accepted=transport.live(tool.optString("id"),tool.optString("action")).optBoolean("success");}
            catch(IOException|JSONException|RuntimeException e){/* Ambiguous outcome. Never retry. */}
            boolean ok=accepted;
            main.post(()->{
                if(closed)return;
                busy=false;
                draw();
                Toast.makeText(app,ok?t("Solicitud aceptada","Request accepted","Solicitação aceita"):
                    t("Sin confirmar. Revisá la PC.","Unconfirmed. Check PC.","Sem confirmação. Verifique o PC."),Toast.LENGTH_LONG).show();
            });
        });
    }
}
