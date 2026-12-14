package com.iritech.irissample.benchmark;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PointF;
import android.util.Log;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.iritech.irissample.AntiSpoofHelper;
import com.iritech.irissample.FaceMatchHelper;
import com.iritech.irissample.database.StudentDao;
import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.face.FaceDatabase;
import com.iritech.irissample.database.face.FaceSimilarityCalculator;
import com.iritech.irissample.database.face.Mbf512SimilarityCalculator;
import com.iritech.irissample.face.FaceAlignmentHelper;
import com.iritech.irissample.face.Mbf512EmbeddingHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Kịch bản 9 (Đã bổ sung song song 192D & 512D): Benchmark End-to-End Latency cho toàn bộ chuỗi thực tế:
 * Face Detection (ML Kit) -> Liveness (AntiSpoofHelper) -> Alignment -> Embedding (192D / 512D) -> Room DB Search 1-N.
 * Quy mô N = 1, 5, 10, 30, 50, 100 sinh viên.
 */
@RunWith(AndroidJUnit4.class)
public class EndToEndBenchmarkTest {
    private static final String TAG = "AI_BENCHMARK";
    private static final int[] N_SIZES = {1, 5, 10, 30, 50, 100};
    private static final long SEED = 42L;

    private Context context;
    private FaceDatabase roomDb;
    private StudentDao studentDao;
    private FaceDetector detector;
    private AntiSpoofHelper antiSpoofHelper;
    private FaceMatchHelper model192;
    private Mbf512EmbeddingHelper model512;
    private Bitmap testBitmapFace;

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();

        roomDb = Room.inMemoryDatabaseBuilder(context, FaceDatabase.class)
                .allowMainThreadQueries()
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                .build();
        studentDao = roomDb.studentDao();

        detector = FaceDetection.getClient(new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .build());

        antiSpoofHelper = new AntiSpoofHelper(context);
        model192 = new FaceMatchHelper(context);
        model512 = new Mbf512EmbeddingHelper(context);

        testBitmapFace = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888);
        testBitmapFace.eraseColor(Color.rgb(200, 180, 160));
    }

    @After
    public void tearDown() {
        if (roomDb != null) roomDb.close();
        if (detector != null) detector.close();
        if (antiSpoofHelper != null) antiSpoofHelper.close();
        if (model192 != null) model192.close();
        if (model512 != null) {
            try { model512.close(); } catch (Exception ignored) {}
        }
        if (testBitmapFace != null && !testBitmapFace.isRecycled()) {
            testBitmapFace.recycle();
        }
    }

    @Test
    public void endToEndPipeline192() throws Exception {
        Log.i(TAG, "=== BẮT ĐẦU BENCHMARK END-TO-END PIPELINE (MOBILEFACENET 192D) ===");
        runPipelineForModel(192);
    }

    @Test
    public void endToEndPipeline512() throws Exception {
        Log.i(TAG, "=== BẮT ĐẦU BENCHMARK END-TO-END PIPELINE (MBF512 512D) ===");
        runPipelineForModel(512);
    }

    private void runPipelineForModel(int dim) throws Exception {
        Random random = new Random(SEED);

        for (int N : N_SIZES) {
            populateDatabase(N, dim, random);

            // Warm-up 20 lượt
            for (int i = 0; i < 20; i++) {
                runFullPipeline(dim);
            }

            // Đo 3 sessions x 100 samples
            double[] timesMs = new double[300];
            for (int session = 0; session < 3; session++) {
                for (int sample = 0; sample < 100; sample++) {
                    long startNs = System.nanoTime();
                    double maxSim = runFullPipeline(dim);
                    long elapsedNs = System.nanoTime() - startNs;
                    timesMs[session * 100 + sample] = elapsedNs / 1_000_000.0;
                    assertTrue(maxSim >= -1.0 && maxSim <= 1.0);
                }
                BenchmarkUtils.report("END_TO_END_" + dim + "_N_" + N + "_session_" + (session + 1),
                        Arrays.copyOfRange(timesMs, session * 100, session * 100 + 100));
            }
            BenchmarkUtils.report("END_TO_END_" + dim + "_N_" + N, timesMs);
        }
    }

    private double runFullPipeline(int dim) throws Exception {
        // 1. Face Detection (ML Kit)
        List<Face> faces = Tasks.await(detector.process(InputImage.fromBitmap(testBitmapFace, 0)));
        List<PointF> landmarks = null;
        Bitmap aligned;
        if (faces != null && !faces.isEmpty()) {
            Face face = faces.get(0);
            landmarks = FaceAlignmentHelper.extractLandmarks(face);
        }

        if (landmarks != null) {
            aligned = FaceAlignmentHelper.align(testBitmapFace, landmarks);
        } else {
            aligned = Bitmap.createScaledBitmap(testBitmapFace, 112, 112, true);
        }

        try {
            // 2. Liveness Check (AntiSpoofHelper)
            AntiSpoofHelper.AntiSpoofResult livenessResult = antiSpoofHelper.classifyFace(aligned);
            assertNotNull(livenessResult);

            // 3. Trích xuất Embedding (192D hoặc 512D)
            float[] queryVector;
            if (dim == 192) {
                queryVector = model192.getFaceEmbedding(aligned);
                assertNotNull(queryVector);
                assertTrue(FaceSimilarityCalculator.isValidEmbedding(queryVector));
            } else {
                queryVector = model512.getFaceEmbedding(aligned);
                assertNotNull(queryVector);
                assertTrue(Mbf512SimilarityCalculator.isValidEmbedding(queryVector));
            }

            // 4. Room DB Cosine Similarity Search 1-N
            List<StudentEntity> students = studentDao.getAll();
            double maxSim = -1.0;
            for (StudentEntity student : students) {
                float[] candidateVec = (dim == 192) ? student.embedding : student.embedding512;
                if (candidateVec != null) {
                    double sim = (dim == 192) ?
                            FaceSimilarityCalculator.calculateCosineSimilarity(queryVector, candidateVec) :
                            Mbf512SimilarityCalculator.calculateCosineSimilarity(queryVector, candidateVec);
                    if (sim > maxSim) {
                        maxSim = sim;
                    }
                }
            }
            return maxSim;
        } finally {
            if (aligned != null && aligned != testBitmapFace && !aligned.isRecycled()) {
                aligned.recycle();
            }
        }
    }

    private void populateDatabase(int N, int dim, Random random) {
        roomDb.clearAllTables();
        for (int i = 0; i < N; i++) {
            float[] vec = BenchmarkUtils.createVector(dim, random);
            studentDao.insert(new StudentEntity(
                    String.format(Locale.US, "SV%03d", i),
                    "Student " + i,
                    null, null, null, null,
                    dim == 192 ? vec : null,
                    dim == 512 ? vec : null
            ));
        }
    }
}
