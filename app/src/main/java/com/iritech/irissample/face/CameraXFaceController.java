package com.iritech.irissample.face;

import android.content.Context;
import android.util.Log;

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

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Bộ điều khiển CameraX dùng chung (Preview + ImageAnalysis),
 * tự động xử lý xoay ảnh theo cảm biến, đổi camera trước/sau và bật tắt đèn flash.
 * Tách riêng khỏi Activity để giảm phụ thuộc vào android.hardware.Camera đã lỗi thời.
 */
public final class CameraXFaceController {
    private static final String TAG = "CameraXFaceController";

    public interface FrameConsumer {
        void onFrame(@NonNull ImageProxy imageProxy, int rotationDegrees, boolean isFrontCamera);
    }

    public interface ErrorCallback {
        void onCameraError(@NonNull Throwable error);
    }

    private final Context appContext;
    private final ExecutorService analysisExecutor = Executors.newSingleThreadExecutor();
    private ProcessCameraProvider cameraProvider;
    private Camera activeCamera;
    private boolean useFrontCamera = true;
    private boolean torchEnabled = false;

    public CameraXFaceController(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    public boolean isFrontCamera() {
        return useFrontCamera;
    }

    public void setFrontCamera(boolean front) {
        this.useFrontCamera = front;
    }

    public void start(@NonNull LifecycleOwner owner,
                      @NonNull PreviewView previewView,
                      @NonNull FrameConsumer consumer,
                      @NonNull ErrorCallback onError) {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(appContext);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindUseCases(owner, previewView, consumer);
            } catch (ExecutionException | InterruptedException | RuntimeException e) {
                Log.e(TAG, "Failed to start CameraX", e);
                onError.onCameraError(e);
            }
        }, ContextCompat.getMainExecutor(appContext));
    }

    public void toggleCamera(@NonNull LifecycleOwner owner,
                             @NonNull PreviewView previewView,
                             @NonNull FrameConsumer consumer,
                             @NonNull ErrorCallback onError) {
        useFrontCamera = !useFrontCamera;
        torchEnabled = false;
        if (cameraProvider != null) {
            try {
                bindUseCases(owner, previewView, consumer);
            } catch (RuntimeException e) {
                onError.onCameraError(e);
            }
        } else {
            start(owner, previewView, consumer, onError);
        }
    }

    public boolean setTorchEnabled(boolean enabled) {
        if (activeCamera == null || !activeCamera.getCameraInfo().hasFlashUnit()) {
            return false;
        }
        torchEnabled = enabled;
        activeCamera.getCameraControl().enableTorch(enabled);
        return true;
    }

    public boolean isTorchEnabled() {
        return torchEnabled;
    }

    public void stop() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        activeCamera = null;
        torchEnabled = false;
    }

    public void release() {
        stop();
        analysisExecutor.shutdownNow();
    }

    private void bindUseCases(@NonNull LifecycleOwner owner,
                              @NonNull PreviewView previewView,
                              @NonNull FrameConsumer consumer) {
        cameraProvider.unbindAll();

        CameraSelector selector = useFrontCamera
                ? CameraSelector.DEFAULT_FRONT_CAMERA
                : CameraSelector.DEFAULT_BACK_CAMERA;

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        ImageAnalysis analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        final boolean frontSnapshot = useFrontCamera;
        analysis.setAnalyzer(analysisExecutor, imageProxy -> {
            try {
                consumer.onFrame(imageProxy, imageProxy.getImageInfo().getRotationDegrees(), frontSnapshot);
            } finally {
                imageProxy.close();
            }
        });

        activeCamera = cameraProvider.bindToLifecycle(owner, selector, preview, analysis);
    }
}
