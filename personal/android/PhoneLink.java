package app.gentlevanguard.deck;

import android.app.Activity;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import org.json.*;

// A single capability for this session. No JavascriptInterface or access to files, intents or system settings.
final class PhoneLink {
    private final Activity activity;
    private WebMessagePort port;
    private boolean foreground;
    private long lastVibration;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        public void run() {
            if (port == null || !foreground) return;
            report();
            timer.postDelayed(this, 30000);
        }
    };

    PhoneLink(Activity activity) { this.activity = activity; }

    void attach(WebView view, Uri target) {
        close();
        WebMessagePort[] ports = view.createWebMessageChannel();
        port = ports[0];
        port.setWebMessageCallback(new WebMessagePort.WebMessageCallback() {
            @Override public void onMessage(WebMessagePort sender, WebMessage message) {
                if (sender != port || !foreground || !activity.hasWindowFocus()) return;
                String action = message.getData();
                if (action == null || action.length() > 32) return;
                switch (action) {
                    case "status": report(); return;
                    case "orientation:portrait": activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT); break;
                    case "orientation:landscape": activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); break;
                    case "orientation:automatic": activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED); break;
                    case "vibrate":
                        long now = SystemClock.elapsedRealtime();
                        if (now - lastVibration >= 1000) {
                            lastVibration = now;
                            Vibrator vibrator = activity.getSystemService(Vibrator.class);
                            if (vibrator != null && vibrator.hasVibrator())
                                vibrator.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
                        }
                        return;
                    default:
                        if (!action.matches("brightness:([0-9]{1,2}|100)")) return;
                        int level = Integer.parseInt(action.substring(11));
                        android.view.WindowManager.LayoutParams params = activity.getWindow().getAttributes();
                        params.screenBrightness = Math.max(5, level) / 100f;
                        activity.getWindow().setAttributes(params);
                }
                timer.removeCallbacks(tick);
                timer.postDelayed(tick, 500);
            }
        });
        view.postWebMessage(new WebMessage("gv-deck-v1", new WebMessagePort[]{ports[1]}), target);
        resume(foreground);
    }

    void resume(boolean active) {
        foreground = active;
        timer.removeCallbacks(tick);
        if (active && port != null) timer.postDelayed(tick, 1000);
    }

    void close() {
        timer.removeCallbacks(tick);
        if (port != null) port.close();
        port = null;
    }

    private void report() {
        if (port == null || !foreground || !activity.hasWindowFocus()) return;
        Intent battery = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) return;
        int level = LocalAction.percent(battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
            battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean portrait = activity.getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT;
        float brightness = activity.getWindow().getAttributes().screenBrightness;
        try {
            JSONObject data = new JSONObject().put("platform", "Android").put("appVersion", "0.3.0")
                .put("orientation", portrait ? "portrait" : "landscape")
                .put("charging", status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL);
            if (level >= 0) data.put("batteryLevelPercent", level);
            if (brightness >= 0) data.put("screenBrightnessPercent", Math.round(brightness * 100));
            port.postMessage(new WebMessage(data.toString()));
        } catch (JSONException | IllegalStateException error) {
            close();
        }
    }
}
