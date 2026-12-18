package app.gentlevanguard.deck;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.widget.*;
import java.util.ArrayList;

public class SmallWidget extends AppWidgetProvider {
    public static final class Pair extends SmallWidget {}
    private static final int[] ART = {R.drawable.quick0,R.drawable.quick1,R.drawable.quick2,
        R.drawable.quick3,R.drawable.quick4,R.drawable.quick5};
    private static final int[] KEY = {R.id.key1,R.id.key2};
    private static final int[] ICON = {R.id.icon1,R.id.icon2};
    private static final int[] TITLE = {R.id.a1,R.id.a2};

    static void refresh(Context app, AppWidgetManager manager) {
        for (SmallWidget provider : new SmallWidget[]{new SmallWidget(),new Pair()}) {
            int[] ids = manager.getAppWidgetIds(new ComponentName(app,provider.getClass()));
            if(ids.length>0) provider.onUpdate(app,manager,ids);
        }
    }
    private static SharedPreferences prefs(Context app) {
        return app.getSharedPreferences("small_widgets",0);
    }
    @Override public void onDeleted(Context app, int[] ids) {
        SharedPreferences.Editor edit = prefs(app).edit();
        for(int id : ids) edit.remove(String.valueOf(id));
        edit.apply();
    }
    @Override public void onUpdate(Context app, AppWidgetManager manager, int[] ids) {
        for(int id : ids) render(app,manager,id,this instanceof Pair ? 2 : 1);
    }
    private static void render(Context app, AppWidgetManager manager, int id, int count) {
        String slots = prefs(app).getString(String.valueOf(id),"");
        boolean valid = WidgetSlots.valid(slots,count);
        boolean light = ActionWidget.light(app);
        RemoteViews view = new RemoteViews(app.getPackageName(),count==1 ? R.layout.small_1 : R.layout.small_2);
        view.setInt(R.id.widget_frame,"setBackgroundResource",light ?
            R.drawable.widget_background_light : R.drawable.widget_background);
        for(int i=0;i<count;i++) {
            int slot = valid ? slots.charAt(i)-'0' : 0;
            boolean direct = WidgetPress.allowed(app,slot);
            Intent intent = direct ? new Intent(app,WidgetPress.class).putExtra("slot",slot)
                : new Intent(app,Configure.class).setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
            // PendingIntent identity excludes extras. Never let one widget redirect another.
            intent.setIdentifier("compact."+id+"."+i+"."+slot);
            view.setOnClickPendingIntent(KEY[i],PendingIntent.getActivity(app,i,intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            view.setInt(KEY[i],"setBackgroundResource",light ? R.drawable.quick_key_light : R.drawable.quick_key);
            view.setInt(ICON[i],"setBackgroundResource",light && slot==2 ? R.drawable.mark_plate : 0);
            view.setImageViewResource(ICON[i],direct ? ART[slot-1] : R.drawable.gv);
            view.setTextViewText(TITLE[i],direct ? ActionWidget.title(app,slot) : "Configurar");
            view.setTextColor(TITLE[i],light ? 0xff101d37 : 0xfff1f5f9);
        }
        manager.updateAppWidget(id,view);
    }

    public static final class Configure extends Activity {
        private int id;
        private AppWidgetManager manager;
        private int count() {
            AppWidgetProviderInfo info = manager.getAppWidgetInfo(id);
            if(info==null) return 0;
            if(new ComponentName(this,SmallWidget.class).equals(info.provider)) return 1;
            if(new ComponentName(this,Pair.class).equals(info.provider)) return 2;
            return 0;
        }
        @Override protected void onCreate(Bundle state) {
            super.onCreate(state);
            setResult(RESULT_CANCELED);
            manager = AppWidgetManager.getInstance(this);
            id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,0);
            if(!AppWidgetManager.ACTION_APPWIDGET_CONFIGURE.equals(getIntent().getAction())
                || id<=0 || count()==0) { finish(); return; }
            setTitle("GV Deck · "+count()+" × 1");
            ActionWidget.defaults(this);
            choose("");
        }
        private void choose(String chosen) {
            int size=count();
            if(size==0) { finish(); return; }
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(16*getResources().getDisplayMetrics().density);
            column.setPadding(pad,pad,pad,pad);
            TextView label = new TextView(this);
            column.addView(label);
            ArrayList<Integer> options = new ArrayList<>();
            for(int n=1;n<=6;n++)
                if(WidgetPress.allowed(this,n) && !chosen.contains(String.valueOf(n))) options.add(n);
            boolean enough = options.size()+chosen.length()>=size;
            label.setText(!enough ? "Faltan accesos de un toque. Revisá las acciones rápidas en GV Deck."
                : size==1 ? "Elegí un acceso de un toque" : chosen.isEmpty() ? "Elegí el acceso izquierdo"
                : ActionWidget.title(this,chosen.charAt(0)-'0')+"  ·  Elegí el acceso derecho");
            if(enough) for(int n : options) {
                Button key = new Button(this);
                key.setText(ActionWidget.title(this,n));
                key.setAllCaps(false);
                key.setFilterTouchesWhenObscured(true);
                key.setOnClickListener(v -> {
                    String next=chosen+n;
                    if(next.length()<size) { choose(next); return; }
                    if(count()!=size || !WidgetSlots.valid(next,size)
                        || getSystemService(KeyguardManager.class).isKeyguardLocked()) { finish(); return; }
                    for(int i=0;i<size;i++)
                        if(!WidgetPress.allowed(this,next.charAt(i)-'0')) { finish(); return; }
                    prefs(this).edit().putString(String.valueOf(id),next).apply();
                    render(this,manager,id,size);
                    setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));
                    finish();
                });
                column.addView(key);
            }
            Button cancel=new Button(this);
            cancel.setText(android.R.string.cancel);
            cancel.setOnClickListener(v -> finish());
            column.addView(cancel);
            ScrollView scroll = new ScrollView(this);
            scroll.addView(column);
            setContentView(scroll);
        }
    }
}
