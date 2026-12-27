package com.iritech.irissample.face;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Immutable, model-bound vector; persistence and comparison both require identity. */
public final class FaceVector {
    public final String model;
    private final float[] values;

    public FaceVector(String model, float[] values) {
        if (!isValid(model, values)) throw new IllegalArgumentException("Invalid face vector");
        this.model = model;
        this.values = values.clone();
    }

    public static boolean isValid(String model, float[] vector) {
        final int dimension;
        try { dimension = FaceModelIdentity.dimension(model); }
        catch (IllegalArgumentException invalid) { return false; }
        if (vector == null || vector.length != dimension) return false;
        double norm = 0;
        for (float value : vector) {
            if (!Float.isFinite(value)) return false;
            norm += (double) value * value;
        }
        return norm > 0 && Double.isFinite(norm);
    }

    public float[] copy() { return values.clone(); }

    public FaceVector normalized() {
        double norm = 0;
        for (float value : values) norm += (double) value * value;
        norm = Math.sqrt(norm);
        float[] result = new float[values.length];
        for (int i = 0; i < values.length; i++) result[i] = (float) (values[i] / norm);
        return new FaceVector(model, result);
    }

    public double cosine(FaceVector other) {
        if (other == null || !model.equals(other.model))
            throw new IllegalArgumentException("Cannot compare different face models");
        double dot = 0, a = 0, b = 0;
        for (int i = 0; i < values.length; i++) {
            dot += (double) values[i] * other.values[i];
            a += (double) values[i] * values[i];
            b += (double) other.values[i] * other.values[i];
        }
        return Math.max(-1, Math.min(1, dot / (Math.sqrt(a) * Math.sqrt(b))));
    }

    public byte[] toBytes() {
        ByteBuffer buffer = ByteBuffer.allocate(values.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float value : values) buffer.putFloat(value);
        return buffer.array();
    }

    public static FaceVector fromBytes(String model, byte[] bytes) {
        int dimension = FaceModelIdentity.dimension(model);
        if (bytes == null || bytes.length != dimension * 4)
            throw new IllegalArgumentException("Invalid vector byte length");
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        float[] vector = new float[dimension];
        for (int i = 0; i < dimension; i++) vector[i] = buffer.getFloat();
        return new FaceVector(model, vector);
    }
}
