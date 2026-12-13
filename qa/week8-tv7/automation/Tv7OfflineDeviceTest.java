package com.iritech.irissample;

import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.auth.AuthRepository;
import com.iritech.irissample.auth.LoginResponse;
import com.iritech.irissample.sync.api.RetrofitSyncApi;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.data.SQLiteSyncRepository;
import com.iritech.irissample.sync.manager.SyncManager;
import com.iritech.irissample.sync.model.SyncResult;
import java.io.File;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/** Two independent app databases and the loopback Docker QA backend. */
@RunWith(AndroidJUnit4.class)
public class Tv7OfflineDeviceTest {
    @Test public void localEditSurvivesModeSwitchAndConvergesWithDocker() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        String url = args.getString("server_url", "");
        assertEquals("Use the loopback Docker QA stack", "http://127.0.0.1:15081/", url);
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue("QA package required", base.getPackageName().endsWith(".qa"));
        String email = args.getString("server_email");
        String password = args.getString("server_password");
        assertNotNull("Provide a Docker QA account", email);
        assertNotNull("Provide a Docker QA credential", password);
        String tag = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String student = "TV7OFF" + tag;
        String subject = "TV7SUB" + tag;
        TestContext contextA = new TestContext(base, tag + "a");
        TestContext contextB = new TestContext(base, tag + "b");
        AndroidSyncPrefs prefsA = preferences(contextA, url);
        AndroidSyncPrefs prefsB = preferences(contextB, url);
        LoginResponse session = login(contextA, email, password);
        for (AndroidSyncPrefs prefs : new AndroidSyncPrefs[]{prefsA, prefsB}) {
            prefs.setAuthToken(session.accessToken);
            prefs.setRefreshToken(session.refreshToken);
        }

