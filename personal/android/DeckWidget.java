package app.gentlevanguard.deck;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

// Static shortcuts only. DeckActivity confirms the destination before opening a session.
public final class DeckWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews view = new RemoteViews(context.getPackageName(), R.layout.deck_widget);
        boolean bright = ActionWidget.light(context);
        view.setInt(R.id.widget_frame,"setBackgroundResource",bright ?
            R.drawable.widget_background_light : R.drawable.widget_background);
        view.setTextColor(R.id.wifi,bright ? 0xff08677e : 0xff67e8f9);
        view.setTextColor(R.id.usb,bright ? 0xff101d37 : 0xffe8eef4);
        bind(context, view, R.id.panel, "open");
        bind(context, view, R.id.wifi, "wifi");
        bind(context, view, R.id.usb, "usb");
        if (context.getString(R.string.wifi_origin).isEmpty()) view.setViewVisibility(R.id.wifi, View.GONE);
        manager.updateAppWidget(ids, view);
    }

    private static void bind(Context context, RemoteViews view, int id, String action) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("gvdeck://" + action), context, DeckActivity.class);
        view.setOnClickPendingIntent(id, PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }
}
