package app.gentlevanguard.deck;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.widget.RemoteViews;

public final class ActionWidget extends AppWidgetProvider {
    static void defaults(Context app) {
        SharedPreferences prefs = app.getSharedPreferences("deck", 0);
        if (prefs.contains("sixKeys")) { update(app); return; }
        String[] keys = app.getResources().getStringArray(R.array.keys);
        if (keys[0].isEmpty()) return;
        String[] labels = app.getResources().getStringArray(R.array.labels);
        String[] titles = app.getResources().getStringArray(R.array.titles);
        SharedPreferences.Editor edit = prefs.edit();
        for(int i=0;i<keys.length;i++) {
            int slot = i+1;
            if(!prefs.contains("key"+slot)) edit.putString("key"+slot,keys[i])
                .putString("label"+slot,labels[i]).putString("title"+slot,titles[i]);
        }
        edit.putBoolean("sixKeys",true).apply();
        update(app);
    }
    static String title(Context app, int slot) {
        return app.getSharedPreferences("deck", 0).getString("title"+slot, "+ "+slot);
    }
    static boolean light(Context app) {
        int night = app.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return DeckDisplay.light(app.getSharedPreferences("deck",0).getInt("homeTheme",0),
            night == android.content.res.Configuration.UI_MODE_NIGHT_NO);
    }
    static void update(Context app) {
        AppWidgetManager manager = AppWidgetManager.getInstance(app);
        SmallWidget.refresh(app, manager);
        int[] ids = manager.getAppWidgetIds(new ComponentName(app, ActionWidget.class));
        if (ids.length > 0) new ActionWidget().onUpdate(app, manager, ids);
        int[] shortcuts = manager.getAppWidgetIds(new ComponentName(app, DeckWidget.class));
        if (shortcuts.length > 0) new DeckWidget().onUpdate(app,manager,shortcuts);
    }
    @Override public void onReceive(Context app, Intent intent) {
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) {
            update(app);
            return;
        }
        super.onReceive(app,intent);
    }
    @Override public void onUpdate(Context app, AppWidgetManager manager, int[] ids) {
        RemoteViews view = new RemoteViews(app.getPackageName(), R.layout.action_widget);
        boolean bright = light(app);
        view.setInt(R.id.widget_frame,"setBackgroundResource",bright ?
            R.drawable.widget_background_light : R.drawable.widget_background);
        int[] idsText = {R.id.a1,R.id.a2,R.id.a3,R.id.a4,R.id.a5,R.id.a6};
        int[] buttons = {R.id.key1,R.id.key2,R.id.key3,R.id.key4,R.id.key5,R.id.key6};
        int[] images = {R.id.icon1,R.id.icon2,R.id.icon3,R.id.icon4,R.id.icon5,R.id.icon6};
        int[] art = {R.drawable.quick0,R.drawable.quick1,R.drawable.quick2,R.drawable.quick3,R.drawable.quick4,R.drawable.quick5};
        String[] keys = app.getResources().getStringArray(R.array.keys);
        SharedPreferences prefs = app.getSharedPreferences("deck",0);
        for(int i=0;i<buttons.length;i++) {
            int slot=i+1, id=buttons[i];
            view.setTextViewText(idsText[i], title(app, slot));
            view.setTextColor(idsText[i], bright ? 0xff101d37 : 0xfff1f5f9);
            view.setInt(id,"setBackgroundResource",bright ? R.drawable.quick_key_light : R.drawable.quick_key);
            // White glyphs such as Codex need a dark backplate on Luz.
            view.setInt(images[i],"setBackgroundResource",bright && i==1 ? R.drawable.mark_plate : 0);
            view.setImageViewResource(images[i], keys[i].equals(prefs.getString("key"+slot,null)) ? art[i] : R.drawable.gv);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("gvdeck://action/"+slot), app, DeckActivity.class);
            if (WidgetPress.allowed(app, slot))
                intent = new Intent(app, WidgetPress.class).putExtra("slot",slot);
            view.setOnClickPendingIntent(id, PendingIntent.getActivity(app, id, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.updateAppWidget(ids, view);
    }
}
