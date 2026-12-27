package com.iritech.irissample;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Debug;
import android.util.Log;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.face.*;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Adapted Team 3 load/latency/stress ideas using synthetic pixels, never biometric accuracy claims. */
@RunWith(AndroidJUnit4.class)
public class R50ModelContractDeviceTest {
    @Test public void nativeLoadInferenceSharedLeasesAndCleanup() throws Exception {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue("Run instrumented tests on the isolated QA variant", app.getPackageName().endsWith(".qa"));
        Bitmap image = Bitmap.createBitmap(112,112,Bitmap.Config.ARGB_8888);
        int[] pixels = new int[112*112];
        for (int i=0; i<pixels.length; i++) pixels[i] = 0xff000000 | (i%256)<<16 | ((i/112)%256)<<8 | (i%112);
        image.setPixels(pixels,0,112,0,0,112,112);
        long initialized = System.nanoTime();
        R50EmbeddingHelper first = new R50EmbeddingHelper(app);
        double initMs = (System.nanoTime()-initialized)/1e6;
        R50EmbeddingHelper second = null;
        try {
            second = new R50EmbeddingHelper(app);
            first.close();
            float[] reference = second.getFaceEmbedding(image);
            assertEquals(512, reference.length);
            double norm=0; for (float value: reference) { assertTrue(Float.isFinite(value)); norm += (double)value*value; }
            assertEquals(1, Math.sqrt(norm), 1e-5);
            final R50EmbeddingHelper active = second;
            assertThrows(IllegalArgumentException.class, () -> active.getFaceEmbedding(null));
            Bitmap invalid = Bitmap.createBitmap(10,10,Bitmap.Config.ARGB_8888);
            try { assertThrows(IllegalArgumentException.class, () -> active.getFaceEmbedding(invalid)); }
            finally { invalid.recycle(); }
            int iterations = Integer.parseInt(InstrumentationRegistry.getArguments().getString("r50_iterations", "20"));
            if (iterations < 1 || iterations > 500) throw new IllegalArgumentException("r50_iterations must be 1..500");
            double[] timings = new double[iterations];
            for (int i=0; i<iterations; i++) {
                long start=System.nanoTime(); float[] output=second.getFaceEmbedding(image);
                timings[i]=(System.nanoTime()-start)/1e6;
                assertEquals(1, new FaceVector("r50", reference).cosine(new FaceVector("r50",output)), 1e-5);
                Arrays.fill(output,0f);
            }
            Arrays.sort(timings); double total=0; for(double value:timings)total+=value;
            Log.i("R50_CONTRACT", "synthetic_inference_only samples="+iterations+" init_ms="+initMs
                    +" mean_ms="+total/iterations+" min_ms="+timings[0]+" max_ms="+timings[iterations-1]
                    +" p50_ms="+timings[(int)Math.ceil(iterations*.50)-1]+" p95_ms="+timings[(int)Math.ceil(iterations*.95)-1]
                    +" pss_kib="+Debug.getPss()+" native_bytes="+Debug.getNativeHeapAllocatedSize());
            second.close(); assertThrows(IllegalStateException.class, () -> active.getFaceEmbedding(image));
        } finally { first.close(); if(second!=null)second.close(); image.recycle(); }
    }
}
