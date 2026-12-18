package app.gentlevanguard.deck;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.util.*;

/** Optional native grid. The existing HTTPS client owns authentication and validates every short press. */
final class NativeBoard extends LinearLayout {
    private final DeckActivity app;
    private final SharedPreferences styles;
    private final WebView client;
    private final String origin;
    private final boolean light;
    private WebMessagePort port;
    private AlertDialog prompt;
    private String folder, lastHostFolder;
    private boolean sending, closed, refreshed, loaded;
    // A service worker can replace the document during a server update. Only retry a read.
    private final Runnable retryCatalog = this::refreshCatalog;
    private void refreshCatalog() {
        if (closed || loaded || sending || refreshed || !app.isResumedForBoard()
            || !(origin+"/").equals(client.getUrl())) return;
        refreshed=true;
        navigating();
        client.reload();
    }
    private final Runnable timeout = () -> fallback();

    private String t(String es,String en,String pt) { return app.tr(es,en,pt); }
    private int dp(int n) { return app.dp(n); }

    static void brand(DeckActivity app, TextView title, boolean light) {
        title.setText("GentleVanguard");
        title.setTextSize(19);
        title.setTextColor(light ? 0xff10182a : 0xffeef2f7);
        int icon = app.getResources().getIdentifier("gv_brand","drawable",app.getPackageName());
        Drawable logo = icon == 0 ? app.getApplicationInfo().loadIcon(app.getPackageManager()) : app.getDrawable(icon);
        logo.setBounds(0,0,app.dp(32),app.dp(32));
        title.setCompoundDrawablesRelative(logo,null,null,null);
        title.setCompoundDrawablePadding(app.dp(8));
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.02f);
        float x = title.getPaint().measureText("Gentle");
        float end = title.getPaint().measureText("GentleVanguard");
        int ink = title.getCurrentTextColor();
        title.getPaint().setShader(new LinearGradient(x-1,0,end,0,
            new int[]{ink, ink, light ? 0xff6e4deb : 0xffae96ff, light ? 0xff087f96 : 0xff67e8f9},
            new float[]{0f,.005f,.02f,1f},Shader.TileMode.CLAMP));
    }

    NativeBoard(DeckActivity owner, WebView web, String wifi, boolean bright) {
        super(owner);
        app=owner;
        styles=app.getSharedPreferences("boardStyles",0);
        client=web;
        origin=wifi;
        light=bright;
        setOrientation(VERTICAL);
        setBackgroundColor(light ? 0xffeef3fa : 0xff0c0d1c);
        setClickable(true);
        setPadding(dp(8),0,dp(8),dp(4));
        client.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        TextView loading = new TextView(app);
        loading.setText(t("Conectando…","Connecting…","Conectando…"));
        loading.setTextColor(light ? Color.BLACK : Color.WHITE);
        loading.setGravity(Gravity.CENTER);
        addView(loading,-1,-1);
        postDelayed(timeout,16000);
    }

    void navigating() {
        // The port is scoped to one document. Never carry a pending press into its replacement.
        if (closed) return;
        if (sending) { fallback(); return; }
        if (prompt!=null) prompt.dismiss();
        if (port!=null) { port.close(); port=null; }
        removeCallbacks(timeout);
        removeCallbacks(retryCatalog);
        postDelayed(timeout,16000);
    }

    void attach() {
        if (closed || port!=null || !(origin+"/").equals(client.getUrl())) return;
        if (!loaded && !refreshed) postDelayed(retryCatalog,6500);
        WebMessagePort[] pair = client.createWebMessageChannel();
        port = pair[0];
        port.setWebMessageCallback(new WebMessagePort.WebMessageCallback() {
            @Override public void onMessage(WebMessagePort sender, WebMessage message) {
                if (closed || sender!=port) return;
                removeCallbacks(timeout);
                removeCallbacks(retryCatalog);
                String raw = message.getData();
                if (raw==null || raw.length()>131072 || !(origin+"/").equals(client.getUrl())) { fallback(); return; }
                if (sending) {
                    if (!"sent".equals(raw)) { fallback(); return; }
                    sending=false;
                    port.close();
                    port=null;
                    Toast.makeText(app,t("Solicitud aceptada","Request accepted","Solicitação aceita"),Toast.LENGTH_SHORT).show();
                    postDelayed(timeout,16000);
                    attach();
                    return;
                }
                if ("reload".equals(raw)) {
                    if(prompt!=null) prompt.dismiss();
                    port.close();
                    port=null;
                    postDelayed(timeout,16000);
                    postDelayed(NativeBoard.this::attach,200);
                    return;
                }
                try {
                    JSONObject data=new JSONObject(raw);
                    String current=data.optString("folder");
                    if (!current.equals(lastHostFolder)) folder=lastHostFolder=current;
                    render(data.getJSONArray("entries"));
                }
                catch (JSONException bad) { fallback(); }
            }
        });
        client.postWebMessage(new WebMessage("gv-board-v1",new WebMessagePort[]{pair[1]}),Uri.parse(origin));
    }

    void close() {
        if (closed) return;
        closed=true;
        removeCallbacks(retryCatalog);
        removeCallbacks(timeout);
        if (port!=null) port.close();
        if (prompt!=null) prompt.dismiss();
        client.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        setVisibility(GONE);
    }

    private void fallback() {
        if (closed) return;
        close();
        Toast.makeText(app,sending ? t("Sin confirmar. Revisá la PC.","Unconfirmed. Check the PC.","Sem confirmação. Verifique o PC.")
            : t("Se abrió el panel clásico","Classic panel opened","Painel clássico aberto"),Toast.LENGTH_LONG).show();
    }

    private Button control(String text) {
        Button button=new Button(app);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(light ? 0xff155e75 : 0xff67e8f9);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setSingleLine();
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(6),0,dp(6),0);
        return button;
    }

    private void render(JSONArray list) throws JSONException {
        Map<String,List<JSONObject>> groups=new LinkedHashMap<>();
        Map<String,String> names=new LinkedHashMap<>();
        if (list.length()>256) throw new JSONException("catalog");
        for(int i=0;i<list.length();i++) {
            JSONObject entry=list.getJSONObject(i);
            String key=entry.getString("key");
            if(!key.matches("b/[a-fA-F0-9-]{36}/[a-fA-F0-9-]{36}")) continue;
            String id=key.split("/")[1];
            groups.computeIfAbsent(id,ignored->new ArrayList<>()).add(entry);
            names.put(id,entry.getString("label").split(" · ",2)[0]);
        }
        if(groups.isEmpty()) { fallback(); return; }
        loaded=true;
        if(!groups.containsKey(folder)) folder=groups.keySet().iterator().next();
        removeAllViews();
        LinearLayout bar=new LinearLayout(app);
        TextView mark=new TextView(app);
        brand(app,mark,light);
        if(getResources().getConfiguration().screenWidthDp < 490) mark.setText("");
        bar.addView(mark,-2,-1);
        if (getResources().getConfiguration().screenWidthDp >= 590) {
            TextView context = new TextView(app);
            context.setText("GV Deck");
            context.setTextColor(light ? 0xff415372 : 0xffb1bfd6);
            context.setPadding(dp(12),0,0,0);
            context.setGravity(Gravity.CENTER_VERTICAL);
            bar.addView(context,-2,-1);
        }
        Button select=control(names.get(folder)+"  ▾");
        bar.addView(select,new LayoutParams(0,-1,1));
        select.setOnClickListener(v->{
            String[] ids=groups.keySet().toArray(new String[0]);
            prompt=app.dialog().setItems(names.values().toArray(new String[0]),(d,i)->{
                folder=ids[i];
                try { render(list); } catch(JSONException bad) { fallback(); }
            }).show();
        });
        Button classic=control(t("Clásico","Classic","Clássico"));
        classic.setOnClickListener(v->close());
        bar.addView(classic,-2,-1);
        addView(bar,-1,dp(48));

        List<JSONObject> entries=groups.get(folder);
        entries.sort(Comparator.comparingInt(e->position(e.optString("label"))));
        int cols=getResources().getConfiguration().screenWidthDp>=490 ? 5 : 3;
        int rows=(entries.size()+cols-1)/cols;
        ScrollView scroll=new ScrollView(app);
        scroll.setFillViewport(true);
        addView(scroll,-1,-1);
        LinearLayout grid=new LinearLayout(app);
        grid.setOrientation(VERTICAL);
        scroll.addView(grid);
        for(int row=0;row<rows;row++) {
            LinearLayout line=new LinearLayout(app);
            grid.addView(line,new LayoutParams(-1,dp(68),1));
            line.setMinimumHeight(dp(68));
            for(int col=0;col<cols;col++) {
                int i=row*cols+col;
                line.addView(i<entries.size() ? tile(entries.get(i)) : new Space(app),new LayoutParams(0,-1,1));
            }
        }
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
        if(id!=0) {
            ImageButton image=new ImageButton(app);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setImageResource(id);
            image.setAdjustViewBounds(true);
            tile=image;
        } else {
            Button b=control(label);
            b.setSingleLine(false);
            b.setTextColor(Color.WHITE);
            tile=b;
        }
        cell.addView(tile,-1,-1);
        tile.setContentDescription(label);
        tile.setFilterTouchesWhenObscured(true);
        style(cell,key);
        tile.setOnLongClickListener(v->{ edit(cell,key,label); return true; });
        tile.setOnClickListener(v->{
            if(closed || sending || port==null || !hasWindowFocus()) return;
            WebMessagePort active=port;
            prompt=app.dialog().setTitle(t("¿Ejecutar en la PC?","Run on PC?","Executar no PC?")).setMessage(label)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,(d,i)->{
                    if(closed || sending || port!=active || !app.isResumedForBoard() ||
                       app.getSystemService(KeyguardManager.class).isKeyguardLocked() || !(origin+"/").equals(client.getUrl())) return;
                    sending=true;
                    postDelayed(timeout,16000);
                    active.postMessage(new WebMessage(key));
                }).show();
            prompt.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
        });
        return cell;
    }

    private void style(FrameLayout cell,String key) {
        int value=styles.getInt(key,0);
        int gap=dp(new int[]{4,9,2}[value%3]);
        cell.setPadding(gap,gap,gap,gap);
        View tile=cell.getChildAt(0);
        int color=new int[]{light ? 0xff475569 : 0xff2b2446,0xff115569,0xff5b309d,0xff90385b}[value/3%4];
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(17));
        shape.setStroke(dp(1),0x44ffffff);
        int effect=value/12;
        tile.setBackground(effect==2 ? shape : new RippleDrawable(ColorStateList.valueOf(effect==0 ? 0x9067e8f9 : 0x99ff89dc),shape,null));
        int pad=dp(11);
        tile.setPadding(pad,pad,pad,pad);
    }

    private void edit(FrameLayout cell,String key,String label) {
        int value=styles.getInt(key,0);
        String[][] choices={
            {t("Normal","Standard","Normal"),t("Compacto","Compact","Compacto"),t("Grande","Large","Grande")},
            {"Pulso","Aqua","Violeta","Rosa"},
            {t("Onda azul","Blue ripple","Onda azul"),t("Onda rosa","Pink ripple","Onda rosa"),t("Sin efecto","No effect","Sem efeito")}
        };
        LinearLayout form=new LinearLayout(app);
        form.setOrientation(VERTICAL);
        Spinner[] fields=new Spinner[3];
        for(int i=0;i<3;i++) {
            Spinner field=fields[i]=new Spinner(app.dialog().getContext());
            field.setAdapter(new ArrayAdapter<String>(field.getContext(),android.R.layout.simple_spinner_dropdown_item,choices[i]));
            field.setSelection(value%choices[i].length);
            value/=choices[i].length;
            LinearLayout row = new LinearLayout(app);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(21),0,dp(10),0);
            TextView name = new TextView(app);
            name.setText(new String[]{t("Tamaño","Size","Tamanho"),t("Fondo","Background","Fundo"),t("Efecto","Effect","Efeito")}[i]);
            name.setTextColor(light ? 0xff415372 : 0xffb1bfd6);
            row.addView(name,new LayoutParams(0,-2,2));
            row.addView(field,new LayoutParams(0,-1,4));
            form.addView(row,-1,dp(48));
        }
        prompt=app.dialog().setTitle(label).setView(form)
            .setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton(t("Restaurar","Reset","Restaurar"),(d,i)->{styles.edit().remove(key).apply();style(cell,key);})
            .setPositiveButton(android.R.string.ok,(d,i)->{
                styles.edit().putInt(key,fields[0].getSelectedItemPosition()+3*fields[1].getSelectedItemPosition()+12*fields[2].getSelectedItemPosition()).apply();
                style(cell,key);
            }).show();
    }
}