        try (SQLiteSyncRepository repoA = new SQLiteSyncRepository(contextA);
             SQLiteSyncRepository repoB = new SQLiteSyncRepository(contextB);
             DatabaseHelper helperA = new DatabaseHelper(contextA);
             DatabaseHelper helperB = new DatabaseHelper(contextB)) {
            SQLiteDatabase a = helperA.getWritableDatabase();
            SQLiteDatabase b = helperB.getWritableDatabase();
            SyncManager managerA = new SyncManager(new RetrofitSyncApi(prefsA), repoA, prefsA, null);
            SyncManager managerB = new SyncManager(new RetrofitSyncApi(prefsB), repoB, prefsB, null);
            try {
                sync(managerA);
                String admin = helperA.getAdminIdByEmail(email);
                assertNotNull("The seeded QA admin must be visible after pulling", admin);
                assertTrue("Create the QA subject", helperA.createSubject(
                        subject, "TV7 offline QA", "Thứ 7 - 07:00 đến 09:00", admin, admin) != -1);
                ContentValues data = new ContentValues();
                data.put("student_id", student);
                data.put("full_name", "TV7 before offline edit");
                data.put("uuid", UUID.randomUUID().toString());
                a.insertOrThrow("students", null, data);
                ContentValues enrollment = new ContentValues();
                enrollment.put("student_id", student);
                enrollment.put("subject_id", subject);
                a.insertOrThrow("enrollments", null, enrollment);
                sync(managerA);
                sync(managerB);
                assertEquals("TV7 before offline edit", name(b, student));
                assertEquals("TV7 offline QA", lookup(b,
                        "SELECT subject_name FROM subjects WHERE subject_id=?", subject));
                assertTrue(exists(b, "SELECT 1 FROM enrollments WHERE student_id=? AND subject_id=?", student, subject));

                prefsB.setServerMode(false);
                ContentValues edit = new ContentValues();
                edit.put("full_name", "TV7 edited in Local Mode");
                assertEquals(1, b.update("students", edit, "student_id=?", new String[]{student}));
                assertEquals("TV7 edited in Local Mode", name(b, student));
                assertTrue("Local mode must skip network sync", managerB.sync().isSkipped());
                sync(managerA);
                assertEquals("TV7 before offline edit", name(a, student));

                prefsB.setServerMode(true);
                sync(managerB);
                sync(managerA);
                assertEquals("TV7 edited in Local Mode", name(a, student));
                assertEquals("TV7 edited in Local Mode", name(b, student));
                assertEquals(0, repoA.getPendingCount());
                assertEquals(0, repoB.getPendingCount());
            } finally {
                a.delete("enrollments", "student_id=? AND subject_id=?", new String[]{student, subject});
                a.delete("students", "student_id=?", new String[]{student});
                a.delete("subjects", "subject_id=?", new String[]{subject});
                managerA.sync();
            }
        } finally {
            contextA.deleteDatabase("attendance.db");
            contextB.deleteDatabase("attendance.db");
            contextA.clearPreferences();
            contextB.clearPreferences();
        }
    }

    private static AndroidSyncPrefs preferences(TestContext context, String url) {
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
        prefs.setServerUrl(url);
        prefs.setServerMode(true);
        return prefs;
    }

    private static LoginResponse login(Context context, String email, String password) throws InterruptedException {
        CountDownLatch ready = new CountDownLatch(1);
        AtomicReference<LoginResponse> session = new AtomicReference<>();
        new AuthRepository(context).login(email, password, new AuthRepository.LoginCallback() {
            @Override public void onSuccess(LoginResponse response) { session.set(response); ready.countDown(); }
            @Override public void onError(String message) { ready.countDown(); }
        });
        assertTrue("Login timed out", ready.await(30, TimeUnit.SECONDS));
        assertNotNull("Docker QA login failed", session.get());
        return session.get();
    }

    private static void sync(SyncManager manager) {
        SyncResult result = manager.sync();
        assertTrue("Docker QA synchronization should succeed", result.isSuccess());
    }

    private static String name(SQLiteDatabase db, String id) {
        return lookup(db, "SELECT full_name FROM students WHERE student_id=?", id);
    }

    private static String lookup(SQLiteDatabase db, String sql, String... args) {
        try (Cursor rows = db.rawQuery(sql, args)) {
            assertTrue("Exactly one fixture row expected", rows.moveToFirst());
            String result = rows.getString(0);
            assertFalse("Duplicate fixture row", rows.moveToNext());
            return result;
        }
    }

    private static boolean exists(SQLiteDatabase db, String sql, String... args) {
        try (Cursor rows = db.rawQuery(sql, args)) { return rows.moveToFirst(); }
    }

    private static final class TestContext extends ContextWrapper {
        private final File root;
        private final String prefix;
        TestContext(Context base, String id) {
            super(base);
            prefix = "tv7-offline-" + id + "-";
            root = new File(base.getCacheDir(), prefix);
            if (!root.mkdirs()) throw new IllegalStateException("Cannot create isolated QA directory");
        }
        @Override public Context getApplicationContext() { return this; }
        @Override public File getFilesDir() { return directory("files"); }
        @Override public File getCacheDir() { return directory("cache"); }
        @Override public File getExternalFilesDir(String type) { return directory("external"); }
        private File directory(String name) {
            File directory = new File(root, name);
            if (!directory.isDirectory() && !directory.mkdirs()) throw new IllegalStateException("Cannot create QA path");
            return directory;
        }
        @Override public File getDatabasePath(String name) { return new File(root, name); }
        @Override public SQLiteDatabase openOrCreateDatabase(String name, int mode, SQLiteDatabase.CursorFactory factory) {
            return SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory);
        }
        @Override public SQLiteDatabase openOrCreateDatabase(String name, int mode,
                SQLiteDatabase.CursorFactory factory, DatabaseErrorHandler handler) {
            return SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name).getPath(), factory, handler);
        }
        @Override public boolean deleteDatabase(String name) { return SQLiteDatabase.deleteDatabase(getDatabasePath(name)); }
        @Override public SharedPreferences getSharedPreferences(String name, int mode) {
            return super.getSharedPreferences(prefix + name, mode);
        }
        void clearPreferences() {
            getSharedPreferences("attendance_sync_preferences", MODE_PRIVATE).edit().clear().commit();
        }
    }
}
