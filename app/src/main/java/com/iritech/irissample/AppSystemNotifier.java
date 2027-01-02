package com.iritech.irissample;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/**
 * Hiển thị thông báo hệ thống ngoài màn hình điện thoại (status bar / heads-up / lock screen)
 * cho các sự kiện mới được ghi vào AppNotificationStore (duyệt khuôn mặt, kết quả duyệt, v.v.).
 */
public final class AppSystemNotifier {
    public static final String CHANNEL_ID = "app_realtime_alerts";
    public static final String CHANNEL_QR_LIVE = "qr_live_session";
    private static final String CHANNEL_NAME = "Thông báo duyệt & hệ thống";
    private static final String CHANNEL_QR_NAME = "Phiên điểm danh QR đang mở";
    private static final int ID_QR_LIVE = 41001;
    private static final int ID_BACKUP_REMINDER = 41002;
    private static final int ID_SYNC_ALERT = 41003;
    private static final int REQUEST_POST_NOTIFICATIONS = 9042;
    private static final String PREFS = "app_system_notifier";
    private static final String KEY_ASKED_PERMISSION = "asked_post_notifications";

    private AppSystemNotifier() {}

    public static void ensureChannel(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = (NotificationManager) context.getApplicationContext()
                .getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Thông báo yêu cầu duyệt khuôn mặt và cập nhật trạng thái ngay cả khi đang ngoài ứng dụng.");
        channel.enableVibration(true);
        channel.setShowBadge(true);
        manager.createNotificationChannel(channel);

        NotificationChannel qrChannel = new NotificationChannel(
                CHANNEL_QR_LIVE, CHANNEL_QR_NAME, NotificationManager.IMPORTANCE_LOW);
        qrChannel.setDescription("Hiển thị tiến độ trực tiếp khi giảng viên đang mở phiên điểm danh QR.");
        qrChannel.setShowBadge(false);
        manager.createNotificationChannel(qrChannel);
    }

