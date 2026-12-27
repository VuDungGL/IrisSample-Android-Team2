package com.iritech.irissample.face;

import android.content.Context;
import android.graphics.Bitmap;
import ai.onnxruntime.NodeInfo;
import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.TensorInfo;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Locale;

/**
 * Adapted from Team 3: 112x112 aligned RGB, NCHW, (pixel-127.5)/127.5, L2 512D.
 * Stream the supplied weights and load by native path, without a 166 MiB Java byte[].
 * Handles lease one shared process session; inference and the last close are serialized.
 */
public final class R50EmbeddingHelper implements Face512EmbeddingExtractor {
    public static final String MODEL_NAME = "w600k_r50.onnx";
    public static final double DEFAULT_MATCH_THRESHOLD = 0.40;
    private static final Object LOCK = new Object();
    private static OrtSession sharedSession;
    private static int users;
    private final OrtEnvironment environment;
    private boolean closed;

    public R50EmbeddingHelper(Context context) throws IOException, OrtException {
        if (context == null) throw new IllegalArgumentException("Context must not be null");
        synchronized (LOCK) {
            environment = OrtEnvironment.getEnvironment();
            if (sharedSession == null) {
                File model = ensureModelFile(context.getApplicationContext());
                OrtSession candidate;
                try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
                    candidate = environment.createSession(model.getAbsolutePath(), options);
                }
                try {
                    validateMetadata(candidate);
                    sharedSession = candidate;
                } catch (RuntimeException | OrtException failure) {
                    candidate.close();
                    throw failure;
                }
            }
            users++;
        }
    }

    private static void validateMetadata(OrtSession session) throws OrtException {
        if (session.getInputInfo().size() != 1 || session.getOutputInfo().size() != 1)
            throw new IllegalStateException("Unexpected R50 input/output count");
        NodeInfo input = session.getInputInfo().get("input.1");
        NodeInfo output = session.getOutputInfo().get("683");
        if (input == null || output == null || !(input.getInfo() instanceof TensorInfo)
                || !(output.getInfo() instanceof TensorInfo))
            throw new IllegalStateException("Unexpected R50 input/output names or types");
        TensorInfo in = (TensorInfo) input.getInfo(), out = (TensorInfo) output.getInfo();
        long[] shape = in.getShape(), result = out.getShape();
        if (in.type != OnnxJavaType.FLOAT || out.type != OnnxJavaType.FLOAT
                || shape.length != 4 || (shape[0] != 1 && shape[0] != -1) || shape[1] != 3 || shape[2] != 112 || shape[3] != 112
                || result.length != 2 || result[0] != 1 || result[1] != 512)
            throw new IllegalStateException("Unexpected R50 tensor metadata");
    }

    private static File ensureModelFile(Context context) throws IOException {
        // Keep copied weights out of automatic backups; the source asset remains the authority.
        File root = new File(context.getNoBackupFilesDir(), "face-models");
        if (!root.isDirectory() && !root.mkdirs()) throw new IOException("Cannot create model directory");
        File target = new File(root, MODEL_NAME);
        if (validModel(target)) return target;
        File temp = File.createTempFile("r50-", ".tmp", root);
        try {
            try (InputStream in = context.getAssets().open(MODEL_NAME);
                 FileOutputStream out = new FileOutputStream(temp)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                out.getFD().sync();
            }
            if (!validModel(temp)) throw new IOException("Supplied R50 asset hash or size does not match handoff");
            if (target.exists() && !target.delete()) throw new IOException("Cannot replace invalid model cache");
            if (!temp.renameTo(target)) throw new IOException("Cannot finalize R50 model cache");
            return target;
        } finally {
            if (temp.exists() && !temp.delete()) temp.deleteOnExit();
        }
    }

    private static boolean validModel(File file) throws IOException {
        return file.isFile() && file.length() == FaceModelIdentity.R50_BYTES
                && FaceModelIdentity.R50_SHA256.equals(sha256(file));
    }

    /** Streaming file identity, also used to bind stored vectors to their source image. */
    public static String sha256(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
            StringBuilder hash = new StringBuilder(64);
            for (byte b : digest.digest()) hash.append(String.format(Locale.ROOT, "%02x", b & 255));
            return hash.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    @Override public float[] getFaceEmbedding(Bitmap aligned) throws OrtException {
        synchronized (LOCK) {
            if (closed) throw new IllegalStateException("R50 extractor is closed");
            if (aligned == null || aligned.isRecycled() || aligned.getWidth() != 112 || aligned.getHeight() != 112)
                throw new IllegalArgumentException("An aligned 112x112 face is required");
            float[] input = preprocessImage(aligned);
            try (OnnxTensor tensor = OnnxTensor.createTensor(environment, FloatBuffer.wrap(input), new long[]{1,3,112,112});
                 OrtSession.Result result = sharedSession.run(Collections.singletonMap("input.1", tensor))) {
                Object value = result.get(0).getValue();
                if (!(value instanceof float[][]) || ((float[][]) value).length != 1)
                    throw new IllegalStateException("Unexpected R50 output");
                return new FaceVector(FaceModelConfig.MODEL_R50, ((float[][]) value)[0]).normalized().copy();
            } finally {
                java.util.Arrays.fill(input, 0f);
            }
        }
    }

    static float[] preprocessImage(Bitmap image) {
        int[] pixels = new int[112 * 112];
        image.getPixels(pixels, 0, 112, 0, 0, 112, 112);
        float[] input = new float[3 * pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            input[i] = (((pixel >> 16) & 255) - 127.5f) / 127.5f;
            input[pixels.length + i] = (((pixel >> 8) & 255) - 127.5f) / 127.5f;
            input[2 * pixels.length + i] = ((pixel & 255) - 127.5f) / 127.5f;
        }
        java.util.Arrays.fill(pixels, 0);
        return input;
    }

    @Override public int getEmbeddingDimension() { return 512; }
    @Override public String getModelKey() { return FaceModelConfig.MODEL_R50; }
    public String getModelName() { return MODEL_NAME; }

    @Override public void close() throws OrtException {
        synchronized (LOCK) {
            if (closed) return;
            closed = true;
            if (--users == 0) {
                OrtSession ending = sharedSession;
                sharedSession = null;
                ending.close();
            }
        }
    }
}
