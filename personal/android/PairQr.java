package app.gentlevanguard.deck;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.hardware.Camera;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.Toast;
import java.io.IOException;

// Only transient luminance frames. No images, intents, links or accounts leave the app.
@SuppressWarnings("deprecation")
final class PairQr {
    static final int REQUEST = 706;
    private final DeckActivity app;
    private AlertDialog dialog;
    private Camera camera;
    private SurfaceHolder active;
    private String wifi;
    PairQr(DeckActivity app) { this.app = app; }

    void scan(String origin) {
        pause();
        wifi = origin;
        if (app.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            app.requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST);
        } else permission();
    }
    void permission() {
        if (app.isDestroyed()) return;
        if (app.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            fallback();
            return;
        }
        SurfaceView view = new SurfaceView(app);
        dialog = new AlertDialog.Builder(app)
                .setTitle(app.tr("Apuntá al QR de GV Deck", "Scan the GV Deck QR code", "Aponte para o QR do GV Deck"))
                .setView(view).setNegativeButton(android.R.string.cancel,null).create();
        view.getHolder().addCallback(new SurfaceHolder.Callback() {
            public void surfaceCreated(SurfaceHolder surface) {
                if (dialog == null || !dialog.isShowing()) return;
                try {
                    active = surface;
                    camera = Camera.open();
                    Camera.CameraInfo info = new Camera.CameraInfo();
                    Camera.getCameraInfo(0, info);
                    int rotation = app.getWindowManager().getDefaultDisplay().getRotation() * 90;
                    camera.setDisplayOrientation((info.orientation - rotation + 360) % 360);
                    Camera.Parameters params = camera.getParameters();
                    if (params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                        params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
                    Camera.Size best = null;
                    for (Camera.Size size : params.getSupportedPreviewSizes())
                        if (size.width <= 1280 && (best == null || size.width > best.width)) best = size;
                    if (best != null) params.setPreviewSize(best.width, best.height);
                    params.setPreviewFormat(android.graphics.ImageFormat.NV21);
                    camera.setParameters(params);
                    camera.setPreviewDisplay(surface);
                    camera.startPreview();
                    camera.setOneShotPreviewCallback(PairQr.this::decode);
                } catch (RuntimeException | IOException e) { pause(); fallback(); }
            }
            public void surfaceChanged(SurfaceHolder holder, int f, int w, int h) {}
            public void surfaceDestroyed(SurfaceHolder holder) { if (active == holder) release(); }
        });
        dialog.show();
        int side = Math.min(app.getResources().getDisplayMetrics().widthPixels * 8 / 10,
            app.getResources().getDisplayMetrics().heightPixels * 55 / 100);
        boolean landscape = app.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        view.setLayoutParams(new android.widget.FrameLayout.LayoutParams(landscape ? side * 4 / 3 : side,
            landscape ? side : side * 4 / 3, android.view.Gravity.CENTER));
        dialog.setOnDismissListener(d -> { if (dialog == d) release(); });
    }
    private void decode(byte[] frame, Camera source) {
        if (camera != source || frame == null) return;
        Camera.Size size = source.getParameters().getPreviewSize();
        String trusted = wifi;
        new Thread(() -> {
            try {
                String raw = QrData.read(frame, size.width, size.height);
                QrData data = QrData.parse(raw, trusted, System.currentTimeMillis());
                app.runOnUiThread(() -> {
                    if (camera != source) return;
                    pause();
                    if ("gvdeck://test".equals(raw)) {
                        dialog = new AlertDialog.Builder(app).setTitle(app.tr("QR leído", "QR read", "QR lido"))
                            .setMessage(app.tr("La cámara funciona. Este QR de prueba conserva tu vinculación actual.",
                            "Camera working. This test keeps your current pairing.", "Câmera funcionando. Este teste mantém o vínculo atual."))
                            .setPositiveButton(android.R.string.ok,null).show();
                        return;
                    }
                    if (data == null) { fallback(); return; }
                    dialog = new AlertDialog.Builder(app)
                        .setTitle(app.tr("Vincular teléfono", "Pair phone", "Vincular telefone"))
                        .setMessage(data.wifi).setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(android.R.string.ok,(d, which) -> {
                            if (data.until <= System.currentTimeMillis()) { fallback(); return; }
                            if(data.pin!=null){app.linkPc(data);return;}
                            fallback();
                        }).show();
                });
            } catch (com.google.zxing.ReaderException | RuntimeException e) {
                app.getWindow().getDecorView().postDelayed(() -> {
                    if (camera == source) source.setOneShotPreviewCallback(this::decode);
                }, 180);
            }
        }, "DeckQR").start();
    }
    private void fallback() {
        Toast.makeText(app, app.tr("QR no disponible o vencido. Ingresá el código manualmente.",
            "QR unavailable or expired. Enter the code manually.",
            "QR indisponível ou vencido. Digite o código manualmente."), Toast.LENGTH_LONG).show();
    }
    private void release() {
        active = null;
        if (camera != null) camera.release();
        camera = null;
    }
    void pause() {
        release();
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }
}
