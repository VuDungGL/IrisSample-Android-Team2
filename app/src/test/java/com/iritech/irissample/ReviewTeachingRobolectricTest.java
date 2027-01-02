package com.iritech.irissample;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import java.util.Collections;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReviewTeachingRobolectricTest {
    private static final String EMAIL = "review@example.invalid";
    private final Context context = RuntimeEnvironment.getApplication();
    private DatabaseHelper helper;
    private SharedPreferences settings() {
        return context.getSharedPreferences(SmartScheduleReminders.PREFS, Context.MODE_PRIVATE);
    }

    private SQLiteDatabase roster() {
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
        helper = DatabaseHelper.getInstance(context);
        assertTrue(helper.insertSuperAdmin(EMAIL,"test-only-password","QA","","","",null,""));
        AccessPolicy.signIn(EMAIL);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.execSQL("INSERT INTO subjects(subject_id,subject_name) VALUES('QA','QA')");
        db.execSQL("INSERT INTO students(student_id,full_name) VALUES('S1','Example')");
        db.execSQL("INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES('S1','QA','Enrolled')");
        return db;
    }

    @After public void cleanup() {
        AccessPolicy.signOut();
        settings().edit().clear().commit();
        if (helper != null) {
            DatabaseHelper.resetInstance();
            context.deleteDatabase("attendance.db");
            context.deleteDatabase("demo_attendance.db");
        }
    }

    // 06. Theo ActiveCourses.load và students, môn thiếu ngày tách riêng, sinh viên học hai môn chỉ tính một lần.
    @Test public void undatedCourseAndDeduplicatedEnrollment() {
        SQLiteDatabase db = roster();
        ActiveCourses initial = ActiveCourses.load(helper);
        assertEquals("QA", initial.undated.get("QA"));
        assertFalse(initial.ids.contains("QA"));
        db.execSQL("INSERT INTO subjects(subject_id,subject_name) VALUES('QB','QB')");
        db.execSQL("INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES('S1','QB','Enrolled')");
        db.execSQL("UPDATE subjects SET semester_start_date='2000-01-01',semester_end_date='2099-12-31' WHERE subject_id IN ('QA','QB')");
        ActiveCourses active = ActiveCourses.load(helper);
        assertTrue(active.ids.contains("QA"));
        assertTrue(active.ids.contains("QB"));
        assertEquals(Collections.singleton("S1"), active.students(db));
    }

    // 09. lead chỉ dùng các mốc được hỗ trợ và quay về 10 khi cấu hình cũ sai.
    @Test public void reminderLeadChoicesAndFallback() {
        settings().edit().clear().commit();
        assertEquals(10, SmartScheduleReminders.lead(context));
        for (int lead : new int[]{5,10,15,30,60}) {
            settings().edit().putInt(SmartScheduleReminders.LEAD, lead).commit();
            assertEquals(lead, SmartScheduleReminders.lead(context));
        }
        settings().edit().putInt(SmartScheduleReminders.LEAD, 61).commit();
        assertEquals(10, SmartScheduleReminders.lead(context));
    }

    // 09. setLead từ chối mốc lạ trước khi ghi đè lựa chọn trước đó.
    @Test public void rejectedLeadPreservesPreviousChoice() {
        settings().edit().putInt(SmartScheduleReminders.LEAD, 30).commit();
        assertThrows(IllegalArgumentException.class, () -> SmartScheduleReminders.setLead(context, 0));
        assertEquals(30, SmartScheduleReminders.lead(context));
    }

    // 09. enabled kiểm tra cả phạm vi tác vụ và cài đặt để tài khoản khác không nhận nhắc cũ.
    @Test public void staleReminderScopeRejectedEvenWhenBothEnabled() {
        AccessPolicy.signIn(EMAIL);
        SmartScheduleReminders.remember(context,true);
        String previous = SmartScheduleReminders.scope(context);
        assertTrue(SmartScheduleReminders.enabled(context,previous));
        AccessPolicy.signOut();
        AccessPolicy.signIn("other@example.invalid");
        SmartScheduleReminders.remember(context,true);
        assertFalse(SmartScheduleReminders.enabled(context,previous));
        assertFalse(SmartScheduleReminders.enabled(context,null));
        SmartScheduleReminders.remember(context,false);
        assertFalse(SmartScheduleReminders.enabled(context,SmartScheduleReminders.scope(context)));
    }

    // 11. sameIdentity so phiên, nên tải lại bằng thao tác cũ phải bị chặn dù đăng nhập lại cùng email.
    @Test public void enrollmentLoadRejectedAfterRelogin() {
        AccessPolicy.signIn(EMAIL);
        ExistingStudentEnrollmentRepository repo = new ExistingStudentEnrollmentRepository(
                context,"QA",ExistingStudentEnrollmentRepository.identity(context));
        assertTrue(repo.sameIdentity());
        AccessPolicy.signOut();
        AccessPolicy.signIn(EMAIL);
        assertFalse(repo.sameIdentity());
        assertThrows(SecurityException.class,repo::load);
    }

    // 11. Constructor sao chép Bundle, sameIdentity yêu cầu generation để tránh mặc định 0 cho phiên thiếu dữ liệu.
    @Test public void missingGenerationIsNotAValidEnrollmentSession() {
        AccessPolicy.signIn(EMAIL);
        Bundle identity = ExistingStudentEnrollmentRepository.identity(context);
        ExistingStudentEnrollmentRepository original = new ExistingStudentEnrollmentRepository(context,"QA",identity);
        identity.remove("generation");
        assertTrue(original.sameIdentity());
        assertFalse(new ExistingStudentEnrollmentRepository(context,"QA",identity).sameIdentity());
    }

    // 27. DemoAttendanceStore.record dùng khóa theo ngày và CONFLICT_REPLACE để chỉnh giờ mà không ghi trùng.
    @Test public void demoReplacesOnlyMatchingDate() {
        roster();
        try (DemoAttendanceStore demo = new DemoAttendanceStore(context)) {
            assertTrue(demo.record("S1","QA","2026-12-01","00:00"));
            assertTrue(demo.record("S1","QA","2026-12-02","12:00"));
            assertTrue(demo.record("S1","QA","2026-12-01","23:59"));
            assertEquals("23:59",demo.time("S1","QA","2026-12-01"));
            assertEquals(1,demo.clear("QA","2026-12-01"));
            assertNull(demo.time("S1","QA","2026-12-01"));
            assertEquals("12:00",demo.time("S1","QA","2026-12-02"));
        }
    }

    // 27. record kiểm tra giờ HH:mm và ghi danh trước khi ghi để lần nhập sai không tạo dữ liệu demo.
    @Test public void demoRejectsBadTimeOrMissingEnrollment() {
        roster();
        try (DemoAttendanceStore demo = new DemoAttendanceStore(context)) {
            for (String time : new String[]{null,"","24:00","23:60","7:00"})
                assertFalse(demo.record("S1","QA","2026-12-01",time));
            assertFalse(demo.record("S2","QA","2026-12-01","10:00"));
            assertEquals(0,demo.clear("QA","2026-12-01"));
        }
    }
}
