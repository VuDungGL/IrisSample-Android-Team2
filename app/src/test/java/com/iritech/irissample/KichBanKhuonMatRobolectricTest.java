package com.iritech.irissample;

import android.content.Context;
import com.iritech.irissample.database.face.DuplicateCheckResult;
import com.iritech.irissample.database.face.FaceDatabase;
import com.iritech.irissample.database.face.FaceRepository;
import com.iritech.irissample.face.FaceModelConfig;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Kịch bản khuôn mặt. Vector là dữ liệu giả, không đo độ chính xác nhận diện. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class KichBanKhuonMatRobolectricTest {
    private static final String EMAIL = "legacy.face@example.test";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Context context;

    @Before public void setUp() {
        context = RuntimeEnvironment.getApplication();
        reset();
        assertTrue(DatabaseHelper.getInstance(context).insertSuperAdmin(EMAIL, "test-only-password",
                "Legacy", "", "", "", null, ""));
        AccessPolicy.signIn(EMAIL);
        FaceModelConfig.setActiveModel(context, FaceModelConfig.MODEL_R50);
    }

    @After public void tearDown() { worker.shutdownNow(); AccessPolicy.signOut(); reset(); }

    private void reset() {
        FaceDatabase.closeInstance(); DatabaseHelper.resetInstance();
        RuntimeEnvironment.getApplication().deleteDatabase("attendance.db");
    }

    private <T> T onWorker(Callable<T> work) throws Exception {
        try { return worker.submit(work).get(); }
        catch (ExecutionException e) { throw (Exception) e.getCause(); }
    }

    private static float[] vector(int size, int axis) { float[] v = new float[size]; v[axis] = 1f; return v; }

    /** Người dùng phải biết ảnh sai ở đâu để chọn lại, thay vì "Vui lòng thử lại". */
    @Test public void photoProblemsTheUserCanFixAreShown() {
        for (String message : new String[]{"Hãy chọn ảnh chỉ có một khuôn mặt",
                "Mã sinh viên đã tồn tại trong hệ thống"})
            assertEquals(message, UserErrorMessages.from(new IllegalArgumentException(message), "fallback"));
    }

    /** Chỉ có mẫu 192D: thiếu vector đối chiếu hoặc khác người thì từ chối, đúng người thì được nâng cấp. */
    @Test public void lecturerWithOnlyAnOld192FaceMustMatchItBeforeUpgrading() throws Exception {
        String id = DatabaseHelper.getInstance(context).getAdminIdByEmail(EMAIL);
        FaceRepository repo = FaceRepository.getInstance(context);
        assertTrue(onWorker(() -> repo.saveFaceEmbedding(id, "admins", "Legacy", null, vector(192, 0))));
        assertEquals(192, onWorker(() -> repo.getAdminReference(id)).length);
        for (float[] wrong : new float[][]{null, vector(192, 5)}) {
            assertThrows(IllegalArgumentException.class, () -> onWorker(() -> update(repo, vector(512, 7), wrong)));
            assertNull(onWorker(() -> repo.getEmbeddingR50(id, "admins")));
        }
        assertFalse(onWorker(() -> update(repo, vector(512, 7), vector(192, 0))).isDuplicate());
        assertEquals(512, onWorker(() -> repo.getAdminReference(id)).length);
    }

    private static DuplicateCheckResult update(FaceRepository repo, float[] face, float[] legacy) {
        return repo.updateAdminActive(EMAIL, EMAIL, null, "Legacy", "", "", "", null, "", face, legacy);
    }

    @Test public void studentWithoutAFaceIsToldToEnrolAgain() {
        assertEquals(FaceCaptureActivity.MISSING_STUDENT_FACE, FaceCaptureActivity.initializationMessage(
                new IllegalStateException(FaceCaptureActivity.MISSING_STUDENT_FACE)));
        assertEquals("Không thể xử lý khuôn mặt. Vui lòng thử lại.",
                FaceCaptureActivity.initializationMessage(new IllegalStateException("khác")));
    }
}
