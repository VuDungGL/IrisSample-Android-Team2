package com.iritech.irissample.face;

import android.graphics.Bitmap;
import ai.onnxruntime.OrtException;

/** Team 3 extractor contract. The model key is part of the result's identity. */
public interface Face512EmbeddingExtractor extends AutoCloseable {
    float[] getFaceEmbedding(Bitmap alignedFace) throws OrtException;
    int getEmbeddingDimension();
    String getModelKey();
}
