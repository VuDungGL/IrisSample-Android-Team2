package com.iritech.irissample;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;

import com.iritech.irissample.auth.MeResponse;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.data.SQLiteSyncRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LocalToServerMigratorRobolectricTest {

    private Context app;
    private AndroidSyncPrefs prefs;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("attendance_sync_preferences", Context.MODE_PRIVATE).edit().clear().commit();
        AccessPolicy.clearSession(app);
        DatabaseHelper.resetInstance();
        app.deleteDatabase("attendance.db");
        app.deleteDatabase("attendance_server.db");
        app.deleteDatabase("attendance_local.db");
        prefs = new AndroidSyncPrefs(app);
        prefs.setServerMode(false);
        prefs.setServerUrl("https://sync.example.invalid/");
    }

    @After
    public void tearDown() {
        AccessPolicy.clearSession(app);
        DatabaseHelper.resetInstance();
        app.deleteDatabase("attendance.db");
        app.deleteDatabase("attendance_server.db");
        app.deleteDatabase("attendance_local.db");
    }

    @Test
    public void migratesLocalSubjectsStudentsEnrollmentsCheckinsAndEnqueuesOutboxIdempotently() {
        DatabaseHelper local = DatabaseHelper.getInstance(app);
        assertTrue(local.insertSuperAdmin("local@example.test", "test-only-password", "Local Admin",
                "", "", "", null, ""));
        String localAdminId = local.getAdminIdByEmail("local@example.test");
        local.getWritableDatabase().execSQL(
                "INSERT INTO subjects(subject_id,subject_name,created_by,instructor_id,subject_status) "
                        + "VALUES('MH01','Toan Cao Cap',?,?,'ASSIGNED')",
                new Object[]{localAdminId, localAdminId});
        local.getWritableDatabase().execSQL(
                "INSERT INTO students(student_id,full_name,email,phone) VALUES('SV01','Nguyen Van A','a@sv.test','0901234567')");
        local.getWritableDatabase().execSQL(
                "INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES('SV01','MH01','Enrolled')");
        local.getWritableDatabase().execSQL(
                "INSERT INTO checkin_history(student_id,subject_id,checkin_time,checkin_date) VALUES('SV01','MH01','08:05:00','30/12/2026')");
        local.getWritableDatabase().execSQL(
                "INSERT INTO email_recipients(subject_id,email_address,recipient_name) VALUES('MH01','gv@example.test','GV')");

        // Switch to Server Mode (isolates DB to attendance_server.db)
        ServerSettingsActivity.switchMode(app, true);
        assertTrue(prefs.isServerMode());
        assertEquals("attendance.db", AndroidSyncPrefs.localDatabaseName(app));
        assertEquals("attendance_server.db", AndroidSyncPrefs.databaseName(app));

        // Sign in as Server ADMIN
        MeResponse.AdminInfo admin = new MeResponse.AdminInfo();
        admin.adminId = "REMOTE_ADMIN";
        admin.email = "gv@example.test";
        admin.fullName = "Giang Vien";
        admin.role = "ADMIN";
        assertTrue(ServerSessionCoordinator.login(app, admin, "test-only-password",
                "access-token", "refresh-token", () -> true));
        AccessPolicy.signIn(admin.email, admin.role, admin.adminId);

        LocalToServerMigrator.Summary found = LocalToServerMigrator.countLocalRecords(app);
        assertEquals(1, found.subjects);
        assertEquals(1, found.students);
        assertEquals(1, found.enrollments);
        assertEquals(1, found.checkins);
        assertEquals(1, found.recipients);

        LocalToServerMigrator.Summary migrated = LocalToServerMigrator.migrateToServer(app);
        assertEquals(1, migrated.subjects);
        assertEquals(1, migrated.students);
        assertEquals(1, migrated.enrollments);
        assertEquals(1, migrated.checkins);
        assertEquals(1, migrated.recipients);

        // Verify ownership reassigned to logged-in Server ADMIN and outbox queued for all 5 rows
        DatabaseHelper server = DatabaseHelper.getInstance(app);
        try (Cursor c = server.getReadableDatabase().rawQuery(
                "SELECT created_by, instructor_id FROM subjects WHERE subject_id='MH01'", null)) {
            assertTrue(c.moveToFirst());
            assertEquals("REMOTE_ADMIN", c.getString(0));
            assertEquals("REMOTE_ADMIN", c.getString(1));
        }
        SQLiteSyncRepository repo = new SQLiteSyncRepository(app);
        assertEquals(5, repo.getPendingCount());

        // Second migration is idempotent (0 duplicates added)
        LocalToServerMigrator.Summary second = LocalToServerMigrator.migrateToServer(app);
        assertEquals(0, second.total());
        assertEquals(5, repo.getPendingCount());
    }

    @Test
    public void rejectsMigrationWithoutServerAuth() {
        ServerSettingsActivity.switchMode(app, true);
        assertThrows(IllegalStateException.class, () -> LocalToServerMigrator.migrateToServer(app));
    }
}
