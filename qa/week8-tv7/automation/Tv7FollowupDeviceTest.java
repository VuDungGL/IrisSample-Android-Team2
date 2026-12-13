package com.iritech.irissample;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.SystemClock;
import android.view.View;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import androidx.core.content.FileProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.hamcrest.Matcher;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.*;

/** Device checks for Week 8 fixtures. The QA package is the only permitted target. */
@RunWith(AndroidJUnit4.class)
public class Tv7FollowupDeviceTest {
    private static final String FIXTURE_PASSWORD = "Tv7-Fixture-Only-92";
    private static final String CSV_HEADER = "student_id,full_name,phone,email\n";
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private Context context;
    private DatabaseHelper helper;
    private AndroidSyncPrefs prefs;
    private String previousEmail;
    private boolean previousServerMode;
    private int previousSuppression;
    private String suffix;
    private String owner;
    private String admin;

    @Before public void createFixtures() {
        context = instrumentation.getTargetContext();
        assertTrue("QA package required", context.getPackageName().endsWith(".qa"));
        suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        owner = "tv7-followup-" + suffix + "@example.invalid";
        admin = "tv7-admin-" + suffix + "@example.invalid";
        previousEmail = AccessPolicy.email();
        prefs = new AndroidSyncPrefs(context);
        previousServerMode = prefs.isServerMode();
        prefs.setServerMode(false);
        helper = DatabaseHelper.getInstance(context);
        SQLiteDatabase db = helper.getWritableDatabase();
        try (Cursor state = db.rawQuery("SELECT is_suppressed FROM sync_state WHERE id=1", null)) {
            assertTrue(state.moveToFirst());
            previousSuppression = state.getInt(0);
        }
        db.execSQL("UPDATE sync_state SET is_suppressed=1 WHERE id=1");
        assertTrue(helper.insertSuperAdmin(owner, FIXTURE_PASSWORD, "Fixture Owner",
                "28/02/2000", "", "Nam", null, ""));
        AccessPolicy.signIn(owner);
    }

    @After public void removeFixtures() {
        if (helper == null) return;
        SQLiteDatabase db = helper.getWritableDatabase();
        try {
            db.delete("students", "student_id IN (?,?,?,?)",
                    new String[]{id("FORM"), id("CSV"), id("INVALID"), id("CANCEL")});
            db.delete("admin", "email IN (?,?)", new String[]{owner, admin});
        } finally {
            db.execSQL("UPDATE sync_state SET is_suppressed=? WHERE id=1", new Object[]{previousSuppression});
            prefs.setServerMode(previousServerMode);
            if (previousEmail == null) AccessPolicy.signOut(); else AccessPolicy.signIn(previousEmail);
        }
    }

    @Test public void studentFormRejectsInvalidEmail() {
        try (ActivityScenario<AddStudentActivity> form = ActivityScenario.launch(intent(AddStudentActivity.class))) {
            form.onActivity(screen -> {
                fillStudent(screen);
                edit(screen, R.id.edtStudentEmail).setText("emailkhonghople");
                screen.findViewById(R.id.btnSaveStudent).performClick();
                assertNotNull(edit(screen, R.id.edtStudentEmail).getError());
            });
        }
        assertFalse(studentExists(id("FORM")));
    }

    @Test public void studentFormAndCsvRejectLettersInPhone() throws Exception {
        try (ActivityScenario<AddStudentActivity> form = ActivityScenario.launch(intent(AddStudentActivity.class))) {
            form.onActivity(screen -> {
                fillStudent(screen);
                edit(screen, R.id.edtStudentPhone).setText("abc123xyz");
                screen.findViewById(R.id.btnSaveStudent).performClick();
                assertNotNull(edit(screen, R.id.edtStudentPhone).getError());
            });
        }
        assertFalse(studentExists(id("FORM")));
        importCsv(CSV_HEADER + id("INVALID") + ",Tên thử,abc123xyz,qa@example.invalid\n", "dòng lỗi: 1");
        assertFalse(studentExists(id("INVALID")));
    }

