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
import java.util.Map;
import java.util.LinkedHashMap;

/** Live home counts. Semester rosters and attendance alerts have a separate scope. */
final class CurrentClasses {
    private static final java.util.regex.Pattern SCAN_TIME =
            java.util.regex.Pattern.compile("(?:[01][0-9]|2[0-3]):[0-5][0-9](?::[0-5][0-9])?");

    final Set<String> ids = new HashSet<>();
    final Set<String> students = new HashSet<>();

    final Map<String, Roster> rosters = new LinkedHashMap<>();

    static final class Roster {
        final String name;
        final String schedule;
        final Map<String,String> names = new LinkedHashMap<>();
        final Map<String,String> scans = new LinkedHashMap<>();
        Roster(String name, String schedule) { this.name = name; this.schedule = schedule; }
    }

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
        for (SmartSchedulePlanner.Occurrence row : SmartSchedulePlanner.upcoming(courses, now, 1)) {
            if (!row.ongoing(now)) continue;
            Roster roster = roster(db, row, now);
            if (roster == null) continue;
            result.ids.add(row.course.id);
            result.rosters.put(row.course.id, roster);
            result.students.addAll(roster.scans.keySet());
        }
        return result;
    }

    /** Shared by the dashboard, its drilldown and the schedule ring. */
    static Roster roster(SQLiteDatabase db, SmartSchedulePlanner.Occurrence occurrence, long now) {
        SimpleDateFormat date = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        SimpleDateFormat clock = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);
        date.setTimeZone(SmartSchedulePlanner.ZONE);
        clock.setTimeZone(SmartSchedulePlanner.ZONE);
        String time = clock.format(new Date(now));
        String id = occurrence.course.id;
        String day = date.format(new Date(occurrence.start));
        ShiftClock shifts = new ShiftClock(db, id);
        String slot = shifts.slot(day, time);
        if (AttendanceAdjustments.ignoredDays(db, id).contains(slot)) return null;
        Roster roster = new Roster(occurrence.course.name, occurrence.course.slot);
        String first = shifts.rank(day, clock.format(new Date(occurrence.start)));
        String last = shifts.rank(day, time);
        try (Cursor c = db.rawQuery("SELECT e.student_id,s.full_name,h.checkin_time FROM enrollments e "
                + "JOIN students s ON s.student_id=e.student_id "
                + "LEFT JOIN local_join_dates j ON j.subject_id=e.subject_id AND j.student_id=e.student_id "
                + "LEFT JOIN checkin_history h ON h.student_id=e.student_id AND h.subject_id=e.subject_id "
                + "AND " + DatabaseHelper.sqlDateKey("h.checkin_date") + "=? "
                + "WHERE e.subject_id=? AND e.enrollment_status='Enrolled' AND s.deleted_at IS NULL "
                + "AND (j.day IS NULL OR j.day<=?) ORDER BY s.full_name,e.student_id,h.checkin_time",
                new String[]{day, id, day})) {
            while (c.moveToNext()) {
                String student = c.getString(0);
                roster.names.put(student, c.getString(1));
                String stamp = c.getString(2);
                if (!occurrence.ongoing(now) || stamp == null || !SCAN_TIME.matcher(stamp).matches()) continue;
                if (stamp.length() == 5) stamp += ":00";
                String rank = shifts.rank(day, stamp);
                if (rank.compareTo(first) >= 0 && rank.compareTo(last) <= 0
                        && slot.equals(shifts.slot(day, stamp)) && !roster.scans.containsKey(student))
                    roster.scans.put(student, stamp);
            }
        }
        return roster;
    }
}
