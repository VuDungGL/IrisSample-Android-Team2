package com.iritech.irissample;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Camera sau sử dụng CameraX (Preview + ImageAnalysis) để tự động lấy nét tốt hơn
 * và giải mã mã QR từ vùng vuông trung tâm ngoài luồng giao diện.
 */
final class QrCamera {
    /** Trả về false để camera đọc tiếp, ví dụ khi gặp mã QR không phải mã điểm danh. */
    interface Listener { boolean read(String code); }

    private final Activity host;
    private final Listener listener;
    private final Runnable error;
    private final PreviewView previewView;
    private final Button torch;
    private final ExecutorService decoder = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicBoolean accepted = new AtomicBoolean(false);

    private ProcessCameraProvider cameraProvider;
    private Camera camera;
    private boolean torchOn = false;

    QrCamera(Activity host, LinearLayout body, Listener listener, Runnable error) {
        this.host = host;
        this.listener = listener;
        this.error = () -> main.post(() -> { if (!closed.get()) error.run(); });

        FrameLayout frame = new FrameLayout(host) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int side = Math.min(MeasureSpec.getSize(widthSpec), FeatureUi.dp(host, 400));
                int exact = MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY);
                super.onMeasure(exact, exact);
            }
        };
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.bottomMargin = FeatureUi.dp(host, 16);
        body.addView(frame, params);

        previewView = new PreviewView(host);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        frame.addView(previewView, -1, -1);

        GradientDrawable border = new GradientDrawable();
        border.setStroke(FeatureUi.dp(host, 4), host.getColor(R.color.iris_glow));
        frame.setForeground(border);

        torch = FeatureUi.button(body, "Bật đèn pin");
        torch.setVisibility(View.GONE);
        torch.setOnClickListener(v -> toggleTorch());

        startCameraX();
    }

    private void startCameraX() {
        if (!(host instanceof LifecycleOwner)) {
            error.run();
            return;
        }
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(host);
        future.addListener(() -> {
            if (closed.get()) return;
            try {
                cameraProvider = future.get();
                cameraProvider.unbindAll();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(decoder, this::analyzeFrame);

                camera = cameraProvider.bindToLifecycle(
                        (LifecycleOwner) host,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis);

                if (camera.getCameraInfo().hasFlashUnit()) {
                    torch.setVisibility(View.VISIBLE);
                }
            } catch (ExecutionException | InterruptedException | RuntimeException unavailable) {
                release();
                error.run();
            }
        }, ContextCompat.getMainExecutor(host));
    }

    private void analyzeFrame(@NonNull ImageProxy image) {
        try {
            if (closed.get() || accepted.get()) return;
            String code = decodeYPlane(image);
            if (code != null) {
                main.post(() -> {
                    if (closed.get() || accepted.get()) return;
                    if (listener.read(code)) {
                        accepted.set(true);
                    }
                });
            }
        } finally {
            image.close();
        }
    }

    private static String decodeYPlane(ImageProxy image) {
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        if (planes == null || planes.length == 0) return null;
        int width = image.getWidth();
        int height = image.getHeight();
        ImageProxy.PlaneProxy yPlane = planes[0];
        ByteBuffer buffer = yPlane.getBuffer();
        int rowStride = yPlane.getRowStride();
        byte[] data = new byte[width * height];
        if (rowStride == width) {
            buffer.get(data, 0, Math.min(data.length, buffer.remaining()));
        } else {
            byte[] row = new byte[rowStride];
            for (int r = 0; r < height; r++) {
                int toRead = Math.min(rowStride, buffer.remaining());
                if (toRead < width) break;
                buffer.get(row, 0, toRead);
                System.arraycopy(row, 0, data, r * width, width);
            }
        }
        int side = Math.min(width, height);
        PlanarYUVLuminanceSource square = new PlanarYUVLuminanceSource(
                data, width, height, (width - side) / 2, (height - side) / 2, side, side, false);
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(square))).getText();
        } catch (ReaderException | RuntimeException unreadable) {
            return null;
        }
    }

    private void toggleTorch() {
        if (camera == null || !camera.getCameraInfo().hasFlashUnit()) return;
        try {
            torchOn = !torchOn;
            camera.getCameraControl().enableTorch(torchOn);
            torch.setText(torchOn ? "Tắt đèn pin" : "Bật đèn pin");
        } catch (RuntimeException unsupported) {
            torch.setVisibility(View.GONE);
        }
    }

    void close() {
        closed.set(true);
        release();
        decoder.shutdownNow();
    }

    private void release() {
        ProcessCameraProvider provider = cameraProvider;
        cameraProvider = null;
        camera = null;
        torchOn = false;
        if (provider != null) {
            main.post(() -> {
                try { provider.unbindAll(); } catch (RuntimeException ignored) { }
            });
        }
    }
}