    @Test public void pickerImportPreservesQuotedCsvFieldAndColumnAlignment() throws Exception {
        importCsv(CSV_HEADER + id("CSV") + ",\"Nguyễn, Văn An\",0912345678,qa@example.invalid\n", "Thêm mới: 1");
        try (Cursor row = student(id("CSV"), "full_name,phone,email")) {
            assertTrue(row.moveToFirst());
            assertEquals("0912345678", row.getString(1));
            assertEquals("qa@example.invalid", row.getString(2));
            assertEquals("Nguyễn, Văn An", row.getString(0));
        }
    }

    @Test public void studentFormPersistsOnlyHashedCheckinPassword() {
        try (ActivityScenario<AddStudentActivity> form = ActivityScenario.launch(intent(AddStudentActivity.class))) {
            form.onActivity(screen -> {
                fillStudent(screen);
                screen.findViewById(R.id.btnSaveStudent).performClick();
            });
            long deadline = SystemClock.elapsedRealtime() + 15000;
            while (!studentExists(id("FORM")) && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(100);
        }
        try (Cursor row = student(id("FORM"), "checkin_password")) {
            assertTrue("Student form should persist", row.moveToFirst());
            String stored = row.getString(0);
            assertTrue("Check-in credential must have the versioned hash format", CheckinCredential.isSyncHash(stored));
            assertTrue("The saved hash must verify the fixture credential", CheckinCredential.verify(FIXTURE_PASSWORD, stored));
        }
    }

    @Test public void adminDetailEmailRemainsReadOnlyInEditMode() {
        try (ActivityScenario<AdminDetailActivity> detail = openAdminDetail()) {
            detail.onActivity(screen -> {
                EditText field = edit(screen, R.id.editTextEmail);
                assertEquals(admin, field.getText().toString());
                assertFalse(field.isEnabled());
                screen.findViewById(R.id.buttonEdit).performClick();
                assertFalse("The recorded MOD02 requirement keeps email read-only in edit mode",
                        field.isEnabled() || field.isFocusable() || field.isClickable());
            });
        }
    }

    @Test public void adminDetailShowsDatePickerAndAppliesNewDate() {
        try (ActivityScenario<AdminDetailActivity> detail = openAdminDetail()) {
            detail.onActivity(screen -> {
                screen.findViewById(R.id.buttonEdit).performClick();
                screen.findViewById(R.id.editTextDob).performClick();
            });
            onView(isAssignableFrom(DatePicker.class)).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(isAssignableFrom(DatePicker.class)).inRoot(isDialog()).perform(new ViewAction() {
                @Override public Matcher<View> getConstraints() { return isAssignableFrom(DatePicker.class); }
                @Override public String getDescription() { return "Select leap-day date"; }
                @Override public void perform(UiController controller, View view) {
                    ((DatePicker) view).updateDate(2000, 1, 29);
                }
            });
            onView(androidx.test.espresso.matcher.ViewMatchers.withId(android.R.id.button1))
                    .inRoot(isDialog()).perform(click());
            detail.onActivity(screen -> assertEquals("29/02/2000", edit(screen, R.id.editTextDob).getText().toString()));
        }
    }

    @Test public void adminStorageRejectsMalformedEmail() {
        String invalid = "invalid" + suffix;
        assertFalse(helper.insertAdmin(invalid, FIXTURE_PASSWORD, "Fixture Admin",
                "28/02/2000", "", "Nam", null, "", ""));
        assertFalse(helper.isEmailExists(invalid));
    }

    @Test public void cancelledBackupPickerKeepsTheQaAccount() throws Exception {
        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(
                documentPicker(),
                new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true);
        try (ActivityScenario<BackupRestoreActivity> backup = ActivityScenario.launch(intent(BackupRestoreActivity.class))) {
            backup.onActivity(screen -> screen.findViewById(R.id.btnRestore).performClick());
            instrumentation.waitForIdleSync();
            assertEquals("Restore must open a document picker", 1, monitor.getHits());
            backup.onActivity(screen -> assertTrue(screen.findViewById(R.id.btnBackup).isEnabled()));
            assertTrue(helper.isEmailExists(owner));
        } finally {
            instrumentation.removeMonitor(monitor);
        }
    }

    @Test public void studentDraftSurvivesRecreation() {
        try (ActivityScenario<AddStudentActivity> form = ActivityScenario.launch(intent(AddStudentActivity.class))) {
            form.onActivity(this::fillStudent);
            form.recreate();
            form.onActivity(screen -> {
                assertEquals(id("FORM"), edit(screen, R.id.edtStudentId).getText().toString());
                assertEquals("Sinh viên QA", edit(screen, R.id.edtStudentName).getText().toString());
                assertNotNull(screen.findViewById(R.id.btnSaveStudent));
            });
        }
        assertFalse("Recreating the form must not save it", studentExists(id("FORM")));
    }

    private void importCsv(String data, String expectedText) throws Exception {
        File directory = new File(context.getCacheDir(), "attendance_reports");
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IllegalStateException("Cannot create CSV fixture directory");
        File csv = File.createTempFile("tv7-followup-", ".csv", directory);
        Instrumentation.ActivityMonitor monitor = null;
        try {
            try (FileOutputStream output = new FileOutputStream(csv)) {
                output.write(data.getBytes(StandardCharsets.UTF_8));
            }
            Intent result = new Intent().setData(FileProvider.getUriForFile(
                    context, context.getPackageName() + ".fileprovider", csv));
            monitor = instrumentation.addMonitor(documentPicker(),
                    new Instrumentation.ActivityResult(Activity.RESULT_OK, result), true);
            try (ActivityScenario<ImportCsvActivity> ignored = ActivityScenario.launch(intent(ImportCsvActivity.class))) {
                onView(withText("Kết quả Import CSV")).inRoot(isDialog()).check(matches(isDisplayed()));
                onView(withText(org.hamcrest.CoreMatchers.containsString(expectedText)))
                        .inRoot(isDialog()).check(matches(isDisplayed()));
                onView(withText("OK")).inRoot(isDialog()).perform(click());
            }
        } finally {
            if (monitor != null) instrumentation.removeMonitor(monitor);
            csv.delete();
        }
    }

    private ActivityScenario<AdminDetailActivity> openAdminDetail() {
        assertTrue(helper.insertAdmin(admin, FIXTURE_PASSWORD, "Fixture Admin",
                "28/02/2000", "", "Nam", null, "", ""));
        return ActivityScenario.launch(intent(AdminDetailActivity.class)
                .putExtra("SUPER_ADMIN_EMAIL", owner).putExtra("TARGET_ADMIN_EMAIL", admin));
    }

    private static IntentFilter documentPicker() throws IntentFilter.MalformedMimeTypeException {
        IntentFilter filter = new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);
        filter.addCategory(Intent.CATEGORY_OPENABLE);
        filter.addDataType("*/*");
        return filter;
    }

    private void fillStudent(Activity screen) {
        edit(screen, R.id.edtStudentId).setText(id("FORM"));
        edit(screen, R.id.edtStudentName).setText("Sinh viên QA");
        edit(screen, R.id.edtCheckinPassword).setText(FIXTURE_PASSWORD);
    }

    private Intent intent(Class<? extends Activity> screen) {
        return new Intent(context, screen).putExtra("USER_EMAIL", owner);
    }

    private static EditText edit(Activity screen, int id) { return screen.findViewById(id); }
    private String id(String variant) { return "TV7F" + suffix + variant; }

    private Cursor student(String id, String columns) {
        return helper.getReadableDatabase().rawQuery(
                "SELECT " + columns + " FROM students WHERE student_id=?", new String[]{id});
    }

    private boolean studentExists(String id) {
        try (Cursor row = student(id, "student_id")) { return row.moveToFirst(); }
    }
}
