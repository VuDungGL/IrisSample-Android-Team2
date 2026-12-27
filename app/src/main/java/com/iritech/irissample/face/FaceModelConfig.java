package com.iritech.irissample.face;

import android.content.Context;
import java.io.IOException;
import ai.onnxruntime.OrtException;

/** R50 is the local model for new captures. Legacy models retain explicit APIs only. */
public final class FaceModelConfig {
    public static final String MODEL_MBF = FaceModelIdentity.ARCFACE_MBF_512;
    public static final String MODEL_R50 = FaceModelIdentity.ARCFACE_R50_512;
    public static final double MATCH_THRESHOLD = 0.40;
    private FaceModelConfig() { }
    public static String getActiveModel(Context context) { return MODEL_R50; }
    public static boolean isR50Active(Context context) { return true; }
    public static double getMatchThreshold(Context context) { return MATCH_THRESHOLD; }
    public static Face512EmbeddingExtractor createActiveExtractor(Context context) throws IOException, OrtException {
        return new R50EmbeddingHelper(context.getApplicationContext());
    }
    public static boolean matches(float[] reference, float[] candidate) {
        return FaceVector.isValid(MODEL_R50, reference) && FaceVector.isValid(MODEL_R50, candidate)
                && new FaceVector(MODEL_R50, reference).cosine(new FaceVector(MODEL_R50, candidate)) >= MATCH_THRESHOLD;
    }
}
