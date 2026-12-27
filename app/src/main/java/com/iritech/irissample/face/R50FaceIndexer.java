package com.iritech.irissample.face;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PointF;
import android.net.Uri;
import android.os.Looper;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.iritech.irissample.FacePhotoFiles;
import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Legacy conversion always starts from a decodable image and all five landmarks. */
public final class R50FaceIndexer {
    private R50FaceIndexer() { }

    public static float[] extract(Context context, File photo, Face512EmbeddingExtractor extractor) throws Exception {
        if (Looper.myLooper() == Looper.getMainLooper())
            throw new IllegalStateException("Face indexing must run on a worker thread");
        if (extractor == null || !FaceModelConfig.MODEL_R50.equals(extractor.getModelKey()))
            throw new IllegalArgumentException("R50 extractor required");
        if (photo == null || !photo.isFile() || photo.length() == 0 || photo.length() > 5L * 1024 * 1024)
            throw new IllegalArgumentException("Missing or oversized reference image");
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(photo.getPath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || (long) bounds.outWidth * bounds.outHeight > 20000000)
            throw new IllegalArgumentException("Invalid reference image");
        Bitmap image = FacePhotoFiles.decode(context, Uri.fromFile(photo));
        FaceDetector detector = FaceDetection.getClient(new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL).build());
        Bitmap aligned = null;
        try {
            List<Face> faces = Tasks.await(detector.process(InputImage.fromBitmap(image, 0)), 15, TimeUnit.SECONDS);
            if (faces == null || faces.size() != 1) throw new IllegalArgumentException("Exactly one face required");
            List<PointF> landmarks = FaceAlignmentHelper.extractLandmarks(faces.get(0));
            if (landmarks == null) throw new IllegalArgumentException("Five face landmarks required");
            aligned = FaceAlignmentHelper.align(image, landmarks);
            return extractor.getFaceEmbedding(aligned);
        } finally {
            if (aligned != null) aligned.recycle();
            image.recycle();
            detector.close();
        }
    }
}
