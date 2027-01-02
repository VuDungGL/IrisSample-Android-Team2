package com.iritech.irissample;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Widget màn hình chính: buổi dạy gần nhất. Chỉ hiện tên môn và giờ học, không có tên sinh viên.
 * Lịch vẫn hiện khi phiên hết hạn; bấm vào thì qua màn đăng nhập như lối tắt.
 */
public class NextClassWidget extends AppWidgetProvider {
    private static final String PREFS = "next_class_widget", OWNER = "owner", STUDENT_OWNER = "student_owner";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        PendingResult result = goAsync();
        new Thread(() -> {
            try { draw(context.getApplicationContext()); }
            finally { if (result != null) result.finish(); }
        }, "next-class-widget").start();
    }

    /** Người đang đăng nhập là chủ của widget cho tới khi họ tự đăng xuất. */
    static void signedIn(Context context, String email) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(OWNER, email)
                .remove(STUDENT_OWNER)
                .apply();
        refresh(context);
    }

    static void studentSignedIn(Context context, String studentId) {
        if (context == null || studentId == null || studentId.trim().isEmpty()) return;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(STUDENT_OWNER, studentId.trim())
                .remove(OWNER)
                .apply();
        refresh(context);
    }

    static void signedOut(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove(OWNER)
                .remove(STUDENT_OWNER)
                .apply();
        refresh(context);
    }

    static void refresh(Context context) {
        int[] ids = ids(context);
        if (ids.length > 0) context.sendBroadcast(intent(context, ids));
    }

    private static int[] ids(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager == null ? null
                : manager.getAppWidgetIds(new ComponentName(context, NextClassWidget.class));
        return ids == null ? new int[0] : ids;
    }

    private static Intent intent(Context context, int[] ids) {
        return new Intent(context, NextClassWidget.class).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
    }

    private static void draw(Context context) {
        int[] ids = ids(context);
        if (ids.length == 0) return;
        long now = System.currentTimeMillis();
        String studentId = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(STUDENT_OWNER, null);
        if (studentId != null && !studentId.isEmpty()) {
            SmartSchedulePlanner.Occurrence nextStudent = nextForStudent(context, studentId, now);
            AppWidgetManager.getInstance(context).updateAppWidget(ids, studentViews(context, nextStudent, now));
            if (nextStudent != null) scheduleNextRedraw(context, ids, nextStudent, now);
            return;
        }
        SmartSchedulePlanner.Occurrence next = null;
        boolean known = true;
        try { next = next(context, now); }
        catch (RuntimeException unavailable) {
            known = false;
            if (!(unavailable instanceof SecurityException))
                Log.w("NextClassWidget", "Cannot read schedule", unavailable);
        }
        AppWidgetManager.getInstance(context).updateAppWidget(ids, views(context, next, known, now));
        if (next == null) return;
        scheduleNextRedraw(context, ids, next, now);
    }

    private static void scheduleNextRedraw(Context context, int[] ids, SmartSchedulePlanner.Occurrence next, long now) {
        // Vẽ lại đúng lúc vào lớp hoặc tan lớp; lịch 30 phút của hệ thống quá thưa cho việc này.
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        alarms.set(AlarmManager.RTC, next.ongoing(now) ? next.end : next.start,
                PendingIntent.getBroadcast(context, 0, intent(context, ids),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    static SmartSchedulePlanner.Occurrence nextForStudent(Context context, String studentId, long now) {
        StudentSelfApi.CoursePage cached = StudentSelfCache.loadCourses(context, studentId);
        if (cached == null || cached.items == null || cached.items.isEmpty()) return null;
        List<SmartSchedulePlanner.Course> list = new java.util.ArrayList<>();
        for (StudentSelfApi.Course c : cached.items) {
            if (c == null || c.subject_id == null || c.time_slot == null) continue;
            list.add(new SmartSchedulePlanner.Course(
                    c.subject_id,
                    c.subject_name != null ? c.subject_name : c.subject_id,
                    c.time_slot,
                    c.semester_start_date,
                    c.semester_end_date));
        }
        List<SmartSchedulePlanner.Occurrence> rows = SmartSchedulePlanner.upcoming(list, now, 8);
        return rows.isEmpty() ? null : rows.get(0);
    }

    static RemoteViews studentViews(Context context, SmartSchedulePlanner.Occurrence next, long now) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_next_class);
        views.setTextViewText(R.id.widgetPhase, context.getString(next == null ? R.string.shortcut_schedule
                : next.ongoing(now) ? R.string.home_now : R.string.home_next));
        views.setTextViewText(R.id.widgetClass, next != null ? next.course.name
                : context.getString(R.string.widget_no_class));
        views.setViewVisibility(R.id.widgetTime, next == null ? View.GONE : View.VISIBLE);
        if (next != null) views.setTextViewText(R.id.widgetTime, time(next, now));
        views.setViewVisibility(R.id.widgetAction, View.VISIBLE);
        views.setTextViewText(R.id.widgetAction, "Quét QR điểm danh →");
        Intent open = StudentSession.current(context) != null
                ? new Intent(context, StudentSelfActivity.class).putExtra("open_qr_scan", true)
                : new Intent(context, LoginActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(context, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return views;
    }

    /** null: tuần tới không có buổi nào. Ném SecurityException khi chưa ai đăng nhập. */
    static SmartSchedulePlanner.Occurrence next(Context context, long now) {
        String owner = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(OWNER, null);
        if (owner == null) throw new SecurityException();
        List<SmartSchedulePlanner.Occurrence> rows =
                SmartSchedulePlanner.upcoming(SmartScheduleRepository.courses(context, owner), now, 8);
        return rows.isEmpty() ? null : rows.get(0);
    }

    static RemoteViews views(Context context, SmartSchedulePlanner.Occurrence next, boolean known, long now) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_next_class);
        views.setTextViewText(R.id.widgetPhase, context.getString(next == null ? R.string.shortcut_schedule
                : next.ongoing(now) ? R.string.home_now : R.string.home_next));
        views.setTextViewText(R.id.widgetClass, next != null ? next.course.name
                : context.getString(known ? R.string.widget_no_class : R.string.widget_sign_in));
        views.setViewVisibility(R.id.widgetTime, next == null ? View.GONE : View.VISIBLE);
        if (next != null) views.setTextViewText(R.id.widgetTime, time(next, now));
        views.setViewVisibility(R.id.widgetAction, next == null ? View.GONE : View.VISIBLE);
        if (next != null) views.setTextViewText(R.id.widgetAction, "Mở lớp →");
        Intent open = new Intent(context, LoginActivity.class).setAction(AppShortcuts.NEXT_CLASS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        views.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return views;
    }

    /** Ngày và giờ nằm trên hai dòng riêng để luôn thấy giờ kết thúc. */
    static String time(SmartSchedulePlanner.Occurrence row, long now) {
        String day = format("EEE dd/MM", row.start);
        return (day.equals(format("EEE dd/MM", now)) ? "Hôm nay" : day) + "\n"
                + format("HH:mm", row.start) + " – " + format("HH:mm", row.end);
    }

    private static String format(String pattern, long at) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, new Locale("vi", "VN"));
        format.setTimeZone(SmartSchedulePlanner.ZONE);
        return format.format(new Date(at));
    }
}
