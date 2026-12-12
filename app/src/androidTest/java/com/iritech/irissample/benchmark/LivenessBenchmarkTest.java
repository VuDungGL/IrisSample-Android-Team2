package com.iritech.irissample.benchmark;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.iritech.irissample.AntiSpoofHelper;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@RunWith(AndroidJUnit4.class)
public class LivenessBenchmarkTest {
    static volatile AntiSpoofHelper.AntiSpoofResult sink;

    @Test
    public void benchmarkLiveness() throws Exception {
        Context test = InstrumentationRegistry.getInstrumentation().getContext();
        AntiSpoofHelper h = new AntiSpoofHelper(InstrumentationRegistry.getInstrumentation().getTargetContext());
        List<Bitmap> images = new ArrayList<>();
        try {
            assertTrue(h.isModelLoaded());
            String[] files = test.getAssets().list("benchmark/liveness");
            assertNotNull(files);
            Arrays.sort(files);
            for (String f : files) {
                if (!f.toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png)$")) continue;
                Bitmap b;
                try (InputStream in = test.getAssets().open("benchmark/liveness/" + f)) {
                    b = BitmapFactory.decodeStream(in);
                }
                assertNotNull(b);
                images.add(b);
                AntiSpoofHelper.AntiSpoofResult p = h.classifyFace(b);
                assertNotNull(p);
                Log.i(BenchmarkUtils.TAG, "LIVENESS_FILE=" + f + ",isReal=" + p.isReal() + ",realScore=" + p.getRealScore() + ",spoofScore=" + p.getSpoofScore());
            }
            assertFalse("Add cropped liveness images", images.isEmpty());
            int[] i = {0};
            BenchmarkUtils.measure("LIVENESS_INFERENCE", () -> {
                sink = h.classifyFace(images.get(i[0]++ % images.size()));
                assertNotNull(sink);
            });
        } finally {
            h.close();
            for (Bitmap b : images) b.recycle();
        }
    }
}
