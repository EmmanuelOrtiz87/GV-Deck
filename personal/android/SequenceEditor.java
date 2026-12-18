package app.gentlevanguard.deck;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

final class SequenceEditor implements SequencePlan.Host {
    private static final String KEY="stackSequence1";
    private final DeckActivity app;
    private final BoardTransport transport;
    private final SharedPreferences prefs;
    private final SequencePlan plan;
    private final LinearLayout body;
    private AlertDialog dialog,prompt;
    private volatile boolean closed;
    private Thread worker;

    SequenceEditor(DeckActivity app,String origin){
        this.app=app;
        transport=new BoardTransport(app,origin,null);
        prefs=app.getSharedPreferences("deck",0);
        plan=new SequencePlan(prefs.getString(KEY,""));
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
    private void note(String text){
        TextView v=new TextView(app);
        v.setText(text);
        v.setTextColor(app.ink);
        v.setTextSize(15);
        body.addView(v);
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
        v.setOnClickListener(view->click.run());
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
            String preview=t("Vista previa","Preview","Prévia");
            button(body,preview,preview,this::preview);
        }
    }
    private void preview(){
        StringBuilder summary=new StringBuilder();
        for(int i=0;i<plan.size();i++){
            SequencePlan.Tool tool=plan.get(i);
            summary.append(i+1).append("  ").append(tool.label).append("\n")
                .append(tool==SequencePlan.Tool.COMMAND?t("Abrir si está activo","Open if running","Abrir se ativo"):
                    t("Iniciar si hace falta y abrir","Start if needed and open","Iniciar se necessário e abrir")).append("\n\n");
        }
        summary.append(t("Si falla un paso, se detiene. Cerrar cancela los pasos pendientes.",
            "Stops on failure. Close to cancel remaining steps.","Para em caso de falha. Feche para cancelar as etapas pendentes."));
        prompt=app.dialog().setTitle(t("Vista previa · PC","Preview · PC","Prévia · PC"))
            .setMessage(summary).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Ejecutar en PC","Run on PC","Executar no PC"),(d,i)->start()).show();
    }
    private void start(){
        if(!active() || worker!=null || !app.isResumedForBoard())return;
        body.removeAllViews();
        note(t("Ejecutando… Cerrá para detener.","Running… Close to stop.","Executando… Feche para parar."));
        worker=new Thread(()->{
            int done;
            try{done=plan.run(this);}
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
