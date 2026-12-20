package app.gentlevanguard.deck;

import android.app.Activity;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.*;
import org.json.*;

// A single capability for this session. No JavascriptInterface or access to files, intents or system settings.
final class PhoneLink {
    private final Activity activity;
    private long lastVibration;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final String session = java.util.UUID.randomUUID().toString();
    private BoardTransport transport;
    private boolean busy;
    private final Runnable tick = this::report;

    PhoneLink(Activity activity) { this.activity = activity; }

    void attach(BoardTransport current) {
        if (!activity.getSharedPreferences("deck",0).getBoolean("nativeRemote",false)) return;
        transport=current;
        timer.removeCallbacks(tick);
        timer.postDelayed(tick, 1000);
    }
    private boolean visible(){
        return transport!=null && activity.hasWindowFocus() &&
            !activity.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked() &&
            activity.getSystemService(PowerManager.class).isInteractive();
    }
    private void receive(String action){
        if(!visible() || action.isEmpty()) return;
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
    }

    void close() {
        timer.removeCallbacks(tick);
        transport=null;
        busy=false;
    }

    private void report() {
        if(transport==null)return;
        timer.postDelayed(tick,2500);
        if(!visible() || busy)return;
        Intent battery = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) return;
        int level = LocalAction.percent(battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
            battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean portrait = activity.getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT;
        float brightness = activity.getWindow().getAttributes().screenBrightness;
        try {
            JSONObject data = new JSONObject().put("session",session)
                .put("orientation", portrait ? "portrait" : "landscape")
                .put("charging", status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL);
            if (level >= 0) data.put("batteryLevelPercent", level);
            if (brightness >= 0) data.put("screenBrightnessPercent", Math.round(brightness * 100));
            BoardTransport owner=transport;
            busy=true;
            owner.report(data,action->{
                if(transport!=owner)return;
                busy=false;
                receive(action);
            });
        } catch (JSONException | IllegalStateException error) {
            close();
        }
    }
}
