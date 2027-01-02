package com.iritech.irissample;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nhật ký sự kiện bất thường (trượt Liveness / giả mạo khuôn mặt / vắng khi kiểm tra đột xuất).
 * Lưu cục bộ trên thiết bị, tổng hợp cùng bảng local_spot_checks để giảng viên theo dõi.
 */
final class AnomalyLogStore {
    static final String TYPE_LIVENESS_FAIL = "LIVENESS_FAIL";
    static final String TYPE_SPOOF_DETECTED = "SPOOF_DETECTED";
    static final String TYPE_FACE_MISMATCH = "FACE_MISMATCH";
    static final String TYPE_SPOT_CHECK_MISSING = "SPOT_CHECK_MISSING";

    static final class Entry {
        final String subjectId;
        final String studentId;
        final String studentName;
        final String type;
        final String detail;
        final long occurredAt;

        Entry(String subjectId, String studentId, String studentName,
              String type, String detail, long occurredAt) {
            this.subjectId = subjectId;
            this.studentId = studentId;
            this.studentName = studentName;
            this.type = type;
            this.detail = detail;
            this.occurredAt = occurredAt;
        }
    }

    static final class Summary {
        final List<Entry> entries;
        final int livenessCount;
        final int spotCheckMissingCount;
        final Map<String, Integer> repeatByStudent;

        Summary(List<Entry> entries, int livenessCount, int spotCheckMissingCount,
                Map<String, Integer> repeatByStudent) {
            this.entries = entries;
            this.livenessCount = livenessCount;
            this.spotCheckMissingCount = spotCheckMissingCount;
            this.repeatByStudent = repeatByStudent;
        }
    }

    private AnomalyLogStore() {}

    static void ensureTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS local_anomaly_logs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "subject_id TEXT,"
                + "student_id TEXT,"
                + "event_type TEXT NOT NULL,"
                + "detail TEXT,"
                + "occurred_at INTEGER NOT NULL)");
    }

    static void record(Context context, String subjectId, String studentId, String type, String detail) {
        if (context == null || type == null) return;
        try {
            synchronized (DatabaseWriteLock.class) {
                SQLiteDatabase db = DatabaseHelper.getInstance(context.getApplicationContext())
                        .getWritableDatabase();
                ensureTable(db);
                ContentValues values = new ContentValues();
                values.put("subject_id", subjectId == null ? "" : subjectId);
                values.put("student_id", studentId == null ? "" : studentId);
                values.put("event_type", type);
                values.put("detail", detail == null ? "" : detail);
                values.put("occurred_at", System.currentTimeMillis());
                db.insert("local_anomaly_logs", null, values);
            }
        } catch (RuntimeException ignored) { }
    }

    static Summary loadForSubject(Context context, String subjectId) {
        List<Entry> all = new ArrayList<>();
        int liveness = 0;
        int spotMissing = 0;
        Map<String, Integer> repeats = new HashMap<>();

        if (context == null) {
            return new Summary(all, 0, 0, repeats);
        }

        SQLiteDatabase db = DatabaseHelper.getInstance(context.getApplicationContext())
                .getWritableDatabase();
        ensureTable(db);
        SpotCheckStore.install(db);

        Map<String, String> names = loadStudentNames(db);

        String where = (subjectId == null || subjectId.trim().isEmpty())
                ? null : "subject_id=?";
        String[] args = (subjectId == null || subjectId.trim().isEmpty())
                ? null : new String[]{subjectId};

        try (Cursor c = db.query("local_anomaly_logs",
                new String[]{"subject_id", "student_id", "event_type", "detail", "occurred_at"},
                where, args, null, null, "occurred_at DESC", "200")) {
            while (c.moveToNext()) {
                String sub = c.getString(0);
                String sid = c.getString(1);
                String type = c.getString(2);
                String detail = c.getString(3);
                long at = c.getLong(4);
                String name = resolveName(names, sid);
                all.add(new Entry(sub, sid, name, type, detail, at));
                if (TYPE_LIVENESS_FAIL.equals(type) || TYPE_SPOOF_DETECTED.equals(type)) {
                    liveness++;
                } else if (TYPE_SPOT_CHECK_MISSING.equals(type)) {
                    spotMissing++;
                }
                countStudent(repeats, sid);
            }
        }

        String spotWhere = (subjectId == null || subjectId.trim().isEmpty())
                ? "result=?" : "subject_id=? AND result=?";
        String[] spotArgs = (subjectId == null || subjectId.trim().isEmpty())
                ? new String[]{SpotCheckStore.MISSING}
                : new String[]{subjectId, SpotCheckStore.MISSING};
        try (Cursor c = db.query("local_spot_checks",
                new String[]{"subject_id", "student_id", "day", "checked_at"},
                spotWhere, spotArgs, null, null, "checked_at DESC", "200")) {
            while (c.moveToNext()) {
                String sub = c.getString(0);
                String sid = c.getString(1);
                String day = c.getString(2);
                long at = c.getLong(3);
                String name = resolveName(names, sid);
                all.add(new Entry(sub, sid, name, TYPE_SPOT_CHECK_MISSING,
                        "Không có mặt khi kiểm tra đột xuất (ca " + day + ")", at));
                spotMissing++;
                countStudent(repeats, sid);
            }
        }

        Collections.sort(all, (a, b) -> Long.compare(b.occurredAt, a.occurredAt));
        return new Summary(all, liveness, spotMissing, repeats);
    }

    static String labelForType(String type) {
        if (TYPE_SPOOF_DETECTED.equals(type)) return "Nghi giả mạo (Anti-Spoof)";
        if (TYPE_LIVENESS_FAIL.equals(type)) return "Trượt Liveness / Flash";
        if (TYPE_FACE_MISMATCH.equals(type)) return "Khuôn mặt không khớp";
        if (TYPE_SPOT_CHECK_MISSING.equals(type)) return "Vắng khi kiểm tra đột xuất";
        return "Bất thường khác";
    }

    private static Map<String, String> loadStudentNames(SQLiteDatabase db) {
        Map<String, String> map = new HashMap<>();
        try (Cursor c = db.rawQuery("SELECT student_id, full_name FROM students", null)) {
            while (c.moveToNext()) {
                map.put(c.getString(0), c.getString(1));
            }
        } catch (RuntimeException ignored) { }
        return map;
    }

    private static String resolveName(Map<String, String> names, String sid) {
        if (sid == null || sid.isEmpty()) return "Không xác định";
        String n = names.get(sid);
        return (n != null && !n.trim().isEmpty()) ? n : sid;
    }

    private static void countStudent(Map<String, Integer> map, String sid) {
        if (sid == null || sid.trim().isEmpty()) return;
        Integer cur = map.get(sid);
        map.put(sid, cur == null ? 1 : cur + 1);
    }
}
