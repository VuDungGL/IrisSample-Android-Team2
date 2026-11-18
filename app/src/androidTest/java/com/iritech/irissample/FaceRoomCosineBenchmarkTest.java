package com.iritech.irissample;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.face.DuplicateCheckResult;
import com.iritech.irissample.database.face.FaceDatabase;
import com.iritech.irissample.database.face.FaceEmbeddingEntity;
import com.iritech.irissample.database.face.FaceMatcher;
import com.iritech.irissample.database.face.FaceSimilarityCalculator;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Measures Room read time and the real FaceMatcher path for 30/50/100 synthetic
 * student embeddings. Synthetic vectors are for performance testing only,
 * not for measuring face-recognition accuracy.
 */
@RunWith(AndroidJUnit4.class)
public class FaceRoomCosineBenchmarkTest {
    private static final String TAG = "ROOM_COSINE_BENCH";
    private static final String DATABASE_NAME = "face_room_cosine_benchmark.db";
    private static final int VECTOR_COUNT = 100;
    private static final int WARMUP_ITERATIONS = 20;
    private static final int MEASURED_ITERATIONS = 100;
    private static final int SESSIONS = 3;
    private static final double NS_PER_MS = 1_000_000.0;

    private Context context;
    private FaceDatabase database;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(DATABASE_NAME);

        database = Room.databaseBuilder(
                context,
                FaceDatabase.class,
                DATABASE_NAME
        ).allowMainThreadQueries().build();

        Log.i(TAG, String.format(Locale.US,
                "device=%s,android=%s,sdk=%d,cores=%d",
                Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT,
                Runtime.getRuntime().availableProcessors()));

        seedSyntheticStudents();
    }

    @After
    public void tearDown() {
        if (database != null) {
            database.close();
            database = null;
        }
        if (context != null) {
            context.deleteDatabase(DATABASE_NAME);
        }
    }

    @Test
    public void benchmarkRoomAndCosineFor30_50_100Students() {
        int[] counts = {1, 5, 10, 30, 50, 100};
        Random queryRandom = new Random(90001L);
        float[] queryVector = createNormalizedVector(queryRandom);

        assertTrue(FaceSimilarityCalculator.isValidEmbedding(queryVector));

        for (int count : counts) {
            // Warm-up is not included in measured samples.
            for (int i = 0; i < WARMUP_ITERATIONS; i++) {
                runOneSample(count, queryVector, null);
            }

            int totalSamples = SESSIONS * MEASURED_ITERATIONS;
            long[] readTimes = new long[totalSamples];
            long[] matchTimes = new long[totalSamples];
            long[] totalTimes = new long[totalSamples];

            int sampleIndex = 0;
            for (int session = 1; session <= SESSIONS; session++) {
                for (int i = 0; i < MEASURED_ITERATIONS; i++) {
                    long[] sample = new long[3];
                    runOneSample(count, queryVector, sample);
                    readTimes[sampleIndex] = sample[0];
                    matchTimes[sampleIndex] = sample[1];
                    totalTimes[sampleIndex] = sample[2];
                    sampleIndex++;
                }
            }

            logStats(count, "room_read", readTimes);
            logStats(count, "matcher_decode_plus_cosine", matchTimes);
            logStats(count, "read_plus_match_total", totalTimes);
        }
    }

    private void seedSyntheticStudents() {
        Random random = new Random(20261118L);

        database.runInTransaction(() -> {
            for (int i = 1; i <= VECTOR_COUNT; i++) {
                String id = String.format(Locale.US, "BENCH%03d", i);
                float[] embedding = createNormalizedVector(random);

                StudentEntity student = new StudentEntity(
                        id,
                        "Benchmark Student " + i,
                        "bench" + i + "@example.test",
                        String.format(Locale.US, "090000%04d", i),
                        null,
                        null,
                        embedding
                );
                database.studentDao().insert(student);
            }
        });

        int count = database.studentDao().getFaceEmbeddings(VECTOR_COUNT).size();
        assertEquals(VECTOR_COUNT, count);
        Log.i(TAG, "seeded_synthetic_students=" + count
                + ",vector_dimension=" + FaceSimilarityCalculator.VECTOR_DIMENSION);
    }

    /**
     * sample[0] = Room query duration
     * sample[1] = FaceMatcher duration (BLOB decode + cosine comparisons)
     * sample[2] = end-to-end duration (Room query + FaceMatcher)
     */
    private void runOneSample(
            int count,
            float[] queryVector,
            long[] sample
    ) {
        long totalStart = System.nanoTime();

        long readStart = System.nanoTime();
        List<FaceEmbeddingEntity> candidates =
                database.studentDao().getFaceEmbeddings(count);
        long readEnd = System.nanoTime();

        if (candidates.size() != count) {
            throw new AssertionError("Expected " + count
                    + " embeddings, got " + candidates.size());
        }

        DuplicateCheckResult result =
                FaceMatcher.findBestMatch(queryVector, candidates, "students", null);
        long matchEnd = System.nanoTime();

        assertNotNull(result);

        if (sample != null) {
            sample[0] = readEnd - readStart;
            sample[1] = matchEnd - readEnd;
            sample[2] = matchEnd - totalStart;
        }
    }

    private static float[] createNormalizedVector(Random random) {
        float[] vector = new float[FaceSimilarityCalculator.VECTOR_DIMENSION];
        double normSquared = 0.0;

        for (int i = 0; i < vector.length; i++) {
            vector[i] = (random.nextFloat() * 2.0f) - 1.0f;
            normSquared += (double) vector[i] * vector[i];
        }

        float norm = (float) Math.sqrt(normSquared);
        for (int i = 0; i < vector.length; i++) {
            vector[i] /= norm;
        }
        return vector;
    }

    private static void logStats(int count, String phase, long[] values) {
        long[] sorted = values.clone();
        Arrays.sort(sorted);

        double sum = 0.0;
        for (long value : values) {
            sum += value;
        }

        double meanMs = sum / values.length / NS_PER_MS;
        double p50Ms = sorted[values.length / 2] / NS_PER_MS;
        double p95Ms = sorted[(int) Math.ceil(values.length * 0.95) - 1]
                / NS_PER_MS;
        double minMs = sorted[0] / NS_PER_MS;
        double maxMs = sorted[sorted.length - 1] / NS_PER_MS;

        Log.i(TAG, String.format(Locale.US,
                "students=%d,phase=%s,sessions=%d,iterations_per_session=%d,"
                        + "mean_ms=%.4f,p50_ms=%.4f,p95_ms=%.4f,min_ms=%.4f,max_ms=%.4f",
                count, phase, SESSIONS, MEASURED_ITERATIONS,
                meanMs, p50Ms, p95Ms, minMs, maxMs));
    }
}
