package com.iritech.irissample;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Worker chạy nền định kỳ (WorkManager) để kiểm tra thông báo mới từ máy chủ
 * ngay cả khi người dùng đã thu nhỏ hoặc đóng ứng dụng, sau đó đẩy ra thanh thông báo điện thoại.
 */
public final class NotificationPollWorker extends Worker {
    static final String WORK_NAME = "app-background-notification-poll";

    public NotificationPollWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void schedule(Context context) {
        if (context == null) return;
        try {
            AppSystemNotifier.ensureChannel(context);
            Constraints constraints = new Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build();
            PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                    NotificationPollWorker.class, 15, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build();
            WorkManager.getInstance(context.getApplicationContext())
                    .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
        } catch (RuntimeException ignored) { }
    }

    public static void cancel(Context context) {
        if (context == null) return;
        try {
            WorkManager.getInstance(context.getApplicationContext()).cancelUniqueWork(WORK_NAME);
        } catch (RuntimeException ignored) { }
    }

    @NonNull
    @Override
    public Result doWork() {
        Context app = getApplicationContext();
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(app);

        String scope = SmartScheduleReminders.scope(app);
        String email = SmartScheduleReminders.email(app);
        if (scope == null || email == null || email.trim().isEmpty()) {
            return Result.success();
        }

        DatabaseHelper dbHelper = DatabaseHelper.getInstance(app);
        String role = dbHelper.getAdminRole(email);
        if (role == null || role.trim().isEmpty()) {
            return Result.success();
        }

        // 1. Nhắc sao lưu offline (chỉ Super Admin — BackupReminder đã kiểm tra quyền BACKUP)
        if (!prefs.isServerMode()) {
            int overdue = BackupReminder.overdueDays(app, dbHelper);
            if (overdue >= 0) {
                AppSystemNotifier.showBackupReminderAlert(app, overdue);
            }
        }

        // 2. Cảnh báo chuyên cần ngoài điện thoại cho các môn giảng viên phụ trách (vắng >= 20%)
        List<SmartSchedulePlanner.Course> courses = SmartScheduleRepository.courses(app, email);
        checkTeacherAttendanceWarnings(app, dbHelper, courses);

        if (!prefs.isServerMode() || prefs.isScopeInvalid() || prefs.isAccountTransitionPending()) {
            return Result.success();
        }

        // 3. Nhắc nếu còn thay đổi chưa đồng bộ được lên máy chủ
        checkPendingSyncOutbox(app, dbHelper);

        String token = prefs.getAuthToken();
        String server = prefs.getServerUrl();
        if (token == null || token.trim().isEmpty() || server == null || server.trim().isEmpty()) {
            return Result.success();
        }

        String recipientKey = AppNotificationStore.recipientKey(role, email, server);
        if (recipientKey.isEmpty()) {
            return Result.success();
        }

        String baseUrl = server.trim();
        if (!baseUrl.endsWith("/")) baseUrl += "/";

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();

        long nowMs = System.currentTimeMillis();

        for (SmartSchedulePlanner.Course course : courses) {
            if (course == null || course.id == null || course.id.trim().isEmpty()) continue;
            if (!scope.equals(SmartScheduleReminders.scope(app))) return Result.success();

            String url = baseUrl + "api/v1/subjects/" + course.id + "/face-requests";
            Request req = new Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer " + token)
                    .get()
                    .build();
            try (Response resp = client.newCall(req).execute()) {
                if (!resp.isSuccessful()) continue;
                ResponseBody body = resp.body();
                if (body == null) continue;
                JSONObject data = new JSONObject(body.string());
                JSONArray items = data.optJSONArray("items");
                if (items == null) continue;
                for (int i = 0; i < items.length(); i++) {
                    JSONObject row = items.optJSONObject(i);
                    if (row == null) continue;
                    String requestId = row.optString("request_id", "").trim();
                    if (requestId.isEmpty()) continue;
                    String studentName = row.optString("full_name", "").trim();
                    String studentId = row.optString("student_id", "").trim();
                    String who = !studentName.isEmpty() ? studentName : studentId;
                    AppNotificationStore.NotificationItem notif = new AppNotificationStore.NotificationItem(
                            "face_req:" + requestId,
                            AppNotificationStore.TYPE_FACE_REQUEST,
                            "Yêu cầu duyệt khuôn mặt",
                            course.name + (who.isEmpty() ? "" : " · " + who),
                            course.id,
                            nowMs,
                            false);
                    // recordIfNew tự động đẩy ra thanh thông báo hệ thống qua AppSystemNotifier.show()
                    AppNotificationStore.recordIfNew(app, recipientKey, notif);
                }
            } catch (Exception ignored) { }
        }
        return Result.success();
    }

    private static void checkTeacherAttendanceWarnings(Context app, DatabaseHelper dbHelper,
                                                       List<SmartSchedulePlanner.Course> courses) {
        try {
            android.database.sqlite.SQLiteDatabase db = dbHelper.getReadableDatabase();
            for (SmartSchedulePlanner.Course course : courses) {
                if (course == null || course.id == null || course.id.trim().isEmpty()) continue;
                AttendanceSummary summary = AttendanceSummary.load(db, course.id, null, null);
                int danger = 0;
                for (AttendanceSummary.Row row : summary.rows) {
                    if (row.level() == AttendanceSummary.Level.DANGER) danger++;
                }
                if (danger > 0) {
                    AppSystemNotifier.showTeacherAttendanceWarning(app, course.id, course.name, danger);
                }
            }
        } catch (RuntimeException ignored) { }
    }

    private static void checkPendingSyncOutbox(Context app, DatabaseHelper dbHelper) {
        try (android.database.Cursor c = dbHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM sync_outbox WHERE status IN ('PENDING','FAILED')", null)) {
            if (c.moveToFirst()) {
                int pending = c.getInt(0);
                if (pending > 0) {
                    AppSystemNotifier.showSyncPendingAlert(app, pending);
                }
            }
        } catch (RuntimeException ignored) { }
    }
}
