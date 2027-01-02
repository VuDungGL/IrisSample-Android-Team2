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
    static String checkinUuid(SQLiteDatabase db, String student, String subject, String slot) {
        // Preserve legacy UUIDs for the first class and separate additional shifts.
        String key = "attendance:" + student.length() + ":" + student + subject + ":" + storageDay(slot) + slot.substring(8);
        // Máy chủ không nhận lại mã đã hủy, nên lần điểm danh sau khi hủy trong ngày phải có mã khác.
        try (Cursor cancelled = db.rawQuery("SELECT COUNT(*) FROM local_mutation_events WHERE action='ATTENDANCE_CANCEL' "
                + "AND target_id=? AND subject_id=? AND date(occurred_at/1000,'unixepoch','+7 hours')=?",
                new String[]{student, subject, storageDay(slot)})) {
            if (cancelled.moveToFirst() && cancelled.getInt(0) > 0) key += ":again" + cancelled.getInt(0);
        }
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

    /** Hủy lượt của ca hiện tại. Trả về false nếu sinh viên không còn lượt nào trong ca này. */
    static boolean cancel(Context context, String studentId, String subjectId) {
        if (studentId == null || studentId.trim().isEmpty()
                || subjectId == null || subjectId.trim().isEmpty())
            throw new IllegalArgumentException("Thiếu sinh viên hoặc môn học");
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            DatabaseHelper helper = DatabaseHelper.getInstance(context);
            if (!AccessPolicy.can(helper, AccessPolicy.Action.ATTENDANCE, subjectId)
                    || !AccessPolicy.canEditStudent(helper, subjectId, studentId))
                throw new SecurityException("Không có quyền hủy điểm danh");
            Date now = new Date();
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                String slot = currentSlot(db, subjectId, DatabaseHelper.dateKey(AttendanceDate.formatVietnam(now)), now);
                String day = slot.substring(0, 8);
                ShiftClock shifts = new ShiftClock(db, subjectId);
                java.util.Map<String, String> rows = new java.util.LinkedHashMap<>();
                try (Cursor c = db.rawQuery("SELECT checkin_id,checkin_time,uuid FROM checkin_history WHERE student_id=? AND subject_id=? AND "
                        + DatabaseHelper.sqlDateKey("checkin_date") + "=?", new String[]{studentId, subjectId, day})) {
                    while (c.moveToNext()) if (slot.equals(shifts.slot(day, c.getString(1)))) rows.put(c.getString(0), c.getString(2));
                }
                if (rows.isEmpty()) return false;
                com.google.gson.JsonObject owner = new com.google.gson.JsonObject();
                owner.addProperty("student_id", studentId);
                owner.addProperty("subject_id", subjectId);
                for (java.util.Map.Entry<String, String> row : rows.entrySet()) {
                    if (db.delete("checkin_history", "checkin_id=?", new String[]{row.getKey()}) != 1)
                        throw new IllegalStateException("Không thể hủy lượt điểm danh");
                    // Lượt chưa gửi không còn dữ liệu để gửi; chỉ giữ lệnh xóa, phòng khi máy chủ đã nhận mà máy chưa biết.
                    db.delete("sync_outbox", "table_name='checkin_history' AND uuid=? AND operation<>'DELETE'",
                            new String[]{row.getValue()});
                    // Máy chủ cần biết môn học để xét quyền khi nó chưa từng có lượt này.
                    db.execSQL("UPDATE sync_outbox SET payload=? WHERE table_name='checkin_history' AND uuid=? AND operation='DELETE'",
                            new Object[]{owner.toString(), row.getValue()});
                }
                TransactionalOperationAudit.record(context, db,
                        TransactionalOperationAudit.Action.ATTENDANCE_CANCEL, studentId, subjectId);
                db.setTransactionSuccessful();
                return true;
            } finally { db.endTransaction(); }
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
                    String uuid = checkinUuid(db, studentId, subjectId, slot);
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
