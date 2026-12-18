package app.gentlevanguard.deck;

import android.app.*;
import android.content.*;
import android.os.IBinder;
import java.lang.ref.WeakReference;

// Only holds process priority while the selected WebView owns its session. No tokens or new sockets.
public final class PanelService extends Service {
    private static final String CHANNEL = "panel";
    private static final String STOP = "app.gentlevanguard.deck.STOP_PANEL";
    private static WeakReference<DeckActivity> owner = new WeakReference<>(null);

    static boolean allowed(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
        return manager.areNotificationsEnabled()
            && (channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE);
    }

    static boolean start(DeckActivity activity) {
        if (!allowed(activity)) return false;
        try {
            owner = new WeakReference<>(activity);
            activity.startForegroundService(new Intent(activity, PanelService.class));
            return true;
        } catch (IllegalStateException | SecurityException denied) {
            owner.clear();
            return false;
        }
    }

    static void end(DeckActivity activity) {
        if (owner.get() != activity) return;
        owner.clear();
        activity.stopService(new Intent(activity, PanelService.class));
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        DeckActivity activity = owner.get();
        if (activity == null || activity.isDestroyed() || STOP.equals(intent.getAction()) || !allowed(this)) {
            owner.clear();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            if (activity != null && !activity.isDestroyed()) activity.stopPanel();
            return START_NOT_STICKY;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL, "GV Deck", NotificationManager.IMPORTANCE_LOW));
        int immutable = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(this, 1,
            new Intent(this, DeckActivity.class).setAction("app.gentlevanguard.deck.RESUME"), immutable);
        PendingIntent stop = PendingIntent.getService(this, 2,
            new Intent(this, PanelService.class).setAction(STOP), immutable);
        Notification.Builder note = new Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.panel_status).setContentTitle("GV Deck")
            .setContentText(activity.tr("Panel abierto en segundo plano", "Background connection enabled", "Conexão em segundo plano"))
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(null, activity.tr("Detener", "Stop", "Parar"), stop).build());
        if (android.os.Build.VERSION.SDK_INT >= 31)
            note.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        startForeground(6, note.build());
        return START_NOT_STICKY;
    }
}
