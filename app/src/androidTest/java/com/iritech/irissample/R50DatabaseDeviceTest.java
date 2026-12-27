package com.iritech.irissample;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.face.*;
import com.iritech.irissample.face.FaceVector;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Synthetic persistence fixtures under cache only. Requires QA; never opens production attendance.db. */
@RunWith(AndroidJUnit4.class)
public class R50DatabaseDeviceTest {
    private Context context;
    private FaceRepository repo;
    private boolean started;
    private final List<File> files = new ArrayList<>();
    private static float[] vector(int axis, int dimension) { float[] value=new float[dimension]; value[axis]=1; return value; }
    private FaceVector r50(int axis) { return new FaceVector("r50", vector(axis,512)); }
    @Before public void setup() {
        Context target=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue("Use the isolated QA variant", target.getPackageName().endsWith(".qa"));
        context=new Cv1TestContext(target);
        assertTrue(context.getDatabasePath("attendance.db").getAbsolutePath().contains("cv1-instrumentation"));
        started=true;
        AccessPolicy.signOut(); FaceDatabase.closeInstance(); DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db"); context.deleteDatabase("face_biometrics.db");
        try(DatabaseHelper db=new DatabaseHelper(context)) {
            assertTrue(db.insertSuperAdmin("r50-qa@example.invalid","qa-password","QA","","","",null,""));
        }
        AccessPolicy.signIn("r50-qa@example.invalid"); repo=FaceRepository.getInstance(context);
    }
    @After public void cleanup() {
        if(!started)return;
        AccessPolicy.signOut(); FaceDatabase.closeInstance(); DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db"); context.deleteDatabase("face_biometrics.db");
        for(File file:files)file.delete();
    }
    private File photo(String type,int color) throws Exception {
        File file=File.createTempFile("avatar_", ".jpg",FacePhotoFiles.directory(context,type)); files.add(file);
        Bitmap bitmap=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888); bitmap.eraseColor(color);
        try(FileOutputStream out=new FileOutputStream(file)){assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG,90,out));}
        finally{bitmap.recycle();} return file;
    }
    private StudentEntity student(String id,File photo) {
        return new StudentEntity(id,"QA Student "+id,"","",photo.getPath(),"qa-password",null);
    }
    private void save(String id,int axis) throws Exception {
        assertFalse(repo.saveStudentWithR50(student(id,photo("students",0xff224466+axis)),null,false,true,r50(axis)).isDuplicate());
    }
    @Test public void r50RoundTripNeverWritesTheMbfColumn() throws Exception {
        save("S1",0);
        assertArrayEquals(vector(0,512),repo.getEmbeddingR50("S1","students"),0);
        assertNull(repo.students().getById("S1").embedding512);
        assertEquals(1,repo.getR50Candidates("students").size());
    }
    @Test public void preexistingMbfAnd192BytesRemainDistinct() throws Exception {
        StudentEntity s=student("S1",photo("students",0xff123456)); s.embedding=vector(2,192);s.embedding512=vector(3,512);
        repo.saveStudent(s,null,false,true); repo.saveFaceEmbeddingR50("S1","students",r50(4));
        assertArrayEquals(vector(2,192),repo.getEmbedding("S1","students"),0);
        assertArrayEquals(vector(3,512),repo.getEmbedding512("S1"),0);
        assertArrayEquals(vector(4,512),repo.getEmbeddingR50("S1","students"),0);
    }
    @Test public void duplicateR50RollsBackWholeNewStudent() throws Exception {
        save("S1",0);
        assertTrue(repo.saveStudentWithR50(student("S2",photo("students",0xff556677)),null,false,true,r50(0)).isDuplicate());
        assertNull(repo.students().getById("S2"));
    }
    @Test public void invalidIdentityCannotBeStoredAsR50() throws Exception {
        StudentEntity s=student("S1",photo("students",0xff224466));
        assertThrows(IllegalArgumentException.class,()->repo.saveStudentWithR50(s,null,false,true,new FaceVector("mbf",vector(0,512))));
        assertNull(repo.students().getById("S1"));
    }
    @Test public void failedR50InsertRollsBackStudentPasswordAndEnrollment() throws Exception {
        DatabaseHelper.getInstance(context).getWritableDatabase().execSQL("INSERT INTO subjects(subject_id,subject_name) VALUES('M1','QA Math')");
        DatabaseHelper.getInstance(context).getWritableDatabase().execSQL("CREATE TRIGGER qa_r50_failure BEFORE INSERT ON face_embeddings_r50 BEGIN SELECT RAISE(ABORT,'QA rollback'); END");
        StudentEntity s=student("S1",photo("students",0xff334455));
        assertThrows(RuntimeException.class,()->repo.saveStudentWithR50(s,"M1",false,true,r50(0)));
        assertNull(repo.students().getById("S1")); assertNull(repo.getEmbeddingR50("S1","students"));
        try(Cursor rows=DatabaseHelper.getInstance(context).getReadableDatabase().rawQuery(
                "SELECT (SELECT COUNT(*) FROM students WHERE student_id='S1'),(SELECT COUNT(*) FROM enrollments WHERE student_id='S1')",null)) {
            assertTrue(rows.moveToFirst()); assertEquals(0,rows.getInt(0)); assertEquals(0,rows.getInt(1));
        }
    }
    @Test public void failedR50ReplacementPreservesOriginalPhotoAndVector() throws Exception {
        save("S1",0); String old=repo.students().getById("S1").photoPath;
        DatabaseHelper.getInstance(context).getWritableDatabase().execSQL("CREATE TRIGGER qa_r50_failure BEFORE INSERT ON face_embeddings_r50 BEGIN SELECT RAISE(ABORT,'QA rollback'); END");
        StudentEntity changed=student("S1",photo("students",0xffabcdef));
        assertThrows(RuntimeException.class,()->repo.saveStudentWithR50(changed,null,true,true,r50(0)));
        assertEquals(old,repo.students().getById("S1").photoPath); assertTrue(new File(old).isFile());
        assertArrayEquals(vector(0,512),repo.getEmbeddingR50("S1","students"),0);
    }
    @Test public void changedImageBytesInvalidateOldVectorWithoutRelabelingAnything() throws Exception {
        save("S1",0); File source=new File(repo.students().getById("S1").photoPath);
        try(FileOutputStream out=new FileOutputStream(source)){out.write(new byte[]{1,2,3});}
        assertNull(repo.getEmbeddingR50("S1","students")); assertTrue(repo.getR50Candidates("students").isEmpty());
    }
    @Test public void missingImageOrWrongModelHashIsNeverMatched() throws Exception {
        save("S1",0); DatabaseHelper.getInstance(context).getWritableDatabase().execSQL("UPDATE face_embeddings_r50 SET model_sha256='invalid'");
        assertNull(repo.getEmbeddingR50("S1","students"));
        new File(repo.students().getById("S1").photoPath).delete();
        assertNull(repo.getEmbeddingR50("S1","students"));
    }
    @Test public void deleteOnlyRequestedTypeEvenWhenStudentAndLecturerShareId() throws Exception {
        save("SAME",0); File adminPhoto=photo("admins",0xff998877);
        DatabaseHelper.getInstance(context).getWritableDatabase().execSQL("INSERT INTO admin(admin_id,email,full_name,role,photo_path) VALUES('SAME','lecturer@example.invalid','QA Lecturer','ADMIN',?)",new Object[]{adminPhoto.getPath()});
        repo.saveFaceEmbeddingR50("SAME","admins",r50(1)); repo.deleteFaceEmbedding("SAME","students");
        assertNull(repo.getEmbeddingR50("SAME","students")); assertArrayEquals(vector(1,512),repo.getEmbeddingR50("SAME","admins"),0);
    }
    @Test public void studentAndLecturerDuplicateChecksUseTheSameR50Space() throws Exception {
        save("S1",0); assertTrue(repo.checkDuplicateFaceR50(vector(0,512),"admins",null).isDuplicate());
        assertFalse(repo.checkDuplicateFaceR50(vector(1,512),"admins",null).isDuplicate());
    }
    @Test public void twoConcurrentWritersCommitOnlyOneMatchingFace() throws Exception {
        File p1=photo("students",0xff112233),p2=photo("students",0xff445566);
        ExecutorService pool=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            Future<Boolean> one=pool.submit(()->{start.await();return !repo.saveStudentWithR50(student("S1",p1),null,false,true,r50(0)).isDuplicate();});
            Future<Boolean> two=pool.submit(()->{start.await();return !repo.saveStudentWithR50(student("S2",p2),null,false,true,r50(0)).isDuplicate();});
            start.countDown(); assertNotEquals(one.get(60,TimeUnit.SECONDS),two.get(60,TimeUnit.SECONDS));
            assertEquals(1,repo.getR50Candidates("students").size());
        } finally {pool.shutdownNow();}
    }
    @Test public void version27UpgradePreservesLegacyDataAndAddsEmptyR50Table() throws Exception {
        StudentEntity legacy=student("OLD",photo("students",0xff778899));legacy.embedding=vector(1,192);legacy.embedding512=vector(2,512);
        repo.saveStudent(legacy,null,false,true);
        FaceDatabase.closeInstance();DatabaseHelper.resetInstance();
        try(SQLiteDatabase old=SQLiteDatabase.openDatabase(context.getDatabasePath("attendance.db").getPath(),null,SQLiteDatabase.OPEN_READWRITE)){
            old.execSQL("DROP TABLE face_embeddings_r50"); old.execSQL("DROP TABLE IF EXISTS room_master_table");old.setVersion(27);
        }
        repo=FaceRepository.getInstance(context);
        assertArrayEquals(vector(1,192),repo.getEmbedding("OLD","students"),0);
        assertArrayEquals(vector(2,512),repo.getEmbedding512("OLD"),0);
        assertTrue(repo.getR50Candidates("students").isEmpty());
        assertEquals(28,DatabaseHelper.getInstance(context).getReadableDatabase().getVersion());
    }
    @Test public void encryptedDatabaseBackupRestoreIncludesR50AndSourceBinding() throws Exception {
        save("S1",0); BackupRestoreHelper backups=new BackupRestoreHelper(context);File backup=backups.backupDatabase("qa-password");
        assertNotNull(backup);files.add(backup);repo=FaceRepository.getInstance(context);
        repo.deleteFaceEmbedding("S1","students");assertNull(repo.getEmbeddingR50("S1","students"));
        assertTrue(backups.restoreDatabase(backup,"qa-password")); repo=FaceRepository.getInstance(context);
        assertArrayEquals(vector(0,512),repo.getEmbeddingR50("S1","students"),0);
    }
    @Test public void clearingServerCacheRemovesR50AlongWithItsOwners() throws Exception {
        save("S1",0);DatabaseHelper.getInstance(context).clearServerCache();
        try(Cursor rows=DatabaseHelper.getInstance(context).getReadableDatabase().rawQuery("SELECT COUNT(*) FROM face_embeddings_r50",null)){
            assertTrue(rows.moveToFirst());assertEquals(0,rows.getInt(0));
        }
    }
}
