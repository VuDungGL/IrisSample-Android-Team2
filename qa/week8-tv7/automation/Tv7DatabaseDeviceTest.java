package com.iritech.irissample;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.sync.api.SyncApi;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.data.SQLiteSyncRepository;
import com.iritech.irissample.sync.manager.SyncManager;
import com.iritech.irissample.sync.model.SyncPullResponse;
import com.iritech.irissample.sync.model.SyncPushRequest;
import com.iritech.irissample.sync.model.SyncPushResponse;
import com.iritech.irissample.sync.model.SyncResult;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/** Standalone SQLite and legacy migration checks with disposable fixtures. */
@RunWith(AndroidJUnit4.class)
public class Tv7DatabaseDeviceTest {
    @Test public void standaloneAttendancePersistsAndSkipsServer() {
        Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(target.getPackageName().endsWith(".qa"));
        String local = "tv7-standalone-" + UUID.randomUUID();
        Context context = new ContextWrapper(new Cv1TestContext(target)) {
            @Override public Context getApplicationContext() { return this; }
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences(local + name, mode);
            }
        };
        String originalIdentity = AccessPolicy.email();
        String owner = "tv7-local@example.invalid";
        String studentId = "TV7_SQLITE";
        String subjectId = "TV7_SQLITE_SUBJECT";
        String firstTime;
        context.deleteDatabase("attendance.db");
        try {
            AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
            prefs.setServerUrl(InstrumentationRegistry.getArguments().getString("server_url", ""));
            prefs.setServerMode(false);
            assertFalse(prefs.isServerMode());
            DatabaseHelper helper = DatabaseHelper.getInstance(context);
            assertTrue(helper.insertSuperAdmin(owner,"fixture-local-password","Quản trị viên thử nghiệm",
                    "01/01/2000","","",null,""));
            AccessPolicy.signIn(owner);
            String adminId = helper.getAdminIdByEmail(owner);
            assertTrue(helper.createSubject(subjectId,"Lớp kiểm thử SQLite","Thứ 4 - 07:00 đến 09:00",adminId,adminId) != -1);
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("INSERT INTO students(student_id,full_name,checkin_password) VALUES(?,?,?)",
                    new Object[]{studentId,"Sinh viên kiểm thử",CheckinCredential.hash("QaLocalFixture7")});
            db.execSQL("INSERT INTO enrollments(student_id,subject_id) VALUES(?,?)",new Object[]{studentId,subjectId});
            assertTrue(AttendanceRecorder.record(context,studentId,subjectId));
            firstTime = oneText(db,"SELECT checkin_time FROM checkin_history WHERE student_id=?",studentId);
            assertFalse(AttendanceRecorder.record(context,studentId,subjectId));
            assertEquals(firstTime,oneText(db,"SELECT checkin_time FROM checkin_history WHERE student_id=?",studentId));
            try (SQLiteSyncRepository sync = new SQLiteSyncRepository(context)) {
                SyncApi forbidden = new SyncApi() {
                    @Override public SyncPushResponse push(SyncPushRequest request) {
                        throw new AssertionError("Standalone made a Push request");
                    }
                    @Override public SyncPullResponse pull(long sinceSeq,int limit) {
                        throw new AssertionError("Standalone made a Pull request");
                    }
                };
                SyncResult result = new SyncManager(forbidden,sync,prefs,null).sync();
                assertEquals(SyncResult.ErrorType.SKIPPED_STANDALONE,result.getErrorType());
                assertEquals(0,result.getPushedCount());
                assertEquals(0,result.getPulledCount());
            }
            helper.close();
            try (DatabaseHelper reopened = new DatabaseHelper(context)) {
                SQLiteDatabase reopenedDb = reopened.getReadableDatabase();
                assertEquals("1",oneText(reopenedDb,"SELECT count(*) FROM checkin_history WHERE student_id=? AND subject_id=?",studentId,subjectId));
                assertEquals(firstTime,oneText(reopenedDb,"SELECT checkin_time FROM checkin_history WHERE student_id=?",studentId));
                assertEquals("1",oneText(reopenedDb,"SELECT count(*) FROM enrollments WHERE student_id=? AND subject_id=?",studentId,subjectId));
                assertEquals("ok",oneText(reopenedDb,"PRAGMA integrity_check"));
                try (Cursor violations = reopenedDb.rawQuery("PRAGMA foreign_key_check", null)) {
                    assertFalse("SQLite contains a foreign key violation",violations.moveToFirst());
                }
                assertEquals("Sinh viên kiểm thử",reopened.verifyCheckinPassword(studentId,"QaLocalFixture7"));
            }
        } finally {
            if (originalIdentity == null) AccessPolicy.signOut(); else AccessPolicy.signIn(originalIdentity);
            DatabaseHelper.resetInstance();
            context.deleteDatabase("attendance.db");
            context.getSharedPreferences("attendance_sync_preferences",Context.MODE_PRIVATE).edit().clear().commit();
        }
    }

    @Test public void legacyPlaintextCredentialMigrates() {
        verifyMigration("tv7-fixture-only");
    }

    @Test public void legacyCredentialStartingWithDollarMigrates() {
        verifyMigration("$tv7-fixture-only");
    }

    private static void verifyMigration(String fixture) {
        Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(target.getPackageName().endsWith(".qa"));
        Context context = new Cv1TestContext(target);
        context.deleteDatabase("attendance.db");
        try (DatabaseHelper helper = new DatabaseHelper(context)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            String id = "TV7_LEGACY_FIXTURE";
            db.execSQL("INSERT INTO students(student_id,full_name,checkin_password) VALUES(?,?,?)",
                    new Object[]{id, "Sinh viên kiểm thử", fixture});
            int migrated = helper.hashPlaintextCheckinPasswords();
            boolean stillPlaintext;
            try (Cursor row = db.rawQuery("SELECT checkin_password FROM students WHERE student_id=?", new String[]{id})) {
                assertTrue(row.moveToFirst());
                stillPlaintext = fixture.equals(row.getString(0));
            }
            boolean verifies = helper.verifyCheckinPassword(id, fixture) != null;
            assertTrue("migrated=" + migrated + ", stillPlaintext=" + stillPlaintext + ", verifies=" + verifies,
                    migrated == 1 && !stillPlaintext && verifies);
        } finally {
            context.deleteDatabase("attendance.db");
        }
    }

    private static String oneText(SQLiteDatabase db,String sql,String... args) {
        try (Cursor row = db.rawQuery(sql,args)) {
            assertTrue(row.moveToFirst());
            String value = row.getString(0);
            assertFalse("Expected exactly one result",row.moveToNext());
            return value;
        }
    }
}
