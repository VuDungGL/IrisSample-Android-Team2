package com.iritech.irissample;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReviewCurrentClassesTest {
    private static final String ADMIN = "super.current@example.invalid";
    private static final String TEACHER = "teacher.current@example.invalid";
    private static final long START = Instant.parse("2026-12-07T00:00:00Z").toEpochMilli();
    private static final long END = Instant.parse("2026-12-07T02:00:00Z").toEpochMilli();
    private static final long NOW = Instant.parse("2026-12-07T01:00:00Z").toEpochMilli();
    private final Context context = RuntimeEnvironment.getApplication();
    private DatabaseHelper helper;
    private SQLiteDatabase db;

    @Before public void setUp() {
        AccessPolicy.signOut();
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
        helper = DatabaseHelper.getInstance(context);
        assertTrue(helper.insertSuperAdmin(ADMIN, "test-only-password", "Super", "", "", "", null, ""));
        AccessPolicy.signIn(ADMIN);
        assertTrue(helper.insertAdmin(TEACHER, "test-only-password", "Teacher", "", "", "", null, "", "GV1"));
        db = helper.getWritableDatabase();
        course("A", TEACHER);
    }

    @After public void cleanup() {
        AccessPolicy.signOut();
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
    }

    private void course(String id, String email) {
        db.execSQL("INSERT INTO subjects(subject_id,subject_name,instructor_id,time_slot,"
                        + "semester_start_date,semester_end_date) VALUES(?,?,?,"
                        + "'Thứ 2 - 7:00 đến 9:00','2026-11-01','2026-12-31')",
                new Object[]{id, id, helper.getAdminIdByEmail(email)});
    }

    private void enroll(String student, String subject) {
        db.execSQL("INSERT OR IGNORE INTO students(student_id,full_name) VALUES(?,?)",
                new Object[]{student, student});
        db.execSQL("INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES(?,?,'Enrolled')",
                new Object[]{student, subject});
    }

    private void checkIn(String student, String subject, String day) {
        db.execSQL("INSERT INTO checkin_history(student_id,subject_id,checkin_date,checkin_time)"
                        + " VALUES(?,?,?,'07:15:00')", new Object[]{student, subject, day});
    }

    // 06. Theo giờ Việt Nam, ca thứ Hai bắt đầu đúng 07:00 và kết thúc ngay lúc 09:00.
    @Test public void vietnamClassIncludesStartAndExcludesEnd() {
        assertTrue(CurrentClasses.load(helper, START - 1).ids.isEmpty());
        assertEquals(Collections.singleton("A"), CurrentClasses.load(helper, START).ids);
        assertEquals(Collections.singleton("A"), CurrentClasses.load(helper, END - 1).ids);
        assertTrue(CurrentClasses.load(helper, END).ids.isEmpty());
    }

    // 06. Hai lớp cùng giờ chỉ tính mỗi sinh viên một lần, bỏ người chưa điểm danh, đã nghỉ hoặc bị xóa.
    @Test public void onlyDistinctActiveStudentsCheckedInForThisSessionCount() {
        course("B", TEACHER);
        for (String id : new String[]{"shared", "absent", "dropped", "deleted", "previous"}) {
            enroll(id, "A");
        }
        enroll("shared", "B");
        checkIn("shared", "A", "2026-12-07");
        checkIn("shared", "B", "07/12/2026");
        checkIn("previous", "A", "2026-11-30");
        checkIn("dropped", "A", "2026-12-07");
        checkIn("deleted", "A", "2026-12-07");
        db.execSQL("UPDATE enrollments SET enrollment_status='Not Enrolled' WHERE student_id='dropped'");
        db.execSQL("UPDATE students SET deleted_at=1 WHERE student_id='deleted'");
        CurrentClasses current = CurrentClasses.load(helper, NOW);
        assertEquals(new HashSet<>(Arrays.asList("A", "B")), current.ids);
        assertEquals(Collections.singleton("shared"), current.students);
    }

    // 06. Điểm danh cùng ngày ở lớp khác giờ hoặc đã hết học kỳ không được cộng vào lớp đang học.
    @Test public void unrelatedCheckInsCannotCountForAnActiveEnrollment() {
        course("B", TEACHER);
        course("C", TEACHER);
        db.execSQL("UPDATE subjects SET time_slot='Thứ 2 - 10:00 đến 12:00' WHERE subject_id='B'");
        db.execSQL("UPDATE subjects SET semester_end_date='2026-12-06' WHERE subject_id='C'");
        enroll("shared", "A");
        for (String id : new String[]{"B", "C"}) {
            enroll("shared", id);
            checkIn("shared", id, "2026-12-07");
        }
        CurrentClasses current = CurrentClasses.load(helper, NOW);
        assertEquals(Collections.singleton("A"), current.ids);
        assertTrue(current.students.isEmpty());
    }

    // 06. Quản trị viên xem mọi lớp, giảng viên chỉ xem lớp mình dạy và người điểm danh trong lớp đó.
    @Test public void changingRoleRestrictsBothClassesAndStudents() {
        String other = "other.current@example.invalid";
        assertTrue(helper.insertAdmin(other, "test-only-password", "Other", "", "", "", null, "", "GV2"));
        course("B", other);
        enroll("S1", "A");
        enroll("S2", "B");
        checkIn("S1", "A", "07/12/2026");
        checkIn("S2", "B", "2026-12-07");
        CurrentClasses global = CurrentClasses.load(helper, NOW);
        assertEquals(new HashSet<>(Arrays.asList("A", "B")), global.ids);
        assertEquals(new HashSet<>(Arrays.asList("S1", "S2")), global.students);
        AccessPolicy.signIn(TEACHER);
        CurrentClasses own = CurrentClasses.load(helper, NOW);
        assertEquals(Collections.singleton("A"), own.ids);
        assertEquals(Collections.singleton("S1"), own.students);
    }

    // 06. Theo ShiftClock, sau khi tách ca chỉ lấy lượt của ca mới, bỏ ca bị loại khỏi thống kê.
    @Test public void splitAndIgnoredSessionsUseTheCurrentSlot() {
        enroll("S1", "A");
        checkIn("S1", "A", "2026-12-07");
        db.execSQL("INSERT INTO local_class_sessions VALUES('A','20261207 07:30',1,'test')");
        assertTrue(CurrentClasses.load(helper, NOW).students.isEmpty());
        db.execSQL("UPDATE checkin_history SET checkin_time='07:45:00' WHERE subject_id='A'");
        assertEquals(Collections.singleton("S1"), CurrentClasses.load(helper, NOW).students);
        db.execSQL("INSERT INTO local_attendance_ignored_days VALUES('A','20261207 07:30',1,'test')");
        CurrentClasses ignored = CurrentClasses.load(helper, NOW);
        assertTrue(ignored.ids.isEmpty());
        assertTrue(ignored.students.isEmpty());
    }

    // 06. Theo giới hạn cùng ngày của AttendanceTimeUtils, bỏ lịch qua đêm và lượt quét trong tương lai.
    @Test public void rejectOvernightScheduleAndExcludeFutureScans() {
        db.execSQL("UPDATE subjects SET time_slot='Thứ 2 - 22:00 đến 01:00',semester_end_date='2026-12-07' WHERE subject_id='A'");
        enroll("S1", "A");
        checkIn("S1", "A", "2026-12-07");
        db.execSQL("UPDATE checkin_history SET checkin_time='23:15:00' WHERE subject_id='A'");
        long evening = Instant.parse("2026-12-07T16:00:00Z").toEpochMilli();
        assertTrue(CurrentClasses.load(helper, evening).ids.isEmpty());
        assertTrue(CurrentClasses.load(helper, evening + 75 * 60000L).ids.isEmpty());
        db.execSQL("UPDATE subjects SET time_slot='Thứ 2 - 22:00 đến 23:44' WHERE subject_id='A'");
        assertTrue(CurrentClasses.load(helper, evening).students.isEmpty());
        CurrentClasses current = CurrentClasses.load(helper, evening + 15 * 60000L);
        assertEquals(Collections.singleton("A"), current.ids);
        assertEquals(Collections.singleton("S1"), current.students);
        assertTrue(CurrentClasses.load(helper, evening + 44 * 60000L).ids.isEmpty());
    }

    // 06. Không để thời gian sai phút được tính chỉ vì nằm giữa hai chuỗi giờ hợp lệ.
    @Test public void invalidMinuteDoesNotCountAsAttendance() {
        enroll("S1", "A");
        checkIn("S1", "A", "2026-12-07");
        db.execSQL("UPDATE checkin_history SET checkin_time='07:99' WHERE subject_id='A'");
        assertTrue(CurrentClasses.load(helper, NOW).students.isEmpty());
    }

    @Test public void liveRosterIgnoresOtherShiftsAndFutureScans() {
        db.execSQL("UPDATE subjects SET time_slot='Thứ 2 - 14:00 đến 16:00' WHERE subject_id='A'");
        for (String stamp : new String[]{"07:00:00","14:00:00","14:16:00"}) {
            enroll(stamp, "A");
            db.execSQL("INSERT INTO checkin_history(student_id,subject_id,checkin_date,checkin_time)"
                    + " VALUES(?,'A','2026-12-07',?)", new Object[]{stamp,stamp});
        }
        CurrentClasses live = CurrentClasses.load(helper, Instant.parse("2026-12-07T07:15:00Z").toEpochMilli());
        assertEquals(3, live.rosters.get("A").names.size());
        assertEquals(Collections.singleton("14:00:00"), live.rosters.get("A").scans.keySet());
        assertEquals(live.students, live.rosters.get("A").scans.keySet());
    }

    @Test public void withdrawnLearnerCannotRecordDemo() {
        enroll("S1", "A");
        AccessPolicy.signIn(TEACHER);
        try (DemoAttendanceStore demo = new DemoAttendanceStore(context)) {
            assertTrue(demo.record("S1","A","2026-12-07","07:05"));
            db.execSQL("UPDATE enrollments SET enrollment_status='Dropped' WHERE student_id='S1'");
            org.junit.Assert.assertFalse(demo.record("S1","A","2026-12-07","07:06"));
        }
    }

    @Test public void mailObservationPersistsForOnlyOneViewer() {
        new InvitationHistory(context).mail("S1", InvitationHistory.Mail.FAILED);
        assertEquals(InvitationHistory.Mail.FAILED, new InvitationHistory(context).mail("S1"));
        AccessPolicy.signIn(TEACHER);
        assertEquals(InvitationHistory.Mail.UNKNOWN, new InvitationHistory(context).mail("S1"));
    }
}
