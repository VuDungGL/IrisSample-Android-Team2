package com.iritech.irissample;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Explicitly imports data created in Standalone/Local Mode into the authenticated
 * Server Mode database so SQLite outbox triggers queue it for upload to the server.
 */
final class LocalToServerMigrator {

    static final class Summary {
        final int subjects;
        final int students;
        final int enrollments;
        final int checkins;
        final int recipients;

        Summary(int subjects, int students, int enrollments, int checkins, int recipients) {
            this.subjects = subjects;
            this.students = students;
            this.enrollments = enrollments;
            this.checkins = checkins;
            this.recipients = recipients;
        }

        static Summary empty() {
            return new Summary(0, 0, 0, 0, 0);
        }

        int total() {
            return subjects + students + enrollments + checkins + recipients;
        }

        String describe() {
            List<String> parts = new ArrayList<>();
            if (subjects > 0) parts.add(subjects + " môn học");
            if (students > 0) parts.add(students + " sinh viên");
            if (enrollments > 0) parts.add(enrollments + " ghi danh");
            if (checkins > 0) parts.add(checkins + " lượt điểm danh");
            if (recipients > 0) parts.add(recipients + " email nhận báo cáo");
            return android.text.TextUtils.join(", ", parts);
        }
    }

    private LocalToServerMigrator() {}

    static Summary countLocalRecords(Context context) {
        return countUnmigratedLocalRecords(context);
    }

