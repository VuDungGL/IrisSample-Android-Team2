package com.iritech.irissample;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.widget.Toast;

import androidx.fragment.app.FragmentActivity;

/**
 * Hỗ trợ khóa màn hình điểm danh (Screen Pinning / Lock Task) khi giảng viên đưa điện thoại
 * cho sinh viên tự quét khuôn mặt. Để mở khóa phải xác thực PIN/vân tay của giảng viên.
 */
final class ScreenLockGuard {
    private ScreenLockGuard() {}

    static boolean isLocked(Context context) {
        if (context == null) return false;
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return am.getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE;
        }
        //noinspection deprecation
        return am.isInLockTaskMode();
    }

    static boolean lock(Activity activity) {
        if (activity == null) return false;
        try {
            activity.startLockTask();
            AppNotice.makeText(activity, "Đã khóa màn hình điểm danh. Cần xác thực giảng viên để thoát.", Toast.LENGTH_SHORT).show();
            return true;
        } catch (RuntimeException e) {
            AppNotice.makeText(activity, "Thiết bị không hỗ trợ khóa màn hình ứng dụng", Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    static void requestUnlock(FragmentActivity activity, Runnable onUnlocked) {
        if (activity == null) return;
        if (!isLocked(activity)) {
            if (onUnlocked != null) onUnlocked.run();
            return;
        }
        String email = AccessPolicy.email();
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(activity);
        BiometricAuthHelper.showBiometricPrompt(
                activity,
                "Mở khóa màn hình điểm danh",
                "Xác thực giảng viên để thoát chế độ khóa",
                email == null ? "" : email,
                dbHelper,
                new BiometricAuthHelper.AuthCallback() {
                    @Override public void onAuthSuccess() {
                        stopLock(activity);
                        if (onUnlocked != null) onUnlocked.run();
                    }
                    @Override public void onAuthFailed() { }
                    @Override public void onAuthError(String errorMessage) {
                        if (errorMessage != null && !errorMessage.isEmpty()) {
                            AppNotice.makeText(activity, errorMessage, Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private static void stopLock(Activity activity) {
        try {
            activity.stopLockTask();
            AppNotice.makeText(activity, "Đã mở khóa màn hình điểm danh", Toast.LENGTH_SHORT).show();
        } catch (RuntimeException ignored) { }
    }
}
