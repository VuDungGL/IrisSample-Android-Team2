package com.iritech.irissample;

import android.app.Activity;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Keep password stretching off the UI thread, including on older Android devices. */
final class CheckinPasswordVerifier {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    interface Result { void accept(String name); }
    private CheckinPasswordVerifier() {}
    static void verify(Activity activity, DatabaseHelper helper, String id, String password, Result result) {
        WORKER.execute(() -> {
            try {
                String name = helper.verifyCheckinPassword(id, password);
                activity.runOnUiThread(() -> {
                    if (!activity.isDestroyed() && !activity.isFinishing()) result.accept(name);
                });
            } catch (RuntimeException failure) {
                activity.runOnUiThread(() -> {
                    if (!activity.isDestroyed() && !activity.isFinishing())
                        Toast.makeText(activity, "Không thể xác minh mật khẩu. Vui lòng thử lại.", Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
