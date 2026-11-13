package com.iritech.irissample;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Looper;
import com.iritech.irissample.database.face.FaceDatabase;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ImportCsvActivityRobolectricTest {
    private static final String SUPER_EMAIL = "csv_super_qa@example.invalid";

    @Before public void setUp() {
        FaceDatabase.closeInstance();
        DatabaseHelper.resetInstance();
        RuntimeEnvironment.getApplication().deleteDatabase("attendance.db");
        assertTrue(DatabaseHelper.getInstance(RuntimeEnvironment.getApplication())
                .insertSuperAdmin(SUPER_EMAIL, "test-only-password", "QA Admin", "", "", "", null, ""));
        AccessPolicy.signIn(SUPER_EMAIL);
    }

    @After public void tearDown() {
        AccessPolicy.signOut();
        FaceDatabase.closeInstance();
        DatabaseHelper.resetInstance();
        RuntimeEnvironment.getApplication().deleteDatabase("attendance.db");
    }

    private void deliverAndWait(ImportCsvActivity activity, Uri uri) throws Exception {
        activity.onActivityResult(1, Activity.RESULT_OK, new Intent().setData(uri));
        Field field = ImportCsvActivity.class.getDeclaredField("worker");
        field.setAccessible(true);
        ((ExecutorService) field.get(activity)).submit(() -> {}).get(10, TimeUnit.SECONDS);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private Uri csv(String contents) throws Exception {
        File file = File.createTempFile("qa_student_", ".csv", RuntimeEnvironment.getApplication().getCacheDir());
        file.deleteOnExit();
        Files.write(file.toPath(), contents.getBytes(StandardCharsets.UTF_8));
        return Uri.fromFile(file);
    }

    private ImportCsvActivity authorizedActivity() {
        return Robolectric.buildActivity(ImportCsvActivity.class,
                new Intent(RuntimeEnvironment.getApplication(), ImportCsvActivity.class)
                        .putExtra("USER_EMAIL", SUPER_EMAIL)).setup().get();
    }

    @Test public void importsQuotedVietnameseNameAndKeepsFirstDuplicate() throws Exception {
        ImportCsvActivity activity = authorizedActivity();
        deliverAndWait(activity, csv("student_id,full_name,phone,email,photo_path\n"
                + "QA_S1,\"Nguyễn, An\",123,a@example.invalid,\n"
                + "QA_S1,Changed,456,b@example.invalid,\n"));
        try (Cursor rows = DatabaseHelper.getInstance(activity).getAllStudents()) {
            assertEquals(1, rows.getCount());
            assertTrue(rows.moveToFirst());
            assertEquals("Nguyễn, An", rows.getString(rows.getColumnIndexOrThrow(DatabaseHelper.COL_FULL_NAME)));
            assertEquals("a@example.invalid", rows.getString(rows.getColumnIndexOrThrow(DatabaseHelper.COL_EMAIL)));
        }
        assertEquals(Activity.RESULT_OK, Shadows.shadowOf(activity).getResultCode());
    }

    @Test public void headerOnlyAndUnreadableFileLeaveImportReady() throws Exception {
        ImportCsvActivity activity = authorizedActivity();
        deliverAndWait(activity, csv("student_id,full_name\n"));
        assertTrue(activity.findViewById(R.id.btnChooseCsv).isEnabled());
        assertFalse(activity.isFinishing());
        deliverAndWait(activity, Uri.fromFile(new File(activity.getCacheDir(), "missing_qa.csv")));
        assertTrue(activity.findViewById(R.id.btnChooseCsv).isEnabled());
        try (Cursor rows = DatabaseHelper.getInstance(activity).getAllStudents()) {
            assertEquals(0, rows.getCount());
        }
    }

    @Test public void mod4PartialImportReportsInvalidContactsAndHashesValidPassword() throws Exception {
        ImportCsvActivity activity = authorizedActivity();
        deliverAndWait(activity, csv("\uFEFFemail,student_id,phone,full_name,checkin_password\r\n"
                + "an@gmail.com,SV300,0912345678,  \"Nguyễn, Văn An\",matkhau123\r\n"
                + "bad@example.com,SV301,abc123xyz,Bad phone,test\r\n"
                + "emailkhonghople,SV302,123,Bad email,test\r\n"));
        try (Cursor rows = DatabaseHelper.getInstance(activity).getAllStudents()) {
            assertEquals(1, rows.getCount());
            assertTrue(rows.moveToFirst());
            assertEquals("Nguyễn, Văn An", rows.getString(rows.getColumnIndexOrThrow(DatabaseHelper.COL_FULL_NAME)));
            assertEquals("0912345678", rows.getString(rows.getColumnIndexOrThrow(DatabaseHelper.COL_PHONE)));
            String stored = rows.getString(rows.getColumnIndexOrThrow(DatabaseHelper.COL_CHECKIN_PASSWORD));
            assertTrue(CheckinPassword.isEncoded(stored));
            assertTrue(CheckinPassword.verify("matkhau123", stored));
        }
        android.app.AlertDialog result = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(result);
        String message = ((android.widget.TextView) result.findViewById(android.R.id.message)).getText().toString();
        assertTrue(message.contains("Dòng 3:"));
        assertTrue(message.contains("Dòng 4:"));
        assertFalse(message.contains("matkhau123"));
        assertFalse(activity.isFinishing());
        result.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(activity.isFinishing());
    }

    @Test public void missingIdentityCannotOpenStudentImport() {
        ImportCsvActivity activity = Robolectric.buildActivity(ImportCsvActivity.class).setup().get();
        assertTrue(activity.isFinishing());
    }
}
