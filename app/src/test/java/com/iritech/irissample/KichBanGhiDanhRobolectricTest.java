package com.iritech.irissample;

import android.content.Context;
import com.iritech.irissample.database.face.FaceDatabase;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import java.io.BufferedReader;
import java.io.StringReader;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class KichBanGhiDanhRobolectricTest {
    private static final String SUPER = "cases-super@example.invalid";
    private static final String TEACHER = "cases-teacher@example.invalid";
    private Context context;
    private DatabaseHelper db;

    @Before public void setUp() {
        context = RuntimeEnvironment.getApplication();
        AccessPolicy.signOut();
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
        prefs.setServerMode(false); prefs.setScopeInvalid(false); prefs.setAccountTransitionPending(false);
        FaceDatabase.closeInstance(); DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
        db = DatabaseHelper.getInstance(context);
        assertTrue(db.insertSuperAdmin(SUPER, "test-only-password", "Super", "", "", "", null, ""));
        AccessPolicy.signIn(SUPER);
        assertTrue(db.insertAdmin(TEACHER, "test-only-password", "Teacher", null, null, null, null, null, "GV-CASE"));
        String teacher = db.getAdminIdByEmail(TEACHER);
        assertTrue(db.createSubject("OWN", "Owned", null, teacher, teacher) != -1);
        assertTrue(db.createSubject("OTHER", "Other", null, db.getAdminIdByEmail(SUPER), null) != -1);
        db.getWritableDatabase().execSQL("INSERT INTO students(student_id,full_name) VALUES('S1','Student')");
    }

    @After public void tearDown() {
        AccessPolicy.signOut(); FaceDatabase.closeInstance(); DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
    }

    private void enroll(String subject, String status) {
        db.getWritableDatabase().execSQL("INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES('S1',?,?)", new Object[]{subject, status});
    }
    private BufferedReader reader(String csv) { return new BufferedReader(new StringReader(csv)); }

    @Test public void droppedEnrollmentDoesNotAuthorizeProfileEditing() {
        enroll("OWN", "Dropped"); AccessPolicy.signIn(TEACHER);
        assertFalse(AccessPolicy.canEditStudent(db, "OWN", "S1"));
    }
    @Test public void activeMembershipInAnotherSubjectDoesNotAuthorizeDroppedSubject() {
        enroll("OWN", "Dropped"); enroll("OTHER", "Enrolled"); AccessPolicy.signIn(TEACHER);
        assertFalse(AccessPolicy.canEditStudent(db, "OWN", "S1"));
    }
    @Test public void inactiveStudentCannotBeEditedEvenBySuperAdmin() {
        enroll("OWN", "Enrolled");
        db.getWritableDatabase().execSQL("UPDATE students SET deleted_at='2024-01-01' WHERE student_id='S1'");
        assertFalse(AccessPolicy.canEditStudent(db, "OWN", "S1"));
    }
    @Test public void removingAssignmentImmediatelyRevokesStudentEdit() {
        enroll("OWN", "Enrolled"); AccessPolicy.signIn(TEACHER);
        assertTrue(AccessPolicy.canEditStudent(db, "OWN", "S1"));
        db.getWritableDatabase().execSQL("UPDATE subjects SET instructor_id=NULL WHERE subject_id='OWN'");
        assertFalse(AccessPolicy.canEditStudent(db, "OWN", "S1"));
    }
    @Test public void invalidStudentRowDoesNotReserveItsId() throws Exception {
        StudentCsvParser.Result result = StudentCsvParser.parse(reader("student_id,full_name,email\nS1,First,invalid\nS1,Second,valid@example.com\n"));
        assertEquals(1, result.skipped); assertEquals(1, result.students.size());
        assertEquals("Second", result.students.get(0).fullName);
        assertEquals(Integer.valueOf(3), result.lineNumbers.get(0));
    }
    @Test public void studentDuplicateIdAfterWhitespaceKeepsFirstRecord() throws Exception {
        StudentCsvParser.Result result = StudentCsvParser.parse(reader("student_id,full_name\n S1 ,First\nS1,Second\n"));
        assertEquals(1, result.skipped); assertEquals(1, result.students.size());
        assertEquals("First", result.students.get(0).fullName);
    }
    @Test public void invalidTeacherRowDoesNotReserveItsEmail() throws Exception {
        TeacherCsvParser.Result result = TeacherCsvParser.parse(reader("email,full_name,password,phone,admin_code\na@example.com,First,password,bad,GV123456789\na@example.com,Second,password,,GV987654321\n"));
        assertEquals(1, result.invalid); assertEquals(1, result.rows.size());
        assertEquals("Second", result.rows.get(0).name); assertEquals(3, result.rows.get(0).line);
    }
    @Test public void invalidTeacherRowDoesNotReserveItsCode() throws Exception {
        TeacherCsvParser.Result result = TeacherCsvParser.parse(reader("email,full_name,password,phone,admin_code\na@example.com,First,password,bad,GV123456789\nb@example.com,Second,password,,GV123456789\n"));
        assertEquals(1, result.invalid); assertEquals(1, result.rows.size());
        assertEquals("b@example.com", result.rows.get(0).email); assertEquals(3, result.rows.get(0).line);
    }
    @Test public void corruptTeacherNameRejectsWholeFile() {
        assertThrows(StudentCsvReader.EncodingException.class, () -> TeacherCsvParser.parse(reader(
                "email,full_name,password\na@example.com,Valid,password\nb@example.com,Bad\uFFFDName,password\n")));
    }
    @Test public void corruptSubjectNameRejectsWholeFile() {
        assertThrows(StudentCsvReader.EncodingException.class, () -> SubjectCsvParser.parse(reader(
                "subject_id,subject_name\nS1,Valid\nS2,Bad\uFFFDName\n")));
    }
    @Test public void bytesThatAreNotUtf8AreReportedAsAnEncodingProblem() {
        byte[] latin1 = "email,full_name,password\na@example.com,H\u00e0,password\n".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        java.io.IOException error = assertThrows(java.nio.charset.CharacterCodingException.class, () ->
                TeacherCsvParser.parse(StudentCsvReader.open(new java.io.ByteArrayInputStream(latin1))));
        assertEquals("Lỗi nhập CSV: " + StudentCsvReader.ENCODING_ERROR, UserErrorMessages.from(error, "fallback"));
    }
}
