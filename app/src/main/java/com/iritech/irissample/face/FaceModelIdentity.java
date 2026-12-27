package com.iritech.irissample.face;

/** Dimension alone never identifies an embedding space. */
public final class FaceModelIdentity {
    public static final String MOBILEFACENET_192 = "mobilefacenet_192";
    public static final String ARCFACE_MBF_512 = "mbf";
    public static final String ARCFACE_R50_512 = "r50";
    public static final String R50_SHA256 = "4c06341c33c2ca1f86781dab0e829f88ad5b64be9fba56e56bc9ebdefc619e43";
    public static final long R50_BYTES = 174383860L;
    private FaceModelIdentity() { }

    public static int dimension(String model) {
        if (MOBILEFACENET_192.equals(model)) return 192;
        if (ARCFACE_MBF_512.equals(model) || ARCFACE_R50_512.equals(model)) return 512;
        throw new IllegalArgumentException("Unknown face model");
    }
}