    static Summary countUnmigratedLocalRecords(Context context) {
        Context app = context.getApplicationContext();
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(app);
        if (!prefs.isServerMode()) return Summary.empty();
        String localName = AndroidSyncPrefs.localDatabaseName(app);
        String activeName = AndroidSyncPrefs.databaseName(app);
        if (localName.equals(activeName)) return Summary.empty();
        File localFile = app.getDatabasePath(localName);
        if (localFile == null || !localFile.isFile()) return Summary.empty();
        try (SQLiteDatabase src = SQLiteDatabase.openDatabase(
                localFile.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
            SQLiteDatabase dst = DatabaseHelper.getInstance(app).getReadableDatabase();
            int subjects = countMissingSubjects(src, dst);
            int students = countMissingStudents(src, dst);
            int enrollments = countMissingEnrollments(src, dst);
            int checkins = countMissingCheckins(src, dst);
            int recipients = countMissingRecipients(src, dst);
            return new Summary(subjects, students, enrollments, checkins, recipients);
        } catch (RuntimeException ignored) {
            return Summary.empty();
        }
    }

    private static int countMissingSubjects(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "subjects")) return 0;
        int missing = 0;
        try (Cursor c = src.rawQuery("SELECT subject_id, subject_name FROM subjects", null)) {
            while (c.moveToNext()) {
                String id = c.isNull(0) ? null : c.getString(0);
                String name = c.isNull(1) ? null : c.getString(1);
                if (!blank(id) && !blank(name)
                        && !exists(dst, "SELECT 1 FROM subjects WHERE subject_id=? LIMIT 1", id)) {
                    missing++;
                }
            }
        }
        return missing;
    }

    private static int countMissingStudents(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "students")) return 0;
        String where = hasColumn(src, "students", "deleted_at") ? " WHERE deleted_at IS NULL" : "";
        int missing = 0;
        try (Cursor c = src.rawQuery("SELECT student_id FROM students" + where, null)) {
            while (c.moveToNext()) {
                String id = c.isNull(0) ? null : c.getString(0);
                if (!blank(id) && !exists(dst, "SELECT 1 FROM students WHERE student_id=? LIMIT 1", id)) {
                    missing++;
                }
            }
        }
        return missing;
    }

    private static int countMissingEnrollments(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "enrollments")) return 0;
        int missing = 0;
        try (Cursor c = src.rawQuery("SELECT student_id, subject_id FROM enrollments", null)) {
            while (c.moveToNext()) {
                String sid = c.isNull(0) ? null : c.getString(0);
                String sub = c.isNull(1) ? null : c.getString(1);
                if (!blank(sid) && !blank(sub)
                        && !exists(dst, "SELECT 1 FROM enrollments WHERE student_id=? AND subject_id=? LIMIT 1", sid, sub)) {
                    missing++;
                }
            }
        }
        return missing;
    }

    private static int countMissingCheckins(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "checkin_history")) return 0;
        boolean hasUuid = hasColumn(src, "checkin_history", "uuid");
        String sql = hasUuid
                ? "SELECT student_id, subject_id, checkin_date, checkin_time, uuid FROM checkin_history"
                : "SELECT student_id, subject_id, checkin_date, checkin_time, NULL FROM checkin_history";
        int missing = 0;
        try (Cursor c = src.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String sid = c.isNull(0) ? null : c.getString(0);
                String sub = c.isNull(1) ? null : c.getString(1);
                String date = c.isNull(2) ? "" : c.getString(2);
                String time = c.isNull(3) ? "" : c.getString(3);
                String uuid = c.isNull(4) ? null : c.getString(4);
                if (blank(sid) || blank(sub)) continue;
                if (!blank(uuid) && exists(dst, "SELECT 1 FROM checkin_history WHERE uuid=? LIMIT 1", uuid)) continue;
                if (!exists(dst,
                        "SELECT 1 FROM checkin_history WHERE student_id=? AND subject_id=? AND COALESCE(checkin_date,'')=? AND COALESCE(checkin_time,'')=? LIMIT 1",
                        sid, sub, date, time)) {
                    missing++;
                }
            }
        }
        return missing;
    }

    private static int countMissingRecipients(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "email_recipients")) return 0;
        int missing = 0;
        try (Cursor c = src.rawQuery("SELECT subject_id, email_address FROM email_recipients", null)) {
            while (c.moveToNext()) {
                String sub = c.isNull(0) ? null : c.getString(0);
                String email = c.isNull(1) ? null : c.getString(1);
                if (!blank(sub) && !blank(email)
                        && !exists(dst, "SELECT 1 FROM email_recipients WHERE subject_id=? AND email_address=? LIMIT 1", sub, email)) {
                    missing++;
                }
            }
        }
        return missing;
    }

    static Summary migrateToServer(Context context) {
        Context app = context.getApplicationContext();
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(app);
        if (!prefs.isServerMode()) {
            throw new IllegalStateException("Vui lòng bật chế độ máy chủ trước khi đồng bộ.");
        }
        String token = prefs.getAuthToken();
        String accountId = prefs.getServerAccountId();
        if (token == null || token.trim().isEmpty() || accountId == null || accountId.trim().isEmpty()) {
            throw new IllegalStateException("Cần đăng nhập tài khoản máy chủ trước khi đồng bộ dữ liệu Local.");
        }
        String email = AccessPolicy.email();
        DatabaseHelper destHelper = DatabaseHelper.getInstance(app);
        String role = email == null ? null : destHelper.getAdminRole(email);
        if (!"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role)) {
            throw new IllegalStateException("Chỉ tài khoản quản trị hoặc giảng viên mới được đẩy dữ liệu Local lên máy chủ.");
        }
        boolean isSuperAdmin = "SUPER_ADMIN".equals(role);

        String localName = AndroidSyncPrefs.localDatabaseName(app);
        String activeName = AndroidSyncPrefs.databaseName(app);
        if (localName.equals(activeName)) return Summary.empty();
        File localFile = app.getDatabasePath(localName);
        if (localFile == null || !localFile.isFile()) return Summary.empty();

        synchronized (DatabaseWriteLock.class) {
            try (SQLiteDatabase src = SQLiteDatabase.openDatabase(
                    localFile.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
                SQLiteDatabase dst = destHelper.getWritableDatabase();
                int subjects = 0, students = 0, enrollments = 0, checkins = 0, recipients = 0;
                dst.beginTransaction();
                try {
                    subjects = copySubjects(src, dst, accountId, isSuperAdmin);
                    students = copyStudents(src, dst);
                    enrollments = copyEnrollments(src, dst);
                    checkins = copyCheckins(src, dst);
                    recipients = copyRecipients(src, dst);
                    dst.setTransactionSuccessful();
                } finally {
                    dst.endTransaction();
                }
                return new Summary(subjects, students, enrollments, checkins, recipients);
            }
        }
    }

    private static int copySubjects(SQLiteDatabase src, SQLiteDatabase dst,
                                    String accountId, boolean isSuperAdmin) {
        if (!tableExists(src, "subjects")) return 0;
        boolean hasUuid = hasColumn(src, "subjects", "uuid");
        int inserted = 0;
        try (Cursor c = src.rawQuery("SELECT * FROM subjects", null)) {
            while (c.moveToNext()) {
                String subjectId = str(c, "subject_id");
                String subjectName = str(c, "subject_name");
                if (blank(subjectId) || blank(subjectName)) continue;
                String uuid = hasUuid ? str(c, "uuid") : null;
                if (exists(dst, "SELECT 1 FROM subjects WHERE subject_id=? LIMIT 1", subjectId)) continue;
                if (!blank(uuid) && exists(dst, "SELECT 1 FROM subjects WHERE uuid=? LIMIT 1", uuid)) {
                    uuid = null;
                }

                ContentValues cv = new ContentValues();
                cv.put("subject_id", subjectId);
                cv.put("subject_name", subjectName);
                putIfColumn(c, cv, "time_slot");
                cv.put("created_by", accountId);

                String localInstructor = str(c, "instructor_id");
                if (!isSuperAdmin || blank(localInstructor)
                        || !exists(dst, "SELECT 1 FROM admin WHERE admin_id=? LIMIT 1", localInstructor)) {
                    cv.put("instructor_id", accountId);
                    cv.put("subject_status", DatabaseHelper.STATUS_ASSIGNED);
                } else {
                    cv.put("instructor_id", localInstructor);
                    String status = str(c, "subject_status");
                    cv.put("subject_status", blank(status) ? DatabaseHelper.STATUS_ASSIGNED : status);
                }
                putIfColumn(c, cv, "created_at");
                putIfColumn(c, cv, "semester_start_date");
                putIfColumn(c, cv, "semester_end_date");
                if (!blank(uuid)) cv.put("uuid", uuid);

                dst.insertOrThrow("subjects", null, cv);
                inserted++;
            }
        }
        return inserted;
    }

    private static int copyStudents(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "students")) return 0;
        boolean hasDeleted = hasColumn(src, "students", "deleted_at");
        boolean hasUuid = hasColumn(src, "students", "uuid");
        boolean dstHas512 = hasColumn(dst, "students", "embedding_512");
        boolean dstHas512Sha = hasColumn(dst, "students", "embedding_512_source_sha");
        String sql = "SELECT * FROM students" + (hasDeleted ? " WHERE deleted_at IS NULL" : "");
        int inserted = 0;
        try (Cursor c = src.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String studentId = str(c, "student_id");
                if (blank(studentId)) continue;
                String uuid = hasUuid ? str(c, "uuid") : null;
                if (exists(dst, "SELECT 1 FROM students WHERE student_id=? LIMIT 1", studentId)) continue;
                if (!blank(uuid) && exists(dst, "SELECT 1 FROM students WHERE uuid=? LIMIT 1", uuid)) {
                    uuid = null;
                }

                ContentValues cv = new ContentValues();
                cv.put("student_id", studentId);
                putIfColumn(c, cv, "full_name");
                putIfColumn(c, cv, "email");
                putIfColumn(c, cv, "phone");
                putIfColumn(c, cv, "photo_path");
                putIfColumn(c, cv, "checkin_password");
                putBlobIfColumn(c, cv, "embedding");
                if (dstHas512) putBlobIfColumn(c, cv, "embedding_512");
                if (dstHas512Sha) putIfColumn(c, cv, "embedding_512_source_sha");
                if (!blank(uuid)) cv.put("uuid", uuid);

                dst.insertOrThrow("students", null, cv);
                inserted++;
            }
        }
        return inserted;
    }

    private static int copyEnrollments(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "enrollments")) return 0;
        boolean hasUuid = hasColumn(src, "enrollments", "uuid");
        int inserted = 0;
        try (Cursor c = src.rawQuery("SELECT * FROM enrollments", null)) {
            while (c.moveToNext()) {
                String studentId = str(c, "student_id");
                String subjectId = str(c, "subject_id");
                if (blank(studentId) || blank(subjectId)) continue;
                if (!exists(dst, "SELECT 1 FROM students WHERE student_id=? LIMIT 1", studentId)) continue;
                if (!exists(dst, "SELECT 1 FROM subjects WHERE subject_id=? LIMIT 1", subjectId)) continue;
                if (exists(dst, "SELECT 1 FROM enrollments WHERE student_id=? AND subject_id=? LIMIT 1",
                        studentId, subjectId)) continue;

                String uuid = hasUuid ? str(c, "uuid") : null;
                if (!blank(uuid) && exists(dst, "SELECT 1 FROM enrollments WHERE uuid=? LIMIT 1", uuid)) {
                    uuid = null;
                }

                ContentValues cv = new ContentValues();
                cv.put("student_id", studentId);
                cv.put("subject_id", subjectId);
                String status = str(c, "enrollment_status");
                cv.put("enrollment_status", blank(status) ? "Enrolled" : status);
                if (!blank(uuid)) cv.put("uuid", uuid);

                dst.insertOrThrow("enrollments", null, cv);
                inserted++;
            }
        }
        return inserted;
    }

    private static int copyCheckins(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "checkin_history")) return 0;
        boolean hasUuid = hasColumn(src, "checkin_history", "uuid");
        int inserted = 0;
        try (Cursor c = src.rawQuery("SELECT * FROM checkin_history", null)) {
            while (c.moveToNext()) {
                String studentId = str(c, "student_id");
                String subjectId = str(c, "subject_id");
                String checkinDate = str(c, "checkin_date");
                String checkinTime = str(c, "checkin_time");
                if (blank(studentId) || blank(subjectId)) continue;
                if (!exists(dst, "SELECT 1 FROM students WHERE student_id=? LIMIT 1", studentId)) continue;
                if (!exists(dst, "SELECT 1 FROM subjects WHERE subject_id=? LIMIT 1", subjectId)) continue;

                String uuid = hasUuid ? str(c, "uuid") : null;
                if (!blank(uuid) && exists(dst, "SELECT 1 FROM checkin_history WHERE uuid=? LIMIT 1", uuid)) {
                    continue;
                }
                if (exists(dst,
                        "SELECT 1 FROM checkin_history WHERE student_id=? AND subject_id=? AND COALESCE(checkin_date,'')=? AND COALESCE(checkin_time,'')=? LIMIT 1",
                        studentId, subjectId, checkinDate == null ? "" : checkinDate, checkinTime == null ? "" : checkinTime)) {
                    continue;
                }

                ContentValues cv = new ContentValues();
                cv.put("student_id", studentId);
                cv.put("subject_id", subjectId);
                cv.put("checkin_time", checkinTime);
                cv.put("checkin_date", checkinDate);
                if (!blank(uuid)) cv.put("uuid", uuid);

                dst.insertOrThrow("checkin_history", null, cv);
                inserted++;
            }
        }
        return inserted;
    }

    private static int copyRecipients(SQLiteDatabase src, SQLiteDatabase dst) {
        if (!tableExists(src, "email_recipients")) return 0;
        boolean hasUuid = hasColumn(src, "email_recipients", "uuid");
        int inserted = 0;
        try (Cursor c = src.rawQuery("SELECT * FROM email_recipients", null)) {
            while (c.moveToNext()) {
                String subjectId = str(c, "subject_id");
                String email = str(c, "email_address");
                if (blank(subjectId) || blank(email)) continue;
                if (!exists(dst, "SELECT 1 FROM subjects WHERE subject_id=? LIMIT 1", subjectId)) continue;
                if (exists(dst, "SELECT 1 FROM email_recipients WHERE subject_id=? AND email_address=? LIMIT 1",
                        subjectId, email)) continue;

                String uuid = hasUuid ? str(c, "uuid") : null;
                if (!blank(uuid) && exists(dst, "SELECT 1 FROM email_recipients WHERE uuid=? LIMIT 1", uuid)) {
                    uuid = null;
                }

                ContentValues cv = new ContentValues();
                cv.put("subject_id", subjectId);
                cv.put("email_address", email);
                putIfColumn(c, cv, "recipient_name");
                putIfColumn(c, cv, "added_date");
                if (!blank(uuid)) cv.put("uuid", uuid);

                dst.insertOrThrow("email_recipients", null, cv);
                inserted++;
            }
        }
        return inserted;
    }

    private static boolean tableExists(SQLiteDatabase db, String table) {
        return exists(db, "SELECT 1 FROM sqlite_master WHERE type='table' AND name=? LIMIT 1", table);
    }

    private static boolean hasColumn(SQLiteDatabase db, String table, String column) {
        try (Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null)) {
            int nameIdx = c.getColumnIndex("name");
            while (c.moveToNext()) {
                if (nameIdx >= 0 && column.equalsIgnoreCase(c.getString(nameIdx))) return true;
            }
        } catch (RuntimeException ignored) {}
        return false;
    }

    private static int count(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private static boolean exists(SQLiteDatabase db, String sql, String... args) {
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst();
        }
    }

    private static String str(Cursor c, String col) {
        int idx = c.getColumnIndex(col);
        return idx >= 0 && !c.isNull(idx) ? c.getString(idx) : null;
    }

    private static void putIfColumn(Cursor c, ContentValues cv, String col) {
        int idx = c.getColumnIndex(col);
        if (idx >= 0 && !c.isNull(idx)) cv.put(col, c.getString(idx));
    }

    private static void putBlobIfColumn(Cursor c, ContentValues cv, String col) {
        int idx = c.getColumnIndex(col);
        if (idx >= 0 && !c.isNull(idx)) cv.put(col, c.getBlob(idx));
    }

    private static boolean blank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
