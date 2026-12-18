package app.gentlevanguard.deck;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import android.appwidget.AppWidgetManager;

final class QuickActions {
    private final DeckActivity app;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;
    private WebMessagePort port;
    private AlertDialog prompt;
    private int slot;
    private boolean saving, sent;
    private final Runnable timeout = () -> fail();

    QuickActions(DeckActivity owner) {
        app = owner;
        prefs = app.getSharedPreferences("deck", 0);
    }
    private String t(String es, String en, String pt) { return app.tr(es,en,pt); }
    private AlertDialog.Builder dialog() {
        return app.dialog().setNegativeButton(android.R.string.cancel,null);
    }
    private boolean unlocked() {
        return !app.isFinishing() && !app.isDestroyed() && !app.getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    void menu() {
        String[] names = new String[7];
        names[0] = t("Agregar widget al inicio","Add widget to home","Adicionar widget à tela inicial");
        for(int i=1; i<=6; i++) names[i] = i+"   ·   "+ActionWidget.title(app,i);
        prompt = dialog().setTitle(t("Acciones rápidas","Quick actions","Ações rápidas"))
            .setItems(names,(d,i)->{
                if(i>0) { options(i); return; }
                AppWidgetManager manager = AppWidgetManager.getInstance(app);
                if (!manager.isRequestPinAppWidgetSupported() ||
                    !manager.requestPinAppWidget(new ComponentName(app,ActionWidget.class),null,null))
                    toast(t("Buscá GV Deck · 2 × 3 en Widgets","Find GV Deck · 2 × 3 in Widgets","Procure GV Deck · 2 × 3 em Widgets"));
            }).show();
    }
    private void options(int n) {
        String uri = "gvdeck://action/"+n;
        String[] options = { t("Asignar botón o script","Assign button or script","Atribuir botão ou script"),
            t("Ejecutar","Run","Executar"), t("Copiar enlace","Copy link","Copiar link"),
            t("Quitar del widget","Remove from widget","Remover do widget") };
        String mode = WidgetPress.allowed(app,n)
            ? t("Un toque","One tap","Um toque")
            : t("Con confirmación","Confirm first","Com confirmação");
        prompt = dialog().setTitle(ActionWidget.title(app,n)+" · "+mode).setItems(options,(d,i)->{
            if (i<2) request(n,i==0);
            else if(i==2) {
                app.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("GV Deck",uri));
                toast(uri);
            } else {
                prefs.edit().remove("key"+n).remove("title"+n).remove("label"+n).apply();
                ActionWidget.update(app);
            }
        }).show();
    }
    void request(int n, boolean assign) {
        if(!unlocked() || sent) return;
        close();
        if(!assign && !prefs.contains("key"+n)) { options(n); return; }
        slot = n;
        saving = assign;
        timer.postDelayed(timeout,20000);
        app.loadActions();
    }
    void navigating() {
        if (sent || (prompt != null && prompt.isShowing())) { close(); return; }
        if(port!=null) port.close();
        port=null;
    }
    void attach(WebView view, String wifi) {
        if(slot==0 || port!=null || wifi.isEmpty() || !(wifi+"/").equals(view.getUrl())) return;
        WebMessagePort[] channel = view.createWebMessageChannel();
        port = channel[0];
        port.setWebMessageCallback(new WebMessagePort.WebMessageCallback() {
            @Override public void onMessage(WebMessagePort sender, WebMessage message) {
                if(sender!=port) return;
                String raw = message.getData();
                if(!unlocked() || raw==null || raw.length()>131072 || "failed".equals(raw)) { fail(); return; }
                if(sent) {
                    if("sent".equals(raw)) toast(t("Solicitud aceptada","Request accepted","Solicitação aceita"));
                    else { fail(); return; }
                    close();
                    return;
                }
                timer.removeCallbacks(timeout);
                try { choose(new JSONArray(raw)); } catch(JSONException bad) { fail(); }
            }
        });
        view.postWebMessage(new WebMessage("gv-actions-v1",new WebMessagePort[]{channel[1]}), Uri.parse(wifi));
    }
    private void choose(JSONArray list) throws JSONException {
        if(list.length()==0 || list.length()>256) { fail(); return; }
        String[] labels = new String[list.length()], keys = new String[list.length()];
        int match = -1;
        for(int i=0;i<labels.length;i++) {
            JSONObject entry = list.getJSONObject(i);
            labels[i] = entry.getString("label");
            keys[i] = entry.getString("key");
            if(keys[i].equals(prefs.getString("key"+slot,"")) && labels[i].equals(prefs.getString("label"+slot,""))) match=i;
        }
        if(saving) {
            prompt = dialog().setTitle(t("Carpeta · fila × columna","Folder · row × column","Pasta · linha × coluna")+"   ("+list.length()+")")
                .setItems(labels,(d,i)->save(keys[i],labels[i])).show();
        } else if(match>=0) {
            String key = keys[match];
            String title = ActionWidget.title(app,slot);
            prompt = dialog().setTitle(t("¿Ejecutar en la PC?","Run on PC?","Executar no PC?"))
                .setMessage(title.equals(labels[match]) ? title : title+"\n"+labels[match])
                .setPositiveButton(t("Ejecutar","Run","Executar"),(d,i)->{
                    if(!unlocked() || port==null || sent) return;
                    sent=true;
                    timer.postDelayed(timeout,20000);
                    port.postMessage(new WebMessage(key));
                }).show();
            prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
        } else fail();
    }
    private void save(String key,String label) {
        EditText name = new EditText(app);
        name.setSingleLine(true);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        name.setHint(label);
        prompt = dialog().setTitle(t("Nombre en el widget","Widget name","Nome no widget")).setView(name)
            .setPositiveButton(android.R.string.ok,(d,i)->{
                if(!unlocked() || slot==0) return;
                String title = name.getText().toString().trim();
                prefs.edit().putBoolean("custom"+slot,true).putString("key"+slot,key).putString("label"+slot,label)
                    .putString("title"+slot,title.isEmpty()?label:title).apply();
                ActionWidget.update(app);
                toast("gvdeck://action/"+slot);
                close();
            }).show();
    }
    void close() {
        timer.removeCallbacks(timeout);
        if(prompt!=null) prompt.dismiss();
        prompt=null;
        if(port!=null) port.close();
        port=null;
        slot=0;
        sent=false;
    }
    private void fail() {
        toast(sent ? t("Sin confirmación. Revisá la PC.","Unconfirmed. Check the PC.","Sem confirmação. Verifique o PC.")
            : t("Revisá la conexión, el bloqueo y la asignación.","Check connection, lock and assignment.","Confira conexão, bloqueio e atribuição."));
        close();
    }
    private void toast(String msg) { Toast.makeText(app,msg,Toast.LENGTH_LONG).show(); }
}
