package com.iritech.irissample;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Live home counts. Semester rosters and attendance alerts have a separate scope. */
final class CurrentClasses {
    private static final java.util.regex.Pattern SCAN_TIME =
            java.util.regex.Pattern.compile("(?:[01][0-9]|2[0-3]):[0-5][0-9](?::[0-5][0-9])?");

    final Set<String> ids = new HashSet<>();
    final Set<String> students = new HashSet<>();

    static CurrentClasses load(DatabaseHelper helper, long now) {
        CurrentClasses result = new CurrentClasses();
        String email = AccessPolicy.email();
        if (email == null) return result;
        String role = helper.getAdminRole(email);
        boolean global = "SUPER_ADMIN".equals(role);
        if (!global && !"ADMIN".equals(role)) return result;
        String teacher = global ? null : helper.getAdminIdByEmail(email);
        if (!global && teacher == null) return result;
        SQLiteDatabase db = helper.getReadableDatabase();
        List<SmartSchedulePlanner.Course> courses = new ArrayList<>();
        try (Cursor c = db.rawQuery("SELECT subject_id,subject_name,time_slot,semester_start_date,semester_end_date "
                + "FROM subjects WHERE TRIM(COALESCE(semester_start_date,''))<>'' "
                + "AND TRIM(COALESCE(semester_end_date,''))<>''" + (global ? "" : " AND instructor_id=?"),
                global ? null : new String[]{teacher})) {
            while (c.moveToNext()) courses.add(new SmartSchedulePlanner.Course(
                    c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4)));
        }
        SimpleDateFormat date = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        SimpleDateFormat clock = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);
        date.setTimeZone(SmartSchedulePlanner.ZONE);
        clock.setTimeZone(SmartSchedulePlanner.ZONE);
        String time = clock.format(new Date(now));
        for (SmartSchedulePlanner.Occurrence occurrence : SmartSchedulePlanner.upcoming(courses, now, 1)) {
            if (!occurrence.ongoing(now)) continue;
            String id = occurrence.course.id;
            String day = date.format(new Date(occurrence.start));
            ShiftClock shifts = new ShiftClock(db, id);
            String slot = shifts.slot(day, time);
            if (AttendanceAdjustments.ignoredDays(db, id).contains(slot)) continue;
            result.ids.add(id);
            String first = shifts.rank(day, clock.format(new Date(occurrence.start)));
            String last = shifts.rank(day, time);
            try (Cursor c = db.rawQuery("SELECT h.student_id,h.checkin_time FROM checkin_history h "
                    + "JOIN enrollments e ON e.subject_id=h.subject_id AND e.student_id=h.student_id "
                    + "JOIN students s ON s.student_id=h.student_id "
                    + "LEFT JOIN local_join_dates j ON j.subject_id=h.subject_id AND j.student_id=h.student_id "
                    + "WHERE h.subject_id=? AND e.enrollment_status='Enrolled' AND s.deleted_at IS NULL "
                    + "AND (j.day IS NULL OR j.day<=?) AND " + DatabaseHelper.sqlDateKey("h.checkin_date") + "=?",
                    new String[]{id, day, day})) {
                while (c.moveToNext()) {
                    String stamp = c.getString(1);
                    if (stamp == null || !SCAN_TIME.matcher(stamp).matches()) continue;
                    if (stamp.length() == 5) stamp += ":00";
                    String rank = shifts.rank(day, stamp);
                    if (rank.compareTo(first) >= 0 && rank.compareTo(last) <= 0
                            && slot.equals(shifts.slot(day, stamp))) result.students.add(c.getString(0));
                }
            }
        }
        return result;
    }
}
