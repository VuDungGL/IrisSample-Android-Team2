package com.iritech.irissample.benchmark;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PointF;
import android.graphics.Rect;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.iritech.irissample.FaceMatchHelper;
import com.iritech.irissample.face.FaceAlignmentHelper;
import com.iritech.irissample.face.Mbf512EmbeddingHelper;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@RunWith(AndroidJUnit4.class)
public class EmbeddingBenchmarkTest {
    static volatile float[] sink;

    @Test
    public void embedding192() throws Exception {
        run(192);
    }

    @Test
    public void embedding512() throws Exception {
        run(512);
    }

    void run(int d) throws Exception {
        Context test = InstrumentationRegistry.getInstrumentation().getContext(), app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        List<Bitmap> images = new ArrayList<>();
        FaceDetector detector = FaceDetection.getClient(new FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE).setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL).build());
        try {
            String[] files = test.getAssets().list("benchmark/faces");
            assertNotNull(files);
            Arrays.sort(files);
            for (String f : files) {
                if (!f.toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png)$")) continue;
                Bitmap original;
                try (InputStream in = test.getAssets().open("benchmark/faces/" + f)) {
                    original = BitmapFactory.decodeStream(in);
                }
                assertNotNull(original);
                try {
                    List<Face> faces = Tasks.await(detector.process(InputImage.fromBitmap(original, 0)), 10, TimeUnit.SECONDS);
                    assertEquals(f, 1, faces.size());
                    Face face = faces.get(0);
                    if (d == 512) {
                        List<PointF> points = FaceAlignmentHelper.extractLandmarks(face);
                        assertNotNull(f, points);
                        images.add(FaceAlignmentHelper.align(original, points));
                    } else {
                        Rect r = new Rect(face.getBoundingBox());
                        assertTrue(r.intersect(0, 0, original.getWidth(), original.getHeight()));
                        Bitmap crop = Bitmap.createBitmap(original, r.left, r.top, r.width(), r.height());
                        images.add(crop.copy(Bitmap.Config.ARGB_8888, false));
                        if (crop != original) crop.recycle();
                    }
                } finally {
                    original.recycle();
                }
            }
            assertFalse("Add images to androidTest/assets/benchmark/faces", images.isEmpty());
            int[] i = {0};
            if (d == 192) {
                FaceMatchHelper h = new FaceMatchHelper(app);
                try {
                    assertTrue(h.isReady());
                    BenchmarkUtils.measure("EMBEDDING_192", () -> {
                        sink = h.getFaceEmbedding(images.get(i[0]++ % images.size()));
                        assertNotNull(sink);
                        assertEquals(192, sink.length);
                    });
                } finally {
                    h.close();
                }
            } else {
                try (Mbf512EmbeddingHelper h = new Mbf512EmbeddingHelper(app)) {
                    BenchmarkUtils.measure("EMBEDDING_512", () -> {
                        sink = h.getFaceEmbedding(images.get(i[0]++ % images.size()));
                        assertNotNull(sink);
                        assertEquals(512, sink.length);
                    });
                }
            }
        } finally {
            detector.close();
            for (Bitmap b : images) b.recycle();
        }
    }
}
