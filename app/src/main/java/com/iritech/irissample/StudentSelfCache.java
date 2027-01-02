package com.iritech.irissample;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Lưu cache cục bộ (offline-first) cho màn hình sinh viên theo từng mã sinh viên,
 * giúp sinh viên xem lại lịch học và chuyên cần gần nhất khi mất mạng / Wi-Fi yếu.
 */
final class StudentSelfCache {
    private static final String PREFS = "student_self_offline_cache";
    private static final Gson GSON = new Gson();

    private StudentSelfCache() {}

    static void saveCourses(Context context, String studentId, StudentSelfApi.CoursePage page) {
        if (context == null || studentId == null || page == null || page.items == null) return;
        prefs(context).edit()
                .putString(key(studentId, "courses"), GSON.toJson(page))
                .putLong(key(studentId, "saved_at"), System.currentTimeMillis())
                .apply();
    }

    static StudentSelfApi.CoursePage loadCourses(Context context, String studentId) {
        if (context == null || studentId == null) return null;
        String raw = prefs(context).getString(key(studentId, "courses"), null);
        if (raw == null || raw.isEmpty()) return null;
        try {
            StudentSelfApi.CoursePage page = GSON.fromJson(raw, StudentSelfApi.CoursePage.class);
            return page != null && page.items != null ? page : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static void saveSummary(Context context, String studentId, StudentSelfApi.Summary summary) {
        if (context == null || studentId == null || summary == null || summary.items == null) return;
        prefs(context).edit()
                .putString(key(studentId, "summary"), GSON.toJson(summary))
                .putLong(key(studentId, "saved_at"), System.currentTimeMillis())
                .apply();
    }

    static StudentSelfApi.Summary loadSummary(Context context, String studentId) {
        if (context == null || studentId == null) return null;
        String raw = prefs(context).getString(key(studentId, "summary"), null);
        if (raw == null || raw.isEmpty()) return null;
        try {
            StudentSelfApi.Summary summary = GSON.fromJson(raw, StudentSelfApi.Summary.class);
            return summary != null && summary.items != null ? summary : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static void saveHistory(Context context, String studentId, StudentSelfApi.HistoryPage history) {
        if (context == null || studentId == null || history == null || history.items == null) return;
        prefs(context).edit()
                .putString(key(studentId, "history"), GSON.toJson(history))
                .putLong(key(studentId, "saved_at"), System.currentTimeMillis())
                .apply();
    }

    static StudentSelfApi.HistoryPage loadHistory(Context context, String studentId) {
        if (context == null || studentId == null) return null;
        String raw = prefs(context).getString(key(studentId, "history"), null);
        if (raw == null || raw.isEmpty()) return null;
        try {
            StudentSelfApi.HistoryPage history = GSON.fromJson(raw, StudentSelfApi.HistoryPage.class);
            return history != null && history.items != null ? history : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static long savedAtMillis(Context context, String studentId) {
        if (context == null || studentId == null) return 0L;
        return prefs(context).getLong(key(studentId, "saved_at"), 0L);
    }

    static String savedAtLabel(Context context, String studentId) {
        long at = savedAtMillis(context, studentId);
        if (at <= 0L) return "";
        SimpleDateFormat fmt = new SimpleDateFormat("HH:mm dd/MM", Locale.getDefault());
        return fmt.format(new Date(at));
    }

    static void clear(Context context, String studentId) {
        if (context == null || studentId == null) return;
        prefs(context).edit()
                .remove(key(studentId, "courses"))
                .remove(key(studentId, "summary"))
                .remove(key(studentId, "history"))
                .remove(key(studentId, "saved_at"))
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(String studentId, String suffix) {
        return studentId + "_" + suffix;
    }
}
