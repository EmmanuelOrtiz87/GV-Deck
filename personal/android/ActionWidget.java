package app.gentlevanguard.deck;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.widget.RemoteViews;

public final class ActionWidget extends AppWidgetProvider {
    static String title(Context app, int slot) {
        return app.getSharedPreferences("deck", 0).getString("title"+slot, "+ "+slot);
    }
    static void update(Context app) {
        AppWidgetManager manager = AppWidgetManager.getInstance(app);
        int[] ids = manager.getAppWidgetIds(new ComponentName(app, ActionWidget.class));
        if (ids.length > 0) new ActionWidget().onUpdate(app, manager, ids);
    }
    @Override public void onUpdate(Context app, AppWidgetManager manager, int[] ids) {
        RemoteViews view = new RemoteViews(app.getPackageName(), R.layout.action_widget);
        int slot = 0;
        for (int id : new int[]{R.id.a1,R.id.a2,R.id.a3,R.id.a4}) {
            slot++;
            view.setTextViewText(id, title(app, slot));
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("gvdeck://action/"+slot), app, DeckActivity.class);
            view.setOnClickPendingIntent(id, PendingIntent.getActivity(app, id, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.updateAppWidget(ids, view);
    }
}