    public static boolean canPost(Context context) {
        if (context == null) return false;
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Hỏi quyền thông báo Android 13+ đúng một lần khi mở app. */
    public static void requestPermissionIfNeeded(Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < 33) return;
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Context app = activity.getApplicationContext();
        if (app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ASKED_PERMISSION, false)) {
            return;
        }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_ASKED_PERMISSION, true).apply();
        ActivityCompat.requestPermissions(activity,
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQUEST_POST_NOTIFICATIONS);
    }

    public static boolean show(Context context, AppNotificationStore.NotificationItem item) {
        return show(context, item, 1);
    }

    public static boolean show(Context context, AppNotificationStore.NotificationItem item, int badgeCount) {
        if (context == null || item == null || item.eventId.isEmpty()) return false;
        Context app = context.getApplicationContext();
        if (!canPost(app)) return false;
        try {
            ensureChannel(app);
            NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return false;

            Intent launch = new Intent(app, LoginActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int id = item.eventId.hashCode();
            PendingIntent tap = PendingIntent.getActivity(
                    app, id, launch,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            String title = item.title.isEmpty() ? app.getString(R.string.app_name) : item.title;
            String body = item.body.isEmpty() ? "Bạn có thông báo mới trong ứng dụng." : item.body;

            Notification publicVersion = new NotificationCompat.Builder(app, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_modern_course)
                    .setContentTitle(title)
                    .setContentText("Mở ứng dụng để xem chi tiết.")
                    .build();

            Notification notification = new NotificationCompat.Builder(app, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_modern_course)
                    .setColor(ContextCompat.getColor(app, R.color.colorPrimary))
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setNumber(Math.max(1, badgeCount))
                    .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
                    .setWhen(item.createdAtMs > 0L ? item.createdAtMs : System.currentTimeMillis())
                    .setShowWhen(true)
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicVersion)
                    .build();

            manager.notify(id, notification);
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Ghim thanh tiến độ trực tiếp khi giảng viên đang mở phiên QR (Ongoing Live Notification). */
    public static void showOngoingQrSession(Context context, String subjectId, String subjectName,
                                            int checkedIn, int enrolled) {
        if (context == null || !canPost(context)) return;
        Context app = context.getApplicationContext();
        try {
            ensureChannel(app);
            NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;

            Intent open = QrAttendanceActivity.intent(app, subjectId);
            open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent tap = PendingIntent.getActivity(
                    app, ID_QR_LIVE, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            String title = "Đang mở QR: " + (subjectName == null || subjectName.isEmpty() ? subjectId : subjectName);
            String body = "Đã điểm danh: " + checkedIn + "/" + enrolled + " sinh viên • Bấm để quay lại";
            NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL_QR_LIVE)
                    .setSmallIcon(R.drawable.ic_student_qr)
                    .setColor(ContextCompat.getColor(app, R.color.colorPrimary))
                    .setContentTitle(title)
                    .setContentText(body)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                    .setContentIntent(tap);
            if (enrolled > 0) {
                builder.setProgress(enrolled, Math.min(checkedIn, enrolled), false);
            }
            manager.notify(ID_QR_LIVE, builder.build());
        } catch (RuntimeException ignored) { }
    }

    public static void cancelOngoingQrSession(Context context) {
        if (context == null) return;
        try {
            NotificationManager manager = (NotificationManager) context.getApplicationContext()
                    .getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(ID_QR_LIVE);
        } catch (RuntimeException ignored) { }
    }

    /** Cảnh báo ngoài điện thoại cho giảng viên khi có sinh viên chạm ngưỡng vắng đỏ (>= 20%). */
    public static void showTeacherAttendanceWarning(Context context, String subjectId,
                                                    String subjectName, int dangerCount) {
        if (context == null || dangerCount <= 0 || !canPost(context)) return;
        String key = "warn_teacher_" + subjectId + "_" + todayStamp();
        if (!markOncePerDay(context, key)) return;
        Context app = context.getApplicationContext();
        try {
            ensureChannel(app);
            NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;

            Intent open = new Intent(app, AttendanceWarningActivity.class);
            open.putExtra("subject_id", subjectId);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int id = key.hashCode();
            PendingIntent tap = PendingIntent.getActivity(
                    app, id, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            String name = (subjectName == null || subjectName.isEmpty()) ? subjectId : subjectName;
            String body = dangerCount + " sinh viên môn " + name + " đã vượt ngưỡng vắng 20%. Bấm để xem danh sách cảnh báo.";
            Notification n = new NotificationCompat.Builder(app, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_modern_course)
                    .setColor(ContextCompat.getColor(app, R.color.colorError))
                    .setContentTitle("Cảnh báo chuyên cần")
                    .setContentText(body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .build();
            manager.notify(id, n);
        } catch (RuntimeException ignored) { }
    }

    /** Cảnh báo cá nhân ngoài điện thoại cho sinh viên khi môn học chạm ngưỡng vắng >= 15%. */
    public static void showStudentAbsenceWarning(Context context, String subjectId,
                                                 String subjectName, int absentPercent) {
        if (context == null || absentPercent < AttendanceSummary.WARNING_PERCENT || !canPost(context)) return;
        String key = "warn_student_" + subjectId + "_" + todayStamp();
        if (!markOncePerDay(context, key)) return;
        String name = (subjectName == null || subjectName.isEmpty()) ? subjectId : subjectName;
        String body = "Môn " + name + ": tỷ lệ vắng hiện là " + absentPercent
                + "%. Hãy chú ý chuyên cần để tránh vượt ngưỡng cấm thi.";
        show(context, new AppNotificationStore.NotificationItem(
                key, AppNotificationStore.TYPE_FACE_STATUS,
                "Nhắc nhở chuyên cần", body, subjectId, System.currentTimeMillis(), false), 1);
    }

    /** Nhắc sao lưu dữ liệu (chỉ dành cho Super Admin ở chế độ Offline). */
    public static void showBackupReminderAlert(Context context, int overdueDays) {
        if (context == null || overdueDays < 0 || !canPost(context)) return;
        String key = "backup_alert_" + todayStamp();
        if (!markOncePerDay(context, key)) return;
        Context app = context.getApplicationContext();
        try {
            ensureChannel(app);
            NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;
            Intent open = new Intent(app, BackupRestoreActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent tap = PendingIntent.getActivity(
                    app, ID_BACKUP_REMINDER, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            String body = overdueDays == 0
                    ? "Bạn có dữ liệu điểm danh offline nhưng chưa sao lưu lần nào. Bấm để sao lưu ngay."
                    : "Đã " + overdueDays + " ngày chưa sao lưu cơ sở dữ liệu offline. Bấm để sao lưu ngay.";
            Notification n = new NotificationCompat.Builder(app, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_modern_course)
                    .setColor(ContextCompat.getColor(app, R.color.colorWarning))
                    .setContentTitle("Nhắc sao lưu dữ liệu (Super Admin)")
                    .setContentText(body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .build();
            manager.notify(ID_BACKUP_REMINDER, n);
        } catch (RuntimeException ignored) { }
    }

    /** Nhắc khi có dữ liệu điểm danh chưa đồng bộ được lên máy chủ (Giảng viên / Super Admin). */
    public static void showSyncPendingAlert(Context context, int pendingCount) {
        if (context == null || pendingCount <= 0 || !canPost(context)) return;
        String key = "sync_alert_" + todayStamp();
        if (!markOncePerDay(context, key)) return;
        Context app = context.getApplicationContext();
        try {
            ensureChannel(app);
            NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;
            Intent open = SyncCenterActivity.intent(app);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent tap = PendingIntent.getActivity(
                    app, ID_SYNC_ALERT, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            String body = "Còn " + pendingCount + " thay đổi chưa đồng bộ lên máy chủ. Mở Trung tâm đồng bộ để kiểm tra.";
            Notification n = new NotificationCompat.Builder(app, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_modern_course)
                    .setColor(ContextCompat.getColor(app, R.color.colorWarning))
                    .setContentTitle("Đồng bộ dữ liệu cần chú ý")
                    .setContentText(body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .build();
            manager.notify(ID_SYNC_ALERT, n);
        } catch (RuntimeException ignored) { }
    }

    private static String todayStamp() {
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT);
        fmt.setTimeZone(SmartSchedulePlanner.ZONE);
        return fmt.format(new java.util.Date());
    }

    private static boolean markOncePerDay(Context context, String key) {
        android.content.SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(key, false)) return false;
        prefs.edit().putBoolean(key, true).apply();
        return true;
    }
}
