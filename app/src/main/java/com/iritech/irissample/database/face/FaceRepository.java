package com.iritech.irissample.database.face;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import androidx.annotation.WorkerThread;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.iritech.irissample.FaceMatchHelper;
import com.iritech.irissample.FacePhotoFiles;
import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.StudentRepository;
import com.iritech.irissample.face.Face512EmbeddingExtractor;
import com.iritech.irissample.face.FaceModelConfig;
import com.iritech.irissample.face.FaceModelIdentity;
import com.iritech.irissample.face.FaceVector;
import com.iritech.irissample.face.R50EmbeddingHelper;
import com.iritech.irissample.face.R50FaceIndexer;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/** One database and one registration lock for students and admin biometrics. */
public final class FaceRepository {
    private static final String TAG = "FaceRepository";
    private static volatile FaceRepository INSTANCE;
    private final Context context;
    private final FaceDatabase database;
    private final StudentRepository students;
    private final ReentrantLock registrationLock = new ReentrantLock();
    private boolean legacySynced;

    private FaceRepository(Context context) {
        this.context = context.getApplicationContext();
        database = FaceDatabase.getInstance(this.context);
        students = new StudentRepository(database);
    }

    public static FaceRepository getInstance(Context context) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            if (INSTANCE == null) {
                synchronized (FaceRepository.class) {
                    if (INSTANCE == null) INSTANCE = new FaceRepository(context);
                }
            }
            return INSTANCE;
        }
    }

    static void resetInstance() { INSTANCE = null; }
    public StudentRepository students() { return students; }

    private static void validateType(String type) {
        if (!"students".equals(type) && !"admins".equals(type)) {
            throw new IllegalArgumentException("Unknown face user type: " + type);
        }
    }

    /** Snapshot for repeated RAM matching/benchmarking. No JPG access or inference. */
    @WorkerThread public List<FaceEmbeddingEntity> getEmbeddings(String type) {
        if (type != null) validateType(type);
        List<FaceEmbeddingEntity> result = new ArrayList<>();
        if (type == null || "students".equals(type)) result.addAll(database.studentDao().getFaceEmbeddings());
        if (type == null || "admins".equals(type)) result.addAll(database.faceEmbeddingDao().getByUserType("admins"));
        return result;
    }

    /** Invalid input raises an error; it must never be interpreted as permission to register. */
    @WorkerThread public DuplicateCheckResult checkDuplicateFace(float[] embedding, String type, String excludeId) {
        registrationLock.lock();
        try {
            DuplicateCheckResult result =
                    FaceMatcher.findBestMatch(embedding, getEmbeddings(type), type, excludeId);
            if (result.isDuplicate() || !"admins".equals(type)
                    || embedding.length != Mbf512SimilarityCalculator.VECTOR_DIMENSION) return result;
            // A lecturer face must not belong to a student either, whoever was registered first.
            // excludeId is an admin ID, so it never excludes a student.
            DuplicateCheckResult student =
                    Mbf512FaceMatcher.findBestMatch(embedding, getMbf512Candidates(), null);
            return student.isDuplicate() ? DuplicateCheckResult.studentDuplicate(student.getMatchedEntityId(),
                    student.getMatchedName(), student.getSimilarity()) : result;
        } finally { registrationLock.unlock(); }
    }

    @WorkerThread public float[] getEmbedding(String id, String type) {
        validateType(type);
        if ("students".equals(type)) {
            StudentEntity student = students.getById(id);
            return student == null || student.deletedAt != null ? null : student.embedding;
        }
        FaceEmbeddingEntity face = database.faceEmbeddingDao().getByEntityId(id, type);
        return face == null ? null : FaceEmbeddingConverter.toFloatArray(face.getEmbeddingBlob());
    }

    /** Check + student/embedding + enrollment commit share a registration lock and Room transaction. */
    @WorkerThread public boolean insertStudentWithoutFace(StudentEntity student) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            if (student.studentId.trim().isEmpty()) throw new IllegalArgumentException("Mã sinh viên trống");
            if (student.embedding != null) throw new IllegalArgumentException("Use face registration to save an embedding");
            registrationLock.lock();
            try {
                boolean inserted = database.runInTransaction(() -> {
                    com.iritech.irissample.AccessPolicy.requireStudentWrite(context,
                            database.getOpenHelper().getWritableDatabase(), student.studentId, null, false);
                    if (students.getById(student.studentId) != null) return false;
                    students.saveWithPassword(student, null, false, false);
                    return true;
                });
                if (inserted && student.photoPath != null) legacySynced = false;
                return inserted;
            } finally { registrationLock.unlock(); }
        }
    }

    @WorkerThread public DuplicateCheckResult saveStudent(StudentEntity student, String subjectId,
                                                          boolean edit, boolean newPhoto) {
        return saveStudentInternal(student, subjectId, edit, newPhoto, false, false);
    }

    @WorkerThread public DuplicateCheckResult saveStudentWithPassword(StudentEntity student, String subjectId,
                                                                      boolean edit, boolean newPhoto) {
        return saveStudentInternal(student, subjectId, edit, newPhoto, true, false);
    }

    private DuplicateCheckResult saveStudentInternal(StudentEntity student, String subjectId,
                                                     boolean edit, boolean newPhoto, boolean rawPassword, boolean deferPhotoCleanup) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try {
                if (student.studentId.trim().isEmpty()) throw new IllegalArgumentException("Mã sinh viên trống");
                String[] originalPhoto = {null};
                DuplicateCheckResult result = database.runInTransaction(() -> {
                    com.iritech.irissample.AccessPolicy.requireStudentWrite(context,
                            database.getOpenHelper().getWritableDatabase(), student.studentId, subjectId, false);
                    StudentEntity original = students.getById(student.studentId);
                    originalPhoto[0] = original == null ? null : original.photoPath;
                    if (newPhoto || (students.getById(student.studentId) == null && (student.embedding != null || student.embedding512 != null))) {
                        if (student.embedding512 != null && !Mbf512SimilarityCalculator.isValidEmbedding(student.embedding512))
                            throw new IllegalArgumentException("Vector MBF 512D không hợp lệ");
                        if (student.embedding512 != null && original != null && original.deletedAt == null
                                && !Mbf512SimilarityCalculator.isValidEmbedding(original.embedding512)
                                && FaceSimilarityCalculator.isValidEmbedding(original.embedding)
                                && !FaceSimilarityCalculator.isValidEmbedding(student.embedding))
                            throw new IllegalArgumentException("Cần xác minh khuôn mặt với hồ sơ 192D cũ");
                        if (student.embedding != null) {
                            float[] previous = getEmbedding(student.studentId, "students");
                            if (FaceSimilarityCalculator.isValidEmbedding(previous) && !FaceSimilarityCalculator.isMatch(previous, student.embedding)) {
                                throw new IllegalArgumentException("Khuôn mặt không khớp với sinh viên hiện tại");
                            }
                            DuplicateCheckResult duplicate = checkDuplicateFace(student.embedding, "students", student.studentId);
                            if (duplicate.isDuplicate()) return duplicate;
                        }
                        if (student.embedding512 != null) {
                            float[] previous512 = getEmbedding512(student.studentId);
                            if (Mbf512SimilarityCalculator.isValidEmbedding(previous512) && !Mbf512SimilarityCalculator.isMatch(previous512, student.embedding512)) {
                                throw new IllegalArgumentException("Khuôn mặt không khớp với sinh viên hiện tại");
                            }
                            DuplicateCheckResult duplicate512 = checkDuplicateFaceMbf512(student.embedding512, student.studentId);
                            if (duplicate512.isDuplicate()) return duplicate512;
                        }
                    }
                    if (rawPassword) students.saveWithPassword(student, subjectId, edit, newPhoto);
                    else students.save(student, subjectId, edit, newPhoto);
                    return DuplicateCheckResult.noDuplicate();
                });
                if (!result.isDuplicate()) {
                    if (!deferPhotoCleanup) deleteUnreferencedPhoto(originalPhoto[0]);
                    if (student.embedding == null && student.embedding512 == null && student.photoPath != null) legacySynced = false;
                }
                return result;
            } finally { registrationLock.unlock(); }
        }
    }

    @WorkerThread public boolean saveFaceEmbedding(String id, String type, String name, String path, float[] embedding) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            validateType(type);
            byte[] blob = FaceEmbeddingConverter.fromFloatArray(embedding);
            if (id == null || id.trim().isEmpty() || blob == null) {
                throw new IllegalArgumentException("Invalid face identity or embedding");
            }
            registrationLock.lock();
            try {
                return database.runInTransaction(() -> {
                    com.iritech.irissample.AccessPolicy.requireFaceWrite(context,
                            database.getOpenHelper().getWritableDatabase(), id, type);
                    boolean saved = storeEmbedding(id, type, name, path, blob);
                    if (saved) auditFace(id, type, false);
                    return saved;
                });
            } finally { registrationLock.unlock(); }
        }
    }

    private boolean storeEmbedding(String id, String type, String name, String path, byte[] blob) {
        if ("students".equals(type)) {
            float[] vector = FaceEmbeddingConverter.toFloatArray(blob);
            if (vector.length != Mbf512SimilarityCalculator.VECTOR_DIMENSION) {
                return database.studentDao().updateEmbedding(id, blob) == 1;
            }
            // Ghi kèm dấu vân ảnh nguồn để đồng bộ biết vector 512D được tính từ ảnh nào.
            StudentEntity student = database.studentDao().getById(id);
            String sourceSha = student == null || student.photoPath == null ? null
                    : com.iritech.irissample.sync.data.StudentPhotoCodec
                            .sha256File(new java.io.File(student.photoPath));
            return (sourceSha != null
                    ? database.studentDao().updateEmbedding512WithSource(id, blob, sourceSha)
                    : database.studentDao().updateEmbedding512(id, blob)) == 1;
        }
        database.faceEmbeddingDao().insertOrUpdate(new FaceEmbeddingEntity(
                id, type, name, path, blob, System.currentTimeMillis()));
        return true;
    }

    @WorkerThread public DuplicateCheckResult registerFaceIfNoDuplicate(String id, String type, String name,
                                                                        String path, float[] embedding) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try {
                DuplicateCheckResult duplicate = checkDuplicateFace(embedding, type, id);
                if (duplicate.isDuplicate()) return duplicate;
                if (!saveFaceEmbedding(id, type, name, path, embedding)) {
                    throw new IllegalStateException("Face owner does not exist");
                }
                return DuplicateCheckResult.noDuplicate();
            } finally { registrationLock.unlock(); }
        }
    }

    /** Admin profile and its new embedding commit in the same physical database. */
    @WorkerThread public DuplicateCheckResult updateAdmin(String email, String newEmail, String password,
            String name, String dob, String phone, String gender, String path, String description, float[] embedding) {
        return updateAdminInternal(email, newEmail, password, name, dob, phone, gender, path, description, embedding, false);
    }

    @WorkerThread public DuplicateCheckResult updateAdminR50(String email, String newEmail, String password,
            String name, String dob, String phone, String gender, String path, String description, FaceVector embedding) {
        if (embedding != null && !FaceModelConfig.MODEL_R50.equals(embedding.model))
            throw new IllegalArgumentException("R50 identity required");
        return updateAdminInternal(email, newEmail, password, name, dob, phone, gender, path, description,
                embedding == null ? null : embedding.copy(), true);
    }

    private DuplicateCheckResult updateAdminInternal(String email, String newEmail, String password,
            String name, String dob, String phone, String gender, String path, String description,
            float[] embedding, boolean r50) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try {
                String[] originalPhoto = {null};
                DuplicateCheckResult result = database.runInTransaction(() -> {
                    SupportSQLiteDatabase db = database.getOpenHelper().getWritableDatabase();
                    com.iritech.irissample.AccessPolicy.requireAdminProfileWrite(context, db, email);
                    String id;
                    try (Cursor cursor = db.query("SELECT admin_id,photo_path FROM admin WHERE email = ?", new Object[]{email})) {
                        if (!cursor.moveToFirst()) throw new IllegalStateException("Tài khoản không còn tồn tại");
                        id = cursor.getString(0);
                        originalPhoto[0] = cursor.getString(1);
                    }
                    if (newEmail == null || !android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                        throw new IllegalArgumentException("Email không hợp lệ");
                    }
                    try (Cursor duplicateEmail = db.query("SELECT admin_id FROM admin WHERE email = ? COLLATE NOCASE AND admin_id != ?",
                            new Object[]{newEmail, id})) {
                        if (duplicateEmail.moveToFirst()) throw new IllegalArgumentException("Email đã được sử dụng");
                    }
                    try (Cursor duplicateStudent = db.query("SELECT student_id FROM students WHERE email = ? COLLATE NOCASE",
                            new Object[]{newEmail})) {
                        if (duplicateStudent.moveToFirst()) throw new IllegalArgumentException("Email đã được sử dụng");
                    }
                    if (embedding != null) {
                        float[] previous = r50 ? getEmbeddingR50(id, "admins") : getEmbedding(id, "admins");
                        if (r50 && previous == null && getEmbedding(id, "admins") != null)
                            throw new IllegalArgumentException("Ảnh tham chiếu cũ chưa tạo được R50. Cần đăng ký lại theo quy trình khôi phục hồ sơ.");
                        if (previous != null && previous.length == embedding.length
                                && !(r50 ? FaceModelConfig.matches(previous, embedding) : embedding.length == Mbf512SimilarityCalculator.VECTOR_DIMENSION
                                    ? Mbf512SimilarityCalculator.isMatch(previous, embedding)
                                    : FaceSimilarityCalculator.isMatch(previous, embedding))) {
                            throw new IllegalArgumentException("Khuôn mặt không khớp với tài khoản hiện tại");
                        }
                        DuplicateCheckResult duplicate = r50 ? checkDuplicateFaceR50(embedding, "admins", id)
                                : checkDuplicateFace(embedding, "admins", id);
                        if (duplicate.isDuplicate()) return duplicate;
                    }
                    // Capture the authorized actor before an email rename changes its lookup.
                    com.iritech.irissample.TransactionalOperationAudit.record(context, db,
                            com.iritech.irissample.TransactionalOperationAudit.Action.ADMIN_UPDATE, id, null);
                    if (embedding != null) auditFace(id, "admins", false);
                    ContentValues values = new ContentValues();
                    values.put("email", newEmail);
                    values.put("full_name", name);
                    values.put("date_of_birth", dob);
                    values.put("phone", phone);
                    values.put("gender", gender);
                    values.put("description", description);
                    if (path != null) values.put("photo_path", path);
                    if (password != null && !password.isEmpty()) values.put("password", hashPassword(password));
                    if (db.update("admin", SQLiteDatabase.CONFLICT_ABORT, values, "admin_id = ?", new Object[]{id}) != 1) {
                        throw new IllegalStateException("Không thể cập nhật tài khoản");
                    }
                    if (embedding != null && r50) storeR50(id, "admins", new FaceVector(FaceModelConfig.MODEL_R50, embedding));
                    else if (embedding != null) storeEmbedding(id, "admins", name, path, FaceEmbeddingConverter.fromFloatArray(embedding));
                    else {
                        FaceEmbeddingEntity stored = database.faceEmbeddingDao().getByEntityId(id, "admins");
                        if (stored != null) {
                            stored.setFullName(name);
                            database.faceEmbeddingDao().insertOrUpdate(stored);
                        }
                    }
                    return DuplicateCheckResult.noDuplicate();
                });
                if (!result.isDuplicate()) deleteUnreferencedPhoto(originalPhoto[0]);
                return result;
            } finally { registrationLock.unlock(); }
        }
    }

    private void deleteUnreferencedPhoto(String path) {
        if (path == null) return;
        try (Cursor references = database.getOpenHelper().getReadableDatabase().query(
                "SELECT 1 FROM students WHERE photo_path = ? UNION ALL SELECT 1 FROM admin WHERE photo_path = ? LIMIT 1",
                new Object[]{path, path})) {
            if (references.moveToFirst()) return;
            File old = new File(path).getCanonicalFile();
            String name = old.getName();
            if (!name.startsWith("avatar_") && !name.startsWith("face_") && !name.startsWith("temp_avatar_")) return;
            for (String type : new String[]{"students", "admins"}) {
                if (FacePhotoFiles.directory(context, type).getCanonicalFile().equals(old.getParentFile())) old.delete();
            }
        } catch (Exception e) {
            // Housekeeping must not turn a committed save into a reported failure.
            Log.w(TAG, "Could not remove an unused avatar", e);
        }
    }

    private static String hashPassword(String password) {
        return com.iritech.irissample.PasswordHash.create(password);
    }
    @WorkerThread public void deleteFaceEmbedding(String id, String type) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            validateType(type);
            registrationLock.lock();
            try {
                database.runInTransaction(() -> {
                    com.iritech.irissample.AccessPolicy.requireFaceWrite(context,
                            database.getOpenHelper().getWritableDatabase(), id, type);
                    boolean changed;
                    if ("students".equals(type)) {
                        StudentEntity owner = database.studentDao().getById(id);
                        changed = owner != null && (owner.embedding != null || owner.embedding512 != null);
                        if (owner != null) {
                            database.studentDao().updateEmbedding(id, null);
                            database.studentDao().updateEmbedding512WithSource(id, null, null);
                        }
                    } else changed = database.faceEmbeddingDao().deleteByEntityId(id, type) == 1;
                    changed |= database.getOpenHelper().getWritableDatabase().delete("face_embeddings_r50",
                            "entity_id=? AND user_type=?", new Object[]{id, type}) > 0;
                    if (changed) auditFace(id, type, true);
                });
            } finally { registrationLock.unlock(); }
        }
    }

    private void auditFace(String id, String type, boolean deleted) {
        com.iritech.irissample.TransactionalOperationAudit.Action action;
        if ("students".equals(type)) action = deleted
                ? com.iritech.irissample.TransactionalOperationAudit.Action.STUDENT_FACE_DELETE
                : com.iritech.irissample.TransactionalOperationAudit.Action.STUDENT_FACE_SAVE;
        else action = deleted
                ? com.iritech.irissample.TransactionalOperationAudit.Action.ADMIN_FACE_DELETE
                : com.iritech.irissample.TransactionalOperationAudit.Action.ADMIN_FACE_SAVE;
        com.iritech.irissample.TransactionalOperationAudit.record(context,
                database.getOpenHelper().getWritableDatabase(), action, id, null);
    }

    /** Import the first CV1 database, then derive only missing legacy vectors. */
    @WorkerThread public void syncLegacyDataIfRequired(Context ignored, FaceMatchHelper helper) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try {
                if (legacySynced) return;
                importPreviousFaceDatabase();
                for (StudentEntity student : database.studentDao().getAll()) {
                    if (!FaceSimilarityCalculator.isValidEmbedding(student.embedding)) {
                        indexLegacyPhoto(student.studentId, "students", student.fullName, student.photoPath, helper);
                    }
                }
                try (Cursor cursor = database.getOpenHelper().getReadableDatabase().query(
                        "SELECT admin_id,full_name,photo_path FROM admin")) {
                    while (cursor.moveToNext()) {
                        String id = cursor.getString(0);
                        if (!com.iritech.irissample.FaceEmbeddingValidator.isValid(getEmbedding(id, "admins"))) {
                            indexLegacyPhoto(id, "admins", cursor.getString(1), cursor.getString(2), helper);
                        }
                    }
                }
                legacySynced = true;
            } finally { registrationLock.unlock(); }
        }
    }

    private void importPreviousFaceDatabase() {
        SupportSQLiteDatabase db = database.getOpenHelper().getWritableDatabase();
        db.execSQL("CREATE TABLE IF NOT EXISTS cv1_import_state (id INTEGER NOT NULL PRIMARY KEY)");
        try (Cursor state = db.query("SELECT id FROM cv1_import_state WHERE id=1")) {
            if (state.moveToFirst()) return;
        }
        File oldFile = context.getDatabasePath("face_biometrics.db");
        database.runInTransaction(() -> {
            if (oldFile.exists()) {
                try (SQLiteDatabase old = SQLiteDatabase.openDatabase(oldFile.getPath(), null, SQLiteDatabase.OPEN_READONLY);
                     Cursor cursor = old.rawQuery("SELECT entity_id,user_type,full_name,photo_path,embedding_blob FROM face_embeddings", null)) {
                    while (cursor.moveToNext()) {
                        String id = cursor.getString(0), type = cursor.getString(1);
                        float[] vector = FaceEmbeddingConverter.toFloatArray(cursor.getBlob(4));
                        if (vector == null || (!"students".equals(type) && !"admins".equals(type))) continue;
                        boolean ownerExists;
                        try (Cursor owner = db.query("SELECT 1 FROM " + ("students".equals(type) ? "students WHERE student_id" : "admin WHERE admin_id")
                                + " = ?", new Object[]{id})) { ownerExists = owner.moveToFirst(); }
                        if (ownerExists && !com.iritech.irissample.FaceEmbeddingValidator.isValid(getEmbedding(id, type))) {
                            storeEmbedding(id, type, cursor.getString(2), cursor.getString(3), FaceEmbeddingConverter.fromFloatArray(vector));
                        }
                    }
                }
            }
            db.execSQL("INSERT INTO cv1_import_state(id) VALUES(1)");
        });
    }

    private void indexLegacyPhoto(String id, String type, String name, String recordedPath, FaceMatchHelper helper) {
        File file = recordedPath == null ? null : new File(recordedPath);
        if (file == null || !file.isFile()) {
            File root = context.getExternalFilesDir(null);
            if (root == null) root = context.getFilesDir();
            file = new File(new File(root, type), "avatar_" + id + ".jpg");
            if (!file.isFile()) file = new File(new File(root, type), "face_" + id + ".jpg");
        }
        if (!file.isFile()) return; // Keep the student; enroll their face later if the photo is missing.
        Bitmap bitmap = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), bounds);
            bounds.inJustDecodeBounds = false;
            bounds.inSampleSize = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / bounds.inSampleSize > 512) bounds.inSampleSize *= 2;
            bitmap = BitmapFactory.decodeFile(file.getPath(), bounds);
            if (bitmap == null) { Log.w(TAG, "Unreadable legacy face image for " + id); return; }
            float[] vector = helper.getFaceEmbedding(bitmap);
            if (!FaceSimilarityCalculator.isValidEmbedding(vector)) {
                throw new IllegalStateException("Không thể chuyển vector cũ: " + id);
            }
            storeEmbedding(id, type, name, file.getPath(), FaceEmbeddingConverter.fromFloatArray(vector));
        } finally { if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle(); }
    }

    @WorkerThread public List<Mbf512Candidate> getMbf512Candidates() {
        registrationLock.lock();
        try {
            List<Mbf512Candidate> candidates = new ArrayList<>();
            for (StudentEntity s : database.studentDao().getStudentsWith512Embedding()) {
                float[] vector = s == null ? null : getEmbedding512(s.studentId);
                if (Mbf512SimilarityCalculator.isValidEmbedding(vector)) {
                    candidates.add(new Mbf512Candidate(s.studentId, s.fullName, vector));
                }
            }
            return candidates;
        } finally { registrationLock.unlock(); }
    }

    /** A student face must not belong to another student or to any lecturer. */
    @WorkerThread public DuplicateCheckResult checkDuplicateFaceMbf512(float[] embedding512, String excludeId) {
        registrationLock.lock();
        try {
            DuplicateCheckResult student =
                    Mbf512FaceMatcher.findBestMatch(embedding512, getMbf512Candidates(), excludeId);
            if (student.isDuplicate()) return student;
            List<Mbf512Candidate> lecturers = new ArrayList<>();
            // A legacy 192D vector is skipped by the matcher: it cannot be compared with MBF 512D.
            for (FaceEmbeddingEntity face : getEmbeddings("admins")) {
                lecturers.add(new Mbf512Candidate(face.getEntityId(), face.getFullName(),
                        FaceEmbeddingConverter.toFloatArray(face.getEmbeddingBlob())));
            }
            // excludeId is a student ID, so it never excludes a lecturer.
            DuplicateCheckResult lecturer = Mbf512FaceMatcher.findBestMatch(embedding512, lecturers, null);
            return lecturer.isDuplicate() ? DuplicateCheckResult.lecturerDuplicate(lecturer.getMatchedEntityId(),
                    lecturer.getMatchedName(), lecturer.getSimilarity()) : student;
        } finally { registrationLock.unlock(); }
    }

    @WorkerThread public float[] getEmbedding512(String id) {
        StudentEntity student = students.getById(id);
        if (student != null && student.embedding512SourceSha != null
                && !student.embedding512SourceSha.equals(photoSha(student.photoPath))) return null;
        return student == null || student.deletedAt != null ? null : student.embedding512;
    }

    private String[] r50Owner(String id, String type) {
        validateType(type);
        String table = "students".equals(type) ? "students WHERE student_id=? AND deleted_at IS NULL"
                : "admin WHERE admin_id=?";
        try (Cursor row = database.getOpenHelper().getReadableDatabase().query(
                "SELECT full_name,photo_path FROM " + table, new Object[]{id})) {
            return row.moveToFirst() ? new String[]{row.getString(0), row.getString(1)} : null;
        }
    }

    private static String photoSha(String path) {
        if (path == null) return null;
        File file = new File(path);
        if (!file.isFile() || file.length() <= 0 || file.length() > 5L * 1024 * 1024) return null;
        try { return R50EmbeddingHelper.sha256(file); }
        catch (java.io.IOException failure) { return null; }
    }

    /** Photo/hash validation makes stale rows inert after any local, restore or sync photo change. */
    @WorkerThread public float[] getEmbeddingR50(String id, String type) {
        registrationLock.lock();
        try {
            String[] owner = r50Owner(id, type);
            String source = owner == null ? null : photoSha(owner[1]);
            if (source == null) return null;
            try (Cursor row = database.getOpenHelper().getReadableDatabase().query(
                    "SELECT embedding_blob,model_key,model_sha256,source_sha256 FROM face_embeddings_r50 "
                            + "WHERE entity_id=? AND user_type=?", new Object[]{id, type})) {
                if (!row.moveToFirst() || !FaceModelConfig.MODEL_R50.equals(row.getString(1))
                        || !FaceModelIdentity.R50_SHA256.equals(row.getString(2)) || !source.equals(row.getString(3))) return null;
                try { return FaceVector.fromBytes(FaceModelConfig.MODEL_R50, row.getBlob(0)).copy(); }
                catch (IllegalArgumentException invalid) { return null; }
            }
        } finally { registrationLock.unlock(); }
    }

    private void storeR50(String id, String type, FaceVector vector) {
        if (vector == null || !FaceModelConfig.MODEL_R50.equals(vector.model))
            throw new IllegalArgumentException("R50 identity required");
        String[] owner = r50Owner(id, type);
        String sha = owner == null ? null : photoSha(owner[1]);
        if (sha == null) throw new IllegalArgumentException("Ảnh nguồn R50 không hợp lệ");
        ContentValues values = new ContentValues();
        values.put("entity_id", id); values.put("user_type", type); values.put("full_name", owner[0]);
        values.put("photo_path", owner[1]); values.put("source_sha256", sha);
        values.put("model_key", vector.model); values.put("model_sha256", FaceModelIdentity.R50_SHA256);
        values.put("embedding_blob", vector.normalized().toBytes()); values.put("updated_at", System.currentTimeMillis());
        if (database.getOpenHelper().getWritableDatabase().insert("face_embeddings_r50", SQLiteDatabase.CONFLICT_REPLACE, values) < 0)
            throw new IllegalStateException("Không thể lưu R50");
    }

    @WorkerThread public void saveFaceEmbeddingR50(String id, String type, FaceVector vector) {
        if (vector == null || !FaceModelConfig.MODEL_R50.equals(vector.model))
            throw new IllegalArgumentException("R50 identity required");
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try { database.runInTransaction(() -> {
                com.iritech.irissample.AccessPolicy.requireFaceWrite(context,
                        database.getOpenHelper().getWritableDatabase(), id, type);
                DuplicateCheckResult duplicate = checkDuplicateFaceR50(vector.copy(), type, id);
                if (duplicate.isDuplicate()) throw new IllegalArgumentException(duplicate.getMessage());
                storeR50(id, type, vector);
                auditFace(id, type, false);
            }); } finally { registrationLock.unlock(); }
        }
    }

    /** Atomic student/password/enrollment/R50 commit, with old-photo cleanup only after commit. */
    @WorkerThread public DuplicateCheckResult saveStudentWithR50(StudentEntity student, String subject,
            boolean edit, boolean newPhoto, FaceVector vector) {
        if (vector != null && !FaceModelConfig.MODEL_R50.equals(vector.model))
            throw new IllegalArgumentException("R50 identity required");
        if (newPhoto && vector == null) throw new IllegalArgumentException("Thiếu vector R50");
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try {
                StudentEntity old = students.getById(student.studentId);
                String oldPhoto = old == null ? null : old.photoPath;
                String oldMbfSha = old == null ? null : photoSha(old.photoPath);
                DuplicateCheckResult result = database.runInTransaction(() -> {
                    com.iritech.irissample.AccessPolicy.requireStudentWrite(context,
                            database.getOpenHelper().getWritableDatabase(), student.studentId, subject, false);
                    if (vector != null) {
                        float[] previous = getEmbeddingR50(student.studentId, "students");
                        if (previous != null && !FaceModelConfig.matches(previous, vector.copy()))
                            throw new IllegalArgumentException("Khuôn mặt không khớp với sinh viên hiện tại");
                        if (previous == null && old != null && old.embedding512 != null)
                            throw new IllegalArgumentException("Ảnh tham chiếu cũ chưa tạo được R50. Cần đăng ký lại khuôn mặt.");
                        DuplicateCheckResult duplicate = checkDuplicateFaceR50(vector.copy(), "students", student.studentId);
                        if (duplicate.isDuplicate()) return duplicate;
                    }
                    DuplicateCheckResult legacy = saveStudentInternal(student, subject, edit, newPhoto, true, true);
                    if (legacy.isDuplicate()) return legacy;
                    // Retain the old MBF bytes with their old source identity. They cannot match the new photo.
                    if (newPhoto && old != null && old.embedding512 != null)
                        database.studentDao().updateEmbedding512WithSource(student.studentId,
                                Mbf512EmbeddingConverter.fromMbf512(old.embedding512),
                                old.embedding512SourceSha != null ? old.embedding512SourceSha : oldMbfSha);
                    if (vector != null) { storeR50(student.studentId, "students", vector); auditFace(student.studentId, "students", false); }
                    return DuplicateCheckResult.noDuplicate();
                });
                if (!result.isDuplicate()) deleteUnreferencedPhoto(oldPhoto);
                return result;
            } finally { registrationLock.unlock(); }
        }
    }

    @WorkerThread public List<R50Candidate> getR50Candidates(String type) {
        if (type != null) validateType(type);
        registrationLock.lock();
        try {
            List<R50Candidate> result = new ArrayList<>();
            try (Cursor rows = database.getOpenHelper().getReadableDatabase().query(
                    "SELECT entity_id,user_type FROM face_embeddings_r50" + (type == null ? "" : " WHERE user_type=?"),
                    type == null ? new Object[0] : new Object[]{type})) {
                while (rows.moveToNext()) {
                    String id = rows.getString(0), ownerType = rows.getString(1);
                    float[] value = getEmbeddingR50(id, ownerType);
                    String[] owner = r50Owner(id, ownerType);
                    if (value != null && owner != null)
                        result.add(new R50Candidate(id, ownerType, owner[0], new FaceVector(FaceModelConfig.MODEL_R50, value)));
                }
            }
            return result;
        } finally { registrationLock.unlock(); }
    }

    @WorkerThread public DuplicateCheckResult checkDuplicateFaceR50(float[] embedding, String type, String excludeId) {
        validateType(type);
        FaceVector query = new FaceVector(FaceModelConfig.MODEL_R50, embedding);
        registrationLock.lock();
        try {
            R50Candidate best = null; double score = -1;
            for (R50Candidate candidate : getR50Candidates(null)) {
                if (candidate.userType.equals(type) && candidate.entityId.equals(excludeId)) continue;
                double similarity = query.cosine(candidate.vector);
                if (similarity >= FaceModelConfig.MATCH_THRESHOLD && similarity > score) { best = candidate; score = similarity; }
            }
            if (best == null) return DuplicateCheckResult.noDuplicate();
            if (!best.userType.equals(type)) return "admins".equals(best.userType)
                    ? DuplicateCheckResult.lecturerDuplicate(best.entityId, best.fullName, score)
                    : DuplicateCheckResult.studentDuplicate(best.entityId, best.fullName, score);
            return DuplicateCheckResult.duplicate(best.entityId, best.fullName, score);
        } finally { registrationLock.unlock(); }
    }

    /** Derive one owner's reference on a worker; never convert, relabel or pad an old vector. */
    @WorkerThread public float[] ensureR50Embedding(String id, String type, Face512EmbeddingExtractor extractor) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper())
            throw new IllegalStateException("R50 re-indexing requires a worker");
        float[] existing = getEmbeddingR50(id, type);
        if (existing != null) return existing;
        String[] owner = r50Owner(id, type);
        String sha = owner == null ? null : photoSha(owner[1]);
        if (sha == null) return null;
        try {
            float[] vector = R50FaceIndexer.extract(context, new File(owner[1]), extractor);
            synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
                registrationLock.lock();
                try { return database.runInTransaction(() -> {
                    String[] current = r50Owner(id, type);
                    if (current == null || !sha.equals(photoSha(current[1]))) return null;
                    storeR50(id, type, new FaceVector(FaceModelConfig.MODEL_R50, vector));
                    return vector;
                }); } finally { registrationLock.unlock(); }
            }
        } catch (Exception failure) {
            Log.w(TAG, "Reference image cannot be indexed with R50");
            return null;
        }
    }

    /** Registration callers invoke this on their worker before checking R50 duplicates. */
    @WorkerThread public void syncR50LegacyDataIfRequired(Face512EmbeddingExtractor extractor) {
        if (extractor == null || !FaceModelConfig.MODEL_R50.equals(extractor.getModelKey()))
            throw new IllegalArgumentException("R50 extractor required");
        List<String[]> owners = new ArrayList<>();
        try (Cursor rows = database.getOpenHelper().getReadableDatabase().query(
                "SELECT student_id,'students' FROM students WHERE deleted_at IS NULL UNION ALL SELECT admin_id,'admins' FROM admin")) {
            while (rows.moveToNext()) owners.add(new String[]{rows.getString(0), rows.getString(1)});
        }
        for (String[] owner : owners) {
            if (Thread.currentThread().isInterrupted()) return;
            ensureR50Embedding(owner[0], owner[1], extractor);
        }
    }

    @WorkerThread public boolean saveFaceEmbedding512(String id, float[] embedding512) {
        if (!Mbf512SimilarityCalculator.isValidEmbedding(embedding512)) {
            throw new IllegalArgumentException("Invalid 512D embedding");
        }
        return saveFaceEmbedding(id, "students", null, null, embedding512);
    }

    @WorkerThread public void syncMbf512LegacyDataIfRequired(com.iritech.irissample.face.Mbf512EmbeddingHelper helper512) {
        synchronized (com.iritech.irissample.DatabaseWriteLock.class) {
            registrationLock.lock();
            try {
                if (helper512 == null) return;
                for (StudentEntity student : database.studentDao().getAll()) {
                    if (!Mbf512SimilarityCalculator.isValidEmbedding(student.embedding512)) {
                        indexMbf512LegacyPhoto(student.studentId, student.photoPath, helper512);
                    }
                }
            } finally { registrationLock.unlock(); }
        }
    }

    private void indexMbf512LegacyPhoto(String id, String recordedPath, com.iritech.irissample.face.Mbf512EmbeddingHelper helper512) {
        File file = recordedPath == null ? null : new File(recordedPath);
        if (file == null || !file.isFile()) {
            File root = context.getExternalFilesDir(null);
            if (root == null) root = context.getFilesDir();
            file = new File(new File(root, "students"), "avatar_" + id + ".jpg");
            if (!file.isFile()) file = new File(new File(root, "students"), "face_" + id + ".jpg");
        }
        if (!file.isFile()) return;
        Bitmap bitmap = null;
        Bitmap scaled = null;
        try {
            bitmap = BitmapFactory.decodeFile(file.getPath());
            if (bitmap == null) return;
            scaled = Bitmap.createScaledBitmap(bitmap, 112, 112, true);
            float[] vector = helper512.getFaceEmbedding(scaled);
            if (Mbf512SimilarityCalculator.isValidEmbedding(vector)) {
                saveFaceEmbedding512(id, vector);
            }
        } catch (Exception e) {
            Log.w(TAG, "Could not index MBF512 embedding for legacy photo: " + id, e);
        } finally {
            if (scaled != null && !scaled.isRecycled()) scaled.recycle();
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
    }
}
