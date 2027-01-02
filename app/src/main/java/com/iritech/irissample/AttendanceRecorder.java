package com.iritech.irissample;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Single transactional writer used after face verification. */
final class AttendanceRecorder {
    static String currentSlot(SQLiteDatabase db, String subject, String day, Date now) {
        SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.ROOT);
        clock.setTimeZone(SmartSchedulePlanner.ZONE);
        return new ShiftClock(db, subject).slot(day, clock.format(now));
    }

    static String displayDay(String slot) {
        return slot.substring(6,8) + "/" + slot.substring(4,6) + "/" + slot.substring(0,4);
    }

    /** Normalize the selected class day. */
    static String storageDay(String slot) {
        String date = AttendanceDate.toIso(displayDay(slot));
        if (date == null) throw new IllegalArgumentException("Ngày điểm danh không hợp lệ");
        return date;
    }

    /** Mã chung của một lượt điểm danh: gửi lên máy chủ trực tiếp hay gửi sau từ máy đều ra cùng một lượt. */
    static String checkinUuid(String student, String subject, String slot) {
        // Preserve legacy UUIDs for the first class and separate additional shifts.
        String key = "attendance:" + student.length() + ":" + student + subject + ":" + storageDay(slot) + slot.substring(8);
        return java.util.UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    static boolean alreadyRecorded(SQLiteDatabase db, String subject, String student, String slot) {
        String day = slot.substring(0, 8);
        ShiftClock shifts = new ShiftClock(db, subject);
        try (Cursor c = db.rawQuery("SELECT checkin_time FROM checkin_history WHERE student_id=? AND subject_id=? AND "
                + DatabaseHelper.sqlDateKey("checkin_date") + "=?", new String[]{student, subject, day})) {
            while (c.moveToNext()) if (slot.equals(shifts.slot(day, c.getString(0)))) return true;
            return false;
        }
    }

    static final class Receipt {
        final String date, time;
        Receipt(String date, String time) { this.date = date; this.time = time; }
    }

    static boolean record(Context context, String studentId, String subjectId) {
        return recordReceipt(context, studentId, subjectId) != null;
    }

    static Receipt recordReceipt(Context context, String studentId, String subjectId) {
        if (studentId == null || studentId.trim().isEmpty()
                || subjectId == null || subjectId.trim().isEmpty())
            throw new IllegalArgumentException("Thiếu sinh viên hoặc môn học");
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            DatabaseHelper helper = DatabaseHelper.getInstance(context);
            if (!AccessPolicy.can(helper, AccessPolicy.Action.ATTENDANCE, subjectId)
                    || !AccessPolicy.canEditStudent(helper, subjectId, studentId))
                throw new SecurityException("Không có quyền điểm danh");
            SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);
            time.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            Date now = new Date();
            String calendarDay = AttendanceDate.formatVietnam(now);
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                try (Cursor enrolled = db.rawQuery("SELECT 1 FROM enrollments e JOIN students s ON s.student_id=e.student_id WHERE s.deleted_at IS NULL AND e.enrollment_status='Enrolled' AND e.student_id=? AND e.subject_id=?",
                        new String[]{studentId, subjectId})) {
                    if (!enrolled.moveToFirst()) throw new IllegalStateException("Sinh viên không thuộc môn học");
                }
                String slot = currentSlot(db, subjectId, DatabaseHelper.dateKey(calendarDay), now);
                if (AttendanceAdjustments.ignoredDays(db, subjectId).contains(slot))
                    throw new IllegalStateException("Ca này đã bị loại khỏi thống kê. Hãy khôi phục trước khi điểm danh.");
                if (alreadyRecorded(db, subjectId, studentId, slot)) return null;
                ContentValues row = new ContentValues();
                row.put("student_id", studentId); row.put("subject_id", subjectId);
                row.put("checkin_date", storageDay(slot)); row.put("checkin_time", time.format(now));
                if (new com.iritech.irissample.sync.data.AndroidSyncPrefs(context).isServerMode()) {
                    String uuid = checkinUuid(studentId, subjectId, slot);
                    // Dòng cũ đã sửa sang ngày khác vẫn giữ mã này; khi đó để cơ sở dữ liệu tự sinh mã mới.
                    try (Cursor used = db.rawQuery("SELECT 1 FROM checkin_history WHERE uuid=?", new String[]{uuid})) {
                        if (!used.moveToFirst()) row.put("uuid", uuid);
                    }
                }
                db.insertOrThrow("checkin_history", null, row);
                TransactionalOperationAudit.record(context, db,
                        TransactionalOperationAudit.Action.LEGACY_ATTENDANCE_RECORD, studentId, subjectId);
                db.setTransactionSuccessful();
                return new Receipt(displayDay(slot), row.getAsString("checkin_time"));
            } finally { db.endTransaction(); }
        }
    }
}
