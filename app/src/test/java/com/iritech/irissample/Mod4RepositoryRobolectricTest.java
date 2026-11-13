package com.iritech.irissample;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.face.FaceDatabase;
import com.iritech.irissample.database.face.FaceRepository;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class Mod4RepositoryRobolectricTest {
    @Before public void setup() { clear(); }
    @After public void cleanup() { clear(); }
    private void clear() {
        FaceDatabase.closeInstance();
        DatabaseHelper.resetInstance();
        RuntimeEnvironment.getApplication().deleteDatabase("attendance.db");
    }
    private StudentEntity student(String id, String password) {
        return new StudentEntity(id, "Nguyễn, Văn An", "an@gmail.com", "0912345678", null, password, null);
    }
    @Test public void createEditFaceResaveAndCheckinUseHashWithoutChangingEmbedding() throws Exception {
        run(() -> {
            FaceRepository repo = FaceRepository.getInstance(RuntimeEnvironment.getApplication());
            repo.saveStudent(student("S1", "matkhau123"), null, false, false);
            StudentEntity stored = repo.students().getById("S1");
            String original = stored.checkinPassword;
            assertNotEquals("matkhau123", original);
            assertTrue(CheckinPassword.verify("matkhau123", original));
            repo.saveStudent(student("S1", ""), null, true, false);
            assertEquals(original, repo.students().getById("S1").checkinPassword);
            repo.saveStudent(repo.students().getById("S1"), null, true, false);
            assertEquals(original, repo.students().getById("S1").checkinPassword);
            repo.saveStudent(student("S1", "new-password"), null, true, false);
            DatabaseHelper helper = DatabaseHelper.getInstance(RuntimeEnvironment.getApplication());
            assertNull(helper.verifyCheckinPassword("S1", "matkhau123"));
            assertEquals("Nguyễn, Văn An", helper.verifyCheckinPassword("S1", "new-password"));
        });
    }
    @Test public void invalidMetadataCannotInsertOrOverwriteExistingRow() throws Exception {
        run(() -> {
            FaceRepository repo = FaceRepository.getInstance(RuntimeEnvironment.getApplication());
            repo.saveStudent(student("S1", "secret"), null, false, false);
            StudentEntity bad = student("S2", "secret");
            bad.email = "emailkhonghople";
            assertThrows(IllegalArgumentException.class, () -> repo.saveStudent(bad, null, false, false));
            assertNull(repo.students().getById("S2"));
            StudentEntity edit = student("S1", "changed");
            edit.phone = "abc123xyz";
            assertThrows(IllegalArgumentException.class, () -> repo.saveStudent(edit, null, true, false));
            assertTrue(CheckinPassword.verify("secret", repo.students().getById("S1").checkinPassword));
        });
    }
    @Test public void legacyWrongPasswordDoesNotUpgradeCorrectPasswordDoesAndMigrationIsIdempotent() throws Exception {
        DatabaseHelper helper = DatabaseHelper.getInstance(RuntimeEnvironment.getApplication());
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("student_id", "legacy"); values.put("full_name", "Legacy");
        values.put("checkin_password", "legacy-secret");
        db.insertOrThrow("students", null, values);
        assertNull(helper.verifyCheckinPassword("legacy", "wrong"));
        assertEquals("legacy-secret", password(db));
        assertEquals("Legacy", helper.verifyCheckinPassword("legacy", "legacy-secret"));
        String upgraded = password(db);
        assertTrue(CheckinPassword.isEncoded(upgraded));
        CheckinPasswordMigration.upgrade(db);
        assertEquals(upgraded, password(db));
        assertEquals("Legacy", helper.verifyCheckinPassword("legacy", "legacy-secret"));
    }
    @Test public void backupRestoreUpgradePreservesMetadataAndHashOnSecondRun() {
        SQLiteDatabase db = DatabaseHelper.getInstance(RuntimeEnvironment.getApplication()).getWritableDatabase();
        db.execSQL("INSERT INTO students(student_id,full_name,checkin_password) VALUES('legacy','Legacy','old')");
        CheckinPasswordMigration.upgrade(db);
        String first = password(db);
        assertTrue(CheckinPassword.verify("old", first));
        CheckinPasswordMigration.upgrade(db);
        assertEquals(first, password(db));
        try (Cursor rows = db.rawQuery("SELECT full_name FROM students WHERE student_id='legacy'", null)) {
            assertTrue(rows.moveToFirst()); assertEquals("Legacy", rows.getString(0));
        }
    }
    private String password(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery("SELECT checkin_password FROM students WHERE student_id='legacy'", null)) {
            assertTrue(cursor.moveToFirst()); return cursor.getString(0);
        }
    }
    private void run(Runnable task) throws Exception {
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try { worker.submit(task).get(); } finally { worker.shutdown(); }
    }
}
