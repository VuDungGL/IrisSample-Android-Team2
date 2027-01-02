package com.iritech.irissample;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Checks the actual course roster, independent of search, pagination and today's filters. */
public final class AttendanceRoster {
    private AttendanceRoster() {}
    static final String HINT = "Môn chưa có sinh viên. Mở danh sách môn học để thêm hoặc nhập sinh viên.";

    public static boolean hasStudents(Context context, String subjectId) {
        if (subjectId == null || subjectId.trim().isEmpty()) return false;
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        if (!AccessPolicy.can(helper, AccessPolicy.Action.ATTENDANCE, subjectId)) return false;
        try (Cursor rows = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM enrollments e JOIN students s ON s.student_id=e.student_id "
                        + "WHERE e.subject_id=? AND e.enrollment_status='Enrolled' AND s.deleted_at IS NULL LIMIT 1",
                new String[]{subjectId})) {
            return rows.moveToFirst();
        }
    }

    public static boolean requireStudents(Context context, String subjectId) {
        if (hasStudents(context, subjectId)) return true;
        AppNotice.makeText(context, HINT, Toast.LENGTH_LONG).show();
        return false;
    }

    static final class Student {
        final String id, name;
        Student(String id, String name) { this.id = id; this.name = name; }
    }

    /** Mã sinh viên -> giờ điểm danh đầu tiên của ca đang học, theo dữ liệu đã có trên máy. */
    static Map<String, String> currentCheckins(SQLiteDatabase db, String subjectId) {
        SimpleDateFormat day = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        day.setTimeZone(SmartSchedulePlanner.ZONE);
        Date now = new Date();
        String slot = AttendanceRecorder.currentSlot(db, subjectId, day.format(now), now);
        Map<String, String> times = new HashMap<>();
        try (Cursor rows = db.rawQuery("SELECT student_id,MIN(checkin_time) FROM checkin_history "
                + "WHERE subject_id=? AND " + DatabaseHelper.sqlDateKey("checkin_date")
                + "=? AND COALESCE(checkin_time,'')>=? GROUP BY student_id",
                new String[]{subjectId, slot.substring(0, 8), slot.length() == 8 ? "" : slot.substring(9)})) {
            while (rows.moveToNext()) times.put(rows.getString(0), rows.getString(1));
        }
        return times;
    }

    /** Sinh viên trong lớp chưa điểm danh ca đang học, theo thứ tự họ tên. */
    static List<Student> missing(Context context, String subjectId) {
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        if (!AccessPolicy.can(helper, AccessPolicy.Action.ATTENDANCE, subjectId)) throw new SecurityException();
        SQLiteDatabase db = helper.getReadableDatabase();
        Map<String, String> present = currentCheckins(db, subjectId);
        List<String> ids = new ArrayList<>(), names = new ArrayList<>();
        try (Cursor rows = db.rawQuery(
                "SELECT DISTINCT s.student_id,s.full_name FROM enrollments e JOIN students s ON s.student_id=e.student_id "
                        + "WHERE e.subject_id=? AND e.enrollment_status='Enrolled' AND s.deleted_at IS NULL",
                new String[]{subjectId})) {
            while (rows.moveToNext()) {
                if (present.containsKey(rows.getString(0))) continue;
                ids.add(rows.getString(0));
                names.add(rows.getString(1));
            }
        }
        List<Student> result = new ArrayList<>();
        for (int index : StudentListOrder.indices(names, ids, 0))
            result.add(new Student(ids.get(index), names.get(index)));
        return result;
    }
}
