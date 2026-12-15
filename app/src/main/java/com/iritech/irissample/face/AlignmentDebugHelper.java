package com.iritech.irissample.face;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Utility helper to save aligned face bitmaps for visual inspection (Step 1).
 */
public final class AlignmentDebugHelper {
    private static final String TAG = "AlignmentDebug";

    private AlignmentDebugHelper() {
    }

    public static void saveAlignedFaceToCache(Context context, Bitmap alignedBitmap, String fileName) {
        if (context == null || alignedBitmap == null) return;
        
        // Lưu vào getFilesDir() để nằm ngay trong thư mục files của app (hiển thị trực tiếp trong Device Explorer)
        File dir = context.getFilesDir();
        File outFile = new File(dir, fileName + "_aligned.jpg");

        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            boolean isCompressed = alignedBitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
            String msg = "Saved aligned face: " + outFile.getAbsolutePath() + " (" + isCompressed + ")";
            Log.e(TAG, msg);
            
            new Handler(Looper.getMainLooper()).post(() -> 
                Toast.makeText(context, "Saved aligned face!", Toast.LENGTH_SHORT).show()
            );
        } catch (IOException e) {
            Log.e(TAG, "Lỗi khi lưu ảnh debug align", e);
        }
    }
}
