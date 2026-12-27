package com.iritech.irissample;

import com.iritech.irissample.face.FaceModelIdentity;
import com.iritech.irissample.face.FaceVector;
import org.junit.Test;
import static org.junit.Assert.*;

public class FaceVectorModelTest {
    private static float[] vector(int dimension) { float[] values = new float[dimension]; values[0] = 3; values[1] = 4; return values; }
    @Test public void eachModelRetainsItsOwnDimensionAndSpace() {
        assertEquals(192, FaceModelIdentity.dimension("mobilefacenet_192"));
        assertEquals(512, FaceModelIdentity.dimension("mbf")); assertEquals(512, FaceModelIdentity.dimension("r50"));
        assertThrows(IllegalArgumentException.class, () -> FaceModelIdentity.dimension("unknown"));
    }
    @Test public void r50NeverComparesWithMbfEvenWithIdentical512Numbers() {
        FaceVector r50 = new FaceVector("r50", vector(512));
        assertThrows(IllegalArgumentException.class, () -> r50.cosine(new FaceVector("mbf", vector(512))));
        assertThrows(IllegalArgumentException.class, () -> r50.cosine(new FaceVector("mobilefacenet_192", vector(192))));
    }
    @Test public void sameModelCosineAndL2NormalizationAreStable() {
        FaceVector normalized = new FaceVector("r50", vector(512)).normalized();
        float[] value = normalized.copy();
        assertEquals(0.6, value[0], 1e-6); assertEquals(0.8, value[1], 1e-6);
        assertEquals(1, normalized.cosine(new FaceVector("r50", vector(512))), 1e-6);
    }
    @Test public void rejectsWrongDimensionNullZeroNanAndInfinity() {
        for (float[] invalid : new float[][]{null, new float[192], new float[511], new float[513], new float[512]})
            assertThrows(IllegalArgumentException.class, () -> new FaceVector("r50", invalid));
        for (float invalid : new float[]{Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            float[] value = vector(512); value[17] = invalid;
            assertThrows(IllegalArgumentException.class, () -> new FaceVector("r50", value));
        }
    }
    @Test public void vectorAndByteRoundTripsDoNotExposeMutableStorage() {
        float[] original = vector(512); FaceVector value = new FaceVector("r50", original);
        original[0] = 100; float[] leaked = value.copy(); leaked[0] = 50;
        byte[] encoded = value.toBytes(); assertEquals(2048, encoded.length);
        assertArrayEquals(vector(512), FaceVector.fromBytes("r50", encoded).copy(), 0);
        assertEquals(3, value.copy()[0], 0);
    }
    @Test public void malformedAndNonFiniteBlobsAreRejected() {
        for (byte[] malformed : new byte[][]{null, new byte[0], new byte[768], new byte[2047], new byte[2049], new byte[2048]})
            assertThrows(IllegalArgumentException.class, () -> FaceVector.fromBytes("r50", malformed));
        byte[] nan = new FaceVector("r50", vector(512)).toBytes();
        java.nio.ByteBuffer.wrap(nan).order(java.nio.ByteOrder.LITTLE_ENDIAN).putFloat(Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> FaceVector.fromBytes("r50", nan));
    }
    @Test public void tinyAndLargeFiniteVectorsNormalizeWithoutOverflow() {
        for (float size : new float[]{Float.MIN_VALUE, Float.MAX_VALUE}) {
            float[] value = new float[512]; value[0] = size;
            assertEquals(1, new FaceVector("r50", value).normalized().copy()[0], 0);
        }
    }
}
