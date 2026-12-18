package app.gentlevanguard.deck;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

final class SequenceEditor implements SequencePlan.Host, SequencePlan.Watch {
    private static final String KEY="stackSequence1";
    private final DeckActivity app;
    private final BoardTransport transport;
    private final SharedPreferences prefs;
    private final SequencePlan plan;
    private final LinearLayout body;
    private AlertDialog dialog,prompt;
    private volatile boolean closed;
    private Thread worker;
    private SequencePlan.Trigger trigger;
    private boolean onlyRunning;
    private TextView countdown;

    SequenceEditor(DeckActivity app,String origin){
        this.app=app;
        transport=new BoardTransport(app,origin,null);
        prefs=app.getSharedPreferences("deck",0);
        plan=new SequencePlan(prefs.getString(KEY,""));
        trigger=SequencePlan.Trigger.load(prefs.getString(KEY+".trigger","MANUAL"));
        onlyRunning=prefs.getBoolean(KEY+".running",false);
        body=new LinearLayout(app);
        body.setOrientation(LinearLayout.VERTICAL);
        int p=app.dp(14);
        body.setPadding(p,p,p,p);
    }
    private String t(String es,String en,String pt){return app.tr(es,en,pt);}
    void show(){
        ScrollView scroll=new ScrollView(app);
        scroll.addView(body);
        dialog=app.dialog().setTitle(t("Secuencia del stack","Stack sequence","Sequência do stack"))
            .setView(scroll).setNegativeButton(t("Cerrar","Close","Fechar"),null).create();
        dialog.setOnDismissListener(d->close());
        render();
        dialog.show();
    }
    void close(){
        if(closed)return;
        closed=true;
        if(worker!=null)worker.interrupt();
        transport.close();
        if(prompt!=null)prompt.dismiss();
        dialog.dismiss();
    }
    private TextView note(String text){
        TextView v=new TextView(app);
        v.setText(text);
        v.setTextColor(app.ink);
        v.setTextSize(15);
        body.addView(v);\n        return v;
    }
    private void button(LinearLayout parent,String text,String description,Runnable click){
        Button v=new Button(app);
        v.setText(text);
        v.setAllCaps(false);
        v.setTextColor(app.accent);
        v.setMinWidth(0);
        v.setMinimumWidth(0);
        v.setMinHeight(app.dp(48));
        v.setContentDescription(description);
        v.setFilterTouchesWhenObscured(true);
        v.setOnClickListener(view->{if(!closed && worker==null)click.run();});
        parent.addView(v,new LinearLayout.LayoutParams(parent==body?-1:app.dp(52),-2));
    }
    private void changed(){
        prefs.edit().putString(KEY,plan.save()).apply();
        render();
    }
    private void render(){
        body.removeAllViews();
        note(t("Agregá y ordená las apps. Se guarda en este teléfono.","Add and sort apps. Saved on this phone.","Adicione e ordene os apps. Salvo neste celular."));
        for(int i=0;i<plan.size();i++){
            int index=i;
            String name=plan.get(i).label;
            LinearLayout row=new LinearLayout(app);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView label=new TextView(app);
            label.setText((i+1)+"   "+name);
            label.setTextColor(app.ink);
            label.setTextSize(16);
            row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            if(i>0)button(row,"↑",t("Subir ","Move up ","Subir ")+name,()->{plan.up(index);changed();});
            button(row,"×",t("Quitar ","Remove ","Remover ")+name,()->{plan.remove(index);changed();});
            body.addView(row);
        }
        for(SequencePlan.Tool tool:SequencePlan.Tool.values())if(!plan.contains(tool))
            button(body,"＋  "+tool.label,t("Agregar ","Add ","Adicionar ")+tool.label,()->{plan.add(tool);changed();});
        if(plan.size()>0){
            CheckBox condition=new CheckBox(app.dialog().getContext());
            condition.setText(t("Solo apps activas · detener si falta una","Running apps only · stop if unavailable","Só apps ativos · parar se faltar um"));
            condition.setTextColor(app.ink);
            condition.setMinHeight(app.dp(48));
            condition.setChecked(onlyRunning);
            condition.setOnCheckedChangeListener((view,value)->{
                onlyRunning=value;
                prefs.edit().putBoolean(KEY+".running",value).apply();
            });
            body.addView(condition);
            String[] choices={t("Manual","Manual","Manual"),"10 s","30 s",
                t("Al silenciar Windows","When Windows is muted","Ao silenciar o Windows")};
            String label=t("Vista previa","Preview","Prévia");
            button(body,label+" · "+choices[trigger.ordinal()]+"  ▾",label+" · "+choices[trigger.ordinal()],()->{
                prompt=app.dialog().setTitle(label).setSingleChoiceItems(choices,trigger.ordinal(),(d,i)->{
                    trigger=SequencePlan.Trigger.values()[i];
                    prefs.edit().putString(KEY+".trigger",trigger.name()).apply();
                    d.dismiss();
                    render();
                }).setNegativeButton(android.R.string.cancel,null).show();
            });
            if(trigger!=SequencePlan.Trigger.MANUAL)note(t(
                "Dejá esta pantalla abierta. Al activarse, revisá y confirmá antes de ejecutar.",
                "Keep this screen open. Review and confirm before running.",
                "Mantenha esta tela aberta. Revise e confirme antes de executar."));
            String action=trigger==SequencePlan.Trigger.MANUAL?label:trigger==SequencePlan.Trigger.MUTE?
                t("Esperar evento · 60 s","Wait for event · 60 s","Aguardar evento · 60 s"):
                t("Iniciar temporizador","Start timer","Iniciar temporizador");
            button(body,action,action,this::arm);
        }
    }
    public long now(){return android.os.SystemClock.elapsedRealtime();}
    public boolean muted() throws Exception {
        return transport.live(null,null).getBoolean("muted");
    }
    public void tick(int remaining) throws InterruptedException {
        app.runOnUiThread(()->{if(!closed)countdown.setText(remaining+" s");});
        Thread.sleep(trigger==SequencePlan.Trigger.MUTE?2000:1000);
    }
    private void arm(){
        if(!active() || !app.isResumedForBoard() || worker!=null)return;
        if(trigger==SequencePlan.Trigger.MANUAL){preview();return;}
        body.removeAllViews();
        note(trigger==SequencePlan.Trigger.MUTE?
            t("Esperando que Windows pase de sonido a silencio…","Waiting for Windows to switch from sound to mute…","Aguardando a mudança de som para silêncio no Windows…"):
            t("Preparando vista previa…","Preparing preview…","Preparando prévia…"));
        countdown=note(trigger.seconds+" s");
        countdown.setTextSize(28);
        countdown.setTextColor(app.accent);
        note(t("Cerrá para cancelar.","Close to cancel.","Feche para cancelar."));
        worker=new Thread(()->{
            boolean ready;
            try{ready=SequencePlan.awaitPreview(this,trigger);}
            catch(Exception unavailable){ready=false;}
            boolean show=ready;
            app.runOnUiThread(()->{
                if(closed || !app.isResumedForBoard())return;
                worker=null;
                render();
                if(show)preview();
                else prompt=app.dialog().setMessage(t("Evento no detectado o sin conexión.",
                    "Event not detected or offline.","Evento não detectado ou sem conexão."))
                    .setPositiveButton(android.R.string.ok,null).show();
            });
        },"GV-preview");
        worker.start();
    }
    private void preview(){
        StringBuilder summary=new StringBuilder();
        for(int i=0;i<plan.size();i++){
            SequencePlan.Tool tool=plan.get(i);
            summary.append(i+1).append("  ").append(tool.label).append("\n")
                .append(onlyRunning || tool==SequencePlan.Tool.COMMAND?t("Abrir si está activo","Open if running","Abrir se ativo"):
                    t("Iniciar si hace falta y abrir","Start if needed and open","Iniciar se necessário e abrir")).append("\n\n");
        }
        summary.append(t("Si falla un paso, se detiene. Cerrar cancela los pasos pendientes.",
            "Stops on failure. Close to cancel remaining steps.","Para em caso de falha. Feche para cancelar as etapas pendentes."));
        prompt=app.dialog().setTitle(t("Vista previa · PC","Preview · PC","Prévia · PC"))
            .setMessage(summary).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Ejecutar en PC","Run on PC","Executar no PC"),(d,i)->start()).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void start(){
        if(!active() || worker!=null || !app.isResumedForBoard())return;
        body.removeAllViews();
        note(t("Ejecutando… Cerrá para detener.","Running… Close to stop.","Executando… Feche para parar."));
        worker=new Thread(()->{
            int done;
            try{done=plan.run(this,onlyRunning);}
            catch(Exception e){done=-1;}
            int result=done;
            app.runOnUiThread(()->{
                if(closed)return;
                body.removeAllViews();
                note(result==plan.size()?t("Solicitudes aceptadas","Requests accepted","Solicitações aceitas"):
                    t("Secuencia detenida. Revisá la PC antes de repetir.","Stopped. Check the PC before retrying.","Sequência parada. Confira o PC antes de repetir."));
            });
        },"GV-sequence");
        worker.start();
    }
    public boolean active(){return !closed && !Thread.currentThread().isInterrupted();}
    public String available(String id) throws Exception {
        JSONArray tools=transport.live(null,null).getJSONArray("tools");
        for(int i=0;i<tools.length();i++){
            JSONObject tool=tools.getJSONObject(i);
            if(id.equals(tool.optString("id")))return tool.optString("action");
        }
        return "none";
    }
    public boolean send(String id,String action) throws Exception {
        return active() && transport.live(id,action).optBoolean("success");
    }
    public void waitForStartup() throws InterruptedException {Thread.sleep(750);}
}
