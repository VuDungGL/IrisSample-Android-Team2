package com.iritech.irissample.benchmark;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PointF;
import android.graphics.Rect;
import android.util.Log;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.*;
import com.iritech.irissample.FaceMatchHelper;
import com.iritech.irissample.face.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AccuracyBenchmarkTest {
    private static final String TAG = "AI_ACCURACY";
    private static final int PEOPLE = 5, PHOTOS = 5;

    @Test public void accuracy192() throws Exception { runAccuracy(192, 0.75); }
    @Test public void accuracy512() throws Exception { runAccuracy(512, 0.40); }

    private void runAccuracy(int dim, double threshold) throws Exception {
        Context test = InstrumentationRegistry.getInstrumentation().getContext();
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        float[][][] vectors = new float[PEOPLE][PHOTOS][];
        FaceDetector detector = FaceDetection.getClient(new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL).build());
        FaceMatchHelper h192 = null;
        Mbf512EmbeddingHelper h512 = null;
        try {
            if (dim == 192) {
                h192 = new FaceMatchHelper(app);
                assertTrue("192D model not ready", h192.isReady());
            } else {
                h512 = new Mbf512EmbeddingHelper(app);
            }
            for (int p = 0; p < PEOPLE; p++) {
                for (int n = 0; n < PHOTOS; n++) {
                    String name = String.format(Locale.US, "person%02d_%02d.jpg", p+1, n+1);
                    Log.i(TAG, "PROCESSING_" + dim + ",file=" + name);
                    Bitmap original;
                    try (InputStream in = test.getAssets().open("benchmark/faces/" + name)) {
                        original = BitmapFactory.decodeStream(in);
                    }
                    assertNotNull(name, original);
                    Bitmap prepared = null;
                    try {
                        List<Face> faces = Tasks.await(detector.process(InputImage.fromBitmap(original, 0)), 30, TimeUnit.SECONDS);
                        assertEquals(name + ": expected one face", 1, faces.size());
                        Face face = faces.get(0);
                        if (dim == 512) {
                            List<PointF> points = FaceAlignmentHelper.extractLandmarks(face);
                            assertNotNull(name + ": missing landmarks", points);
                            prepared = FaceAlignmentHelper.align(original, points);
                        } else {
                            Rect r = new Rect(face.getBoundingBox());
                            assertTrue(name + ": invalid crop", r.intersect(0, 0, original.getWidth(), original.getHeight()));
                            prepared = Bitmap.createBitmap(original, r.left, r.top, r.width(), r.height());
                        }
                        assertNotNull(name, prepared);
                        float[] v = dim == 192 ? h192.getFaceEmbedding(prepared) : h512.getFaceEmbedding(prepared);
                        assertNotNull(name + ": null embedding", v);
                        assertEquals(name, dim, v.length);
                        double norm = 0;
                        for (float x : v) {
                            assertFalse(name + ": invalid embedding", Float.isNaN(x) || Float.isInfinite(x));
                            norm += (double)x*x;
                        }
                        assertTrue(name + ": zero embedding", norm > 0);
                        vectors[p][n] = v.clone();
                        Log.i(TAG, "EXTRACT_OK_" + dim + ",file=" + name);
                    } finally {
                        if (prepared != null && prepared != original && !prepared.isRecycled()) prepared.recycle();
                        if (!original.isRecycled()) original.recycle();
                    }
                }
            }
        } finally {
            try { if (h192 != null) h192.close(); }
            finally { try { if (h512 != null) h512.close(); } finally { detector.close(); } }
        }
        evaluate(vectors, dim, threshold);
    }

    private void evaluate(float[][][] vectors, int dim, double threshold) {
        int tp=0, tn=0, fp=0, fn=0, correct=0, wrong=0, rejected=0;
        for (int p=0; p<PEOPLE; p++) {
            for (int n=1; n<PHOTOS; n++) {
                double best = Double.NEGATIVE_INFINITY;
                int bestPerson = -1;
                for (int g=0; g<PEOPLE; g++) {
                    double score = VectorBenchmarkTest.cosine(vectors[p][n], vectors[g][0]);
                    assertFalse("Invalid similarity", Double.isNaN(score) || Double.isInfinite(score));
                    boolean same = p==g, match = score>=threshold;
                    if (same) { if (match) tp++; else fn++; }
                    else { if (match) fp++; else tn++; }
                    Log.i(TAG, String.format(Locale.US,
                            "PAIR_%d,query=person%02d_%02d,gallery=person%02d_01,same=%b,similarity=%.6f,match=%b",
                            dim,p+1,n+1,g+1,same,score,match));
                    if (score>best) { best=score; bestPerson=g; }
                }
                String result;
                if (best<threshold) { rejected++; result="REJECTED"; }
                else if (bestPerson==p) { correct++; result="CORRECT"; }
                else { wrong++; result="WRONG"; }
                Log.i(TAG, String.format(Locale.US,
                        "RECOGNITION_%d,query=person%02d_%02d,best_person=%02d,similarity=%.6f,result=%s",
                        dim,p+1,n+1,bestPerson+1,best,result));
            }
        }
        assertEquals(20,tp+fn);
        assertEquals(80,tn+fp);
        assertEquals(20,correct+wrong+rejected);
        Log.i(TAG,String.format(Locale.US,
                "ACCURACY_%d,threshold=%.2f,TP=%d,TN=%d,FP=%d,FN=%d,FAR_pct=%.2f,FRR_pct=%.2f,accuracy_1_1_pct=%.2f,correct_1_N=%d,wrong_1_N=%d,rejected_1_N=%d,accuracy_1_N_pct=%.2f",
                dim,threshold,tp,tn,fp,fn,100.0*fp/(fp+tn),100.0*fn/(fn+tp),100.0*(tp+tn)/(tp+tn+fp+fn),correct,wrong,rejected,100.0*correct/(correct+wrong+rejected)));
    }
}
