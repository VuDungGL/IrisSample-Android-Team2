package com.iritech.irissample;

import android.graphics.Bitmap;

import com.iritech.irissample.database.face.FaceSimilarityCalculator;
import com.iritech.irissample.database.face.Mbf512SimilarityCalculator;
import com.iritech.irissample.face.Mbf512EmbeddingHelper;
import com.iritech.irissample.face.Face512EmbeddingExtractor;
import com.iritech.irissample.face.FaceVector;
import com.iritech.irissample.face.FaceModelConfig;

/** Face matching helpers. 192D remains available only for legacy/admin flows. */
final class FaceVerification {
    private FaceVerification() {}

    static boolean matches(FaceMatchHelper model, float[] reference, Bitmap croppedFace) {
        return FaceSimilarityCalculator.isMatch(reference, model.getFaceEmbedding(croppedFace));
    }

    /** Student Local Mode attendance: MBF 512D only. */
    static boolean matchesMbf512(Mbf512EmbeddingHelper model, float[] reference,
                                 Bitmap alignedFace) throws ai.onnxruntime.OrtException {
        return Mbf512SimilarityCalculator.isMatch(
                reference, model.getFaceEmbedding(alignedFace));
    }

    static boolean matches512(Face512EmbeddingExtractor model, FaceVector reference,
                              Bitmap alignedFace) throws ai.onnxruntime.OrtException {
        if (model == null || reference == null || !model.getModelKey().equals(reference.model)) return false;
        return reference.cosine(new FaceVector(model.getModelKey(), model.getFaceEmbedding(alignedFace)))
                >= FaceModelConfig.MATCH_THRESHOLD;
    }
}
