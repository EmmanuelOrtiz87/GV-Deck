package app.gentlevanguard.deck;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.*;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Read-only home screen snapshot. Never polls or writes measurements to disk. */
public final class StatusWidget extends AppWidgetProvider {
    private static final String SHOW="app.gentlevanguard.deck.SHOW_METRICS";
    private static final String HIDE="app.gentlevanguard.deck.HIDE_METRICS";
    private static final int FLAGS=PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    private static long last;

    private static ComponentName destination(Context app) {
        return new ComponentName(app,app.getPackageName()+".OpenStatus");
    }
    static boolean isLaunch(Context app, Intent intent) {
        return destination(app).equals(intent.getComponent());
    }
    private static SharedPreferences settings(Context app) {
        return app.getSharedPreferences("pcStatus",0);
    }
    private static int[] widgets(Context app) {
        return AppWidgetManager.getInstance(app).getAppWidgetIds(new ComponentName(app,StatusWidget.class));
    }
    @Override public void onDeleted(Context app,int[] ids) {
        synchronized(StatusWidget.class) {
            SharedPreferences.Editor change=settings(app).edit();
            for(int id:ids)change.remove("visible"+id);
            change.apply();
        }
    }
    @Override public void onUpdate(Context app, AppWidgetManager manager, int[] ids) {
        synchronized(StatusWidget.class) {
            last=0;
            for(int id:ids)render(app,id,null);
        }
    }
    @Override public void onReceive(Context app, Intent intent) {
        String action=intent.getAction();
        if(!SHOW.equals(action) && !HIDE.equals(action)) {
            super.onReceive(app,intent);
            return;
        }
        int target=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
        synchronized(StatusWidget.class) {
            for(int id:widgets(app))if(id==target) {
                settings(app).edit().putBoolean("visible"+id,SHOW.equals(action)).apply();
                last=0;
                render(app,id,null);
            }
        }
    }
    static synchronized void publish(Context app,JSONObject data) {
        long now=SystemClock.elapsedRealtime();
        if(last!=0 && now-last<5000)return;
        last=now;
        try {
            for(int id:widgets(app))
                if(settings(app).getBoolean("visible"+id,false))render(app,id,data);
        } catch (RuntimeException unavailable) {
            // A stopped launcher must not break the live panel or its control flow.
            android.util.Log.w("GVDeck","Status widget unavailable");
        }
    }
    private static String pct(JSONObject data,String key) {
        int n=data.optInt(key,-1);
        return n<0 || n>100 ? "—" : n+"%";
    }
    private static void render(Context app,int id,JSONObject data) {
        boolean visible=settings(app).getBoolean("visible"+id,false);
        boolean reading=visible && data!=null;
        RemoteViews view=new RemoteViews(app.getPackageName(),R.layout.pc_status);
        boolean light=ActionWidget.light(app);
        view.setInt(R.id.widget_frame,"setBackgroundResource",
            light?R.drawable.widget_background_light:R.drawable.widget_background);
        view.setTextColor(R.id.pc_header,light?0xff08677e:0xff67e8f9);
        view.setTextColor(R.id.pc_age,light?0xff40536b:0xffb8c0da);
        for(int text:new int[]{R.id.pc_reading,R.id.pc_toggle})
            view.setTextColor(text,light?0xff101d37:0xffe8eef4);
        view.setTextViewText(R.id.pc_toggle,app.getString(visible?R.string.pc_hide:R.string.pc_show));
        view.setTextViewText(R.id.pc_reading,reading?
            "CPU "+pct(data,"cpu")+"    RAM "+pct(data,"ram"):
            app.getString(visible?R.string.pc_start:R.string.pc_hidden));
        view.setViewVisibility(R.id.pc_age,reading?View.VISIBLE:View.GONE);
        view.setChronometer(R.id.pc_age,SystemClock.elapsedRealtime(),app.getString(R.string.pc_age),reading);
        Intent toggle=new Intent(app,StatusWidget.class).setAction(visible?HIDE:SHOW)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        view.setOnClickPendingIntent(R.id.pc_toggle,PendingIntent.getBroadcast(app,id,toggle,FLAGS));
        Intent open=new Intent().setComponent(destination(app)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        view.setOnClickPendingIntent(R.id.widget_frame,PendingIntent.getActivity(app,id,open,FLAGS));
        AppWidgetManager.getInstance(app).updateAppWidget(id,view);
    }
}
