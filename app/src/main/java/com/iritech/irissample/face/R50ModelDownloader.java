package com.iritech.irissample.face;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Quản lý tải mô hình w600k_r50.onnx theo yêu cầu (on-demand) vào context.getFilesDir()
 * khi APK được build gọn với -PexcludeR50Asset=true.
 * Ghi file theo kiểu atomic (.tmp -> rename) và hỗ trợ kiểm tra SHA-256.
 */
public final class R50ModelDownloader {
    private static final String PREFS = "r50_model_downloader";
    private static final String KEY_URL = "model_download_url";
    private static final String KEY_SHA256 = "model_expected_sha256";
    /** Ngưỡng tối thiểu để loại trừ file con trỏ Git LFS (~134 byte). */
    private static final long MIN_VALID_MODEL_BYTES = 1024L * 1024L;
    private static final int BUFFER_BYTES = 64 * 1024;

    public interface ProgressListener {
        void onProgress(long downloadedBytes, long totalBytes);
    }

    private R50ModelDownloader() {}

    public static File localModelFile(@NonNull Context context) {
        return new File(context.getApplicationContext().getFilesDir(), R50EmbeddingHelper.MODEL_NAME);
    }

    public static boolean isDownloaded(@NonNull Context context) {
        File file = localModelFile(context);
        return file.isFile() && file.length() >= MIN_VALID_MODEL_BYTES;
    }

    public static boolean isBundledInAssets(@NonNull Context context) {
        AssetManager assets = context.getApplicationContext().getAssets();
        try (InputStream in = assets.open(R50EmbeddingHelper.MODEL_NAME)) {
            byte[] probe = new byte[256];
            int n = in.read(probe);
            if (n <= 0) return false;
            String head = new String(probe, 0, n);
            return !head.startsWith("version https://git-lfs.github.com/spec/");
        } catch (IOException ignored) {
            return false;
        }
    }

    public static boolean isModelAvailable(@NonNull Context context) {
        return isDownloaded(context) || isBundledInAssets(context);
    }

    public static void configureSource(@NonNull Context context, @NonNull String url, @Nullable String sha256) {
        SharedPreferences.Editor editor = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_URL, url.trim());
        if (sha256 != null && !sha256.trim().isEmpty()) {
            editor.putString(KEY_SHA256, sha256.trim().toLowerCase(Locale.ROOT));
        } else {
            editor.remove(KEY_SHA256);
        }
        editor.apply();
    }

    @Nullable
    public static String getConfiguredUrl(@NonNull Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_URL, null);
    }

    @Nullable
    public static String getConfiguredSha256(@NonNull Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_SHA256, null);
    }

    @NonNull
    public static File download(@NonNull Context context,
                                @NonNull String url,
                                @Nullable String expectedSha256,
                                @Nullable ProgressListener listener) throws IOException {
        File target = localModelFile(context);
        File temp = new File(target.getParentFile(), R50EmbeddingHelper.MODEL_NAME + ".download.tmp");

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(url).build();

        MessageDigest sha256 = null;
        if (expectedSha256 != null && !expectedSha256.trim().isEmpty()) {
            try {
                sha256 = MessageDigest.getInstance("SHA-256");
            } catch (NoSuchAlgorithmException e) {
                throw new IOException("SHA-256 unavailable", e);
            }
        }

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Tải mô hình thất bại (HTTP " + response.code() + ")");
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("Phản hồi tải mô hình rỗng");
            }
            long total = body.contentLength();
            long downloaded = 0L;

            try (InputStream in = body.byteStream();
                 FileOutputStream out = new FileOutputStream(temp)) {
                byte[] buffer = new byte[BUFFER_BYTES];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    if (sha256 != null) {
                        sha256.update(buffer, 0, read);
                    }
                    downloaded += read;
                    if (listener != null) {
                        listener.onProgress(downloaded, total);
                    }
                }
                out.getFD().sync();
            }

            if (downloaded < MIN_VALID_MODEL_BYTES) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                throw new IOException("File mô hình tải về không hợp lệ (" + downloaded + " byte)");
            }

            if (sha256 != null) {
                String actual = toHex(sha256.digest());
                if (!actual.equalsIgnoreCase(expectedSha256.trim())) {
                    //noinspection ResultOfMethodCallIgnored
                    temp.delete();
                    throw new IOException("Sai mã kiểm tra SHA-256 của mô hình R50");
                }
            }

            if (target.exists() && !target.delete()) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                throw new IOException("Không thể ghi đè file mô hình cũ");
            }
            if (!temp.renameTo(target)) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                throw new IOException("Không thể hoàn tất lưu mô hình R50");
            }
            return target;
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            throw e;
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b & 0xFF));
        }
        return sb.toString();
    }
}
