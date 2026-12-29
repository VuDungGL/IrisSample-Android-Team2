package com.iritech.irissample;

import static org.junit.Assert.assertEquals;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ServerSettingsRobolectricTest {
    private AndroidSyncPrefs prefs;

    @Before public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        try {
            androidx.work.WorkManager.initialize(context, new androidx.work.Configuration.Builder().build());
        } catch (IllegalStateException alreadyInitialized) { /* dùng chung giữa các test */ }
        context.getSharedPreferences("attendance_sync_preferences", Context.MODE_PRIVATE).edit().clear().commit();
        AccessPolicy.clearSession(context);
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance_server.db");
        context.deleteDatabase("attendance_local.db");
        context.deleteDatabase("attendance.db");
        DatabaseHelper.getInstance(context)
                .insertSuperAdmin("s@example.test", "test-only-password", "Quản trị", "", "", "", null, "");
        prefs = new AndroidSyncPrefs(context);
        prefs.setServerMode(false);
        prefs.setServerUrl("");
        prefs.clearAuthSession();
    }

    @Test public void defaultServerIsSuggestedWithoutChangingModeOrReplacingManualChoice() {
        Context context = RuntimeEnvironment.getApplication();
        context.getSharedPreferences("attendance_sync_preferences", Context.MODE_PRIVATE).edit().clear().commit();
        String origin = "https://hkdn-team.thuyytien4325.workers.dev/";
        org.junit.Assert.assertFalse(prefs.isServerMode());
        org.junit.Assert.assertFalse(prefs.hasConfiguredServer());
        assertEquals(origin, prefs.getServerUrl());
        prefs.setServerMode(true);
        assertEquals(origin, ((TextView) settings().findViewById(R.id.editServerUrl)).getText().toString());
        assertEquals("Đang dùng máy chủ hkdn-team.thuyytien4325.workers.dev", source());
        prefs.setServerUrl("https://custom.example.invalid/");
        org.junit.Assert.assertTrue(prefs.hasConfiguredServer());
        assertEquals("https://custom.example.invalid/", new AndroidSyncPrefs(context).getServerUrl());
    }

    @Test public void showsOnlyWhatTheChosenModeCanUse() {
        Activity local = settings();
        assertEquals(View.GONE, visibility(local, R.id.sectionServer));
        assertEquals(View.GONE, visibility(local, R.id.sectionSync));

        prefs.setServerMode(true);
        Activity server = settings();
        assertEquals(View.VISIBLE, visibility(server, R.id.sectionServer));
        assertEquals(View.GONE, visibility(server, R.id.sectionSync));

        prefs.setAuthToken("test-only");
        assertEquals(View.VISIBLE, visibility(settings(), R.id.sectionSync));
    }

    @Test public void choosingLocalHidesServerParts() {
        prefs.setServerMode(true);
        prefs.setAuthToken("test-only");
        Activity screen = settings();
        switchAndCheck(screen, R.id.radioStandalone);
        assertEquals(View.GONE, visibility(screen, R.id.sectionServer));
        assertEquals(View.GONE, visibility(screen, R.id.sectionSync));
    }

    @Test public void loginSaysWhereItSignsIn() {
        assertEquals("Đang dùng: dữ liệu trên máy này", source());
        prefs.setServerMode(true);
        assertEquals("Chưa nhập địa chỉ máy chủ", source());
        prefs.setServerUrl("http://192.0.2.10:5000/");
        assertEquals("Đang dùng máy chủ 192.0.2.10:5000", source());
    }

    private void switchAndCheck(Activity screen, int option) {
        screen.findViewById(option).performClick();
        for (int i = 0; i < 500 && !screen.isFinishing(); i++) {
            try { Thread.sleep(10); }
            catch (InterruptedException e) { throw new AssertionError(e); }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        org.junit.Assert.assertTrue(screen.isFinishing());
        android.content.Intent login = org.robolectric.Shadows.shadowOf(screen).getNextStartedActivity();
        assertEquals(LoginActivity.class.getName(), login.getComponent().getClassName());
        assertEquals(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK,
                login.getFlags() & android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    @Test public void switchingKeepsLocalDataAndOutboxSeparate() {
        Context app = RuntimeEnvironment.getApplication();
        prefs.setServerUrl("https://sync.example.invalid/");
        AccessPolicy.signIn("s@example.test");
        AccessPolicy.saveSession(app);
        DatabaseHelper local = DatabaseHelper.getInstance(app);
        int count = new com.iritech.irissample.sync.data.SQLiteSyncRepository(app).getPendingCount();
        switchAndCheck(settings(), R.id.radioServer);
        org.junit.Assert.assertTrue(prefs.isServerMode());
        org.junit.Assert.assertNull(AccessPolicy.email());
        assertEquals("", prefs.getAuthToken());
        DatabaseHelper server = DatabaseHelper.getInstance(app);
        org.junit.Assert.assertNotSame(local, server);
        org.junit.Assert.assertNull(server.getAdminIdByEmail("s@example.test"));
        com.iritech.irissample.auth.MeResponse.AdminInfo admin = new com.iritech.irissample.auth.MeResponse.AdminInfo();
        admin.adminId = "REMOTE";
        admin.email = "s@example.test";
        admin.fullName = "Test";
        admin.role = "ADMIN";
        org.junit.Assert.assertTrue(ServerSessionCoordinator.login(app, admin, "test-only-password",
                "test-access", "test-refresh", () -> true));
        assertEquals("REMOTE", server.getAdminIdByEmail(admin.email));
        assertEquals(0, new com.iritech.irissample.sync.data.SQLiteSyncRepository(app).getPendingCount());
        server.applyRemote(() -> server.getWritableDatabase().execSQL(
                "INSERT INTO subjects(subject_id,subject_name,uuid) VALUES('A','Course','original')"));
        ServerSettingsActivity.switchMode(app, false);
        org.junit.Assert.assertFalse(prefs.isServerMode());
        org.junit.Assert.assertTrue(prefs.isOfflineServer());
        org.junit.Assert.assertTrue(prefs.permitsOfflineAccount("REMOTE"));
        org.junit.Assert.assertFalse(prefs.permitsOfflineAccount("OTHER"));
        assertEquals("", prefs.getAuthToken());
        DatabaseHelper offline = DatabaseHelper.getInstance(app);
        org.junit.Assert.assertSame(server, offline);
        org.junit.Assert.assertTrue(offline.verifyAdminPassword(admin.email, "test-only-password"));
        assertEquals(1, offline.getWritableDatabase().compileStatement(
                "UPDATE subjects SET subject_name='Offline' WHERE subject_id='A'").executeUpdateDelete());
        int queued = new com.iritech.irissample.sync.data.SQLiteSyncRepository(app).getPendingCount();
        org.junit.Assert.assertTrue(queued > 0);
        ServerSettingsActivity.switchMode(app, true);
        org.junit.Assert.assertFalse(prefs.isOfflineServer());
        assertEquals("", prefs.getAuthToken());
        com.iritech.irissample.auth.MeResponse.AdminInfo other = new com.iritech.irissample.auth.MeResponse.AdminInfo();
        other.adminId = "OTHER";
        other.email = "other@example.test";
        other.role = "ADMIN";
        try {
            ServerSessionCoordinator.login(app, other, "test-only-password", "new-access", "new-refresh", () -> true);
            org.junit.Assert.fail("Pending edits must stay with their owner");
        } catch (ServerSessionCoordinator.SwitchBlocked expected) { }
        assertEquals("REMOTE", prefs.getServerAccountId());
        org.junit.Assert.assertTrue(ServerSessionCoordinator.login(app, admin, "test-only-password",
                "test-access", "test-refresh", () -> true));
        try (android.database.Cursor cursor = DatabaseHelper.getInstance(app).getSubjectById("A")) {
            org.junit.Assert.assertTrue(cursor.moveToFirst());
            assertEquals("Offline", cursor.getString(cursor.getColumnIndexOrThrow("subject_name")));
        }
        assertEquals(queued, new com.iritech.irissample.sync.data.SQLiteSyncRepository(app).getPendingCount());
        ServerSettingsActivity.switchMode(app, false);
        ServerSettingsActivity.switchMode(app, false);
        org.junit.Assert.assertFalse(prefs.isOfflineServer());
        org.junit.Assert.assertSame(local, DatabaseHelper.getInstance(app));
        org.junit.Assert.assertNotNull(local.getAdminIdByEmail(admin.email));
        org.junit.Assert.assertNotEquals("REMOTE", local.getAdminIdByEmail(admin.email));
        assertEquals("", prefs.getAuthToken());
        assertEquals(count, new com.iritech.irissample.sync.data.SQLiteSyncRepository(app).getPendingCount());
    }

    @Test public void existingServerStoreRemainsBoundAfterRoundTrip() {
        Context app = RuntimeEnvironment.getApplication();
        prefs.setServerMode(true);
        prefs.setServerAccountId("owner");
        prefs.setAuthToken("test-only");
        DatabaseHelper original = DatabaseHelper.getInstance(app);
        ServerSettingsActivity.switchMode(app, false);
        org.junit.Assert.assertNotSame(original, DatabaseHelper.getInstance(app));
        assertEquals("", prefs.getAuthToken());
        ServerSettingsActivity.switchMode(app, true);
        org.junit.Assert.assertSame(original, DatabaseHelper.getInstance(app));
        assertEquals("owner", prefs.getServerAccountId());
        assertEquals("", prefs.getAuthToken());
    }

    @Test public void recoverOldSwitchOnlyWhenNoServerOwnsTheOriginalStore() {
        Context app = RuntimeEnvironment.getApplication();
        DatabaseHelper local = DatabaseHelper.getInstance(app);
        prefs.setInitialImportDone(true);
        prefs.setServerMode(true);
        prefs.setServerAccountId("owner");
        org.junit.Assert.assertFalse(prefs.recoverUnboundSwitch());
        prefs.setServerAccountId(null);
        org.junit.Assert.assertTrue(prefs.recoverUnboundSwitch());
        org.junit.Assert.assertFalse(prefs.recoverUnboundSwitch());
        org.junit.Assert.assertNotSame(local, DatabaseHelper.getInstance(app));
        ServerSettingsActivity.switchMode(app, false);
        org.junit.Assert.assertSame(local, DatabaseHelper.getInstance(app));
    }

    private Activity settings() {
        return Robolectric.buildActivity(ServerSettingsActivity.class).setup().get();
    }

    private int visibility(Activity activity, int id) {
        return activity.findViewById(id).getVisibility();
    }

    private String source() {
        Activity login = Robolectric.buildActivity(LoginActivity.class).setup().get();
        return ((TextView) login.findViewById(R.id.textDataSource)).getText().toString();
    }
}
