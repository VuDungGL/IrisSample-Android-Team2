package com.iritech.irissample;

import android.graphics.BitmapFactory;
import okhttp3.MediaType;
import okhttp3.RequestBody;

/** Shared photo contract. Captures are decoded before transport, and never read from a gallery. */
public final class PhotoUpload {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
    private PhotoUpload() { }
    public static String mediaType(byte[] bytes) {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES) return null;
        if (bytes.length >= 4 && (bytes[0] & 255) == 255 && (bytes[1] & 255) == 216
                && (bytes[2] & 255) == 255 && (bytes[bytes.length - 2] & 255) == 255
                && (bytes[bytes.length - 1] & 255) == 217) return "image/jpeg";
        int[] png = {137,80,78,71,13,10,26,10};
        if (bytes.length >= 20) {
            for (int i = 0; i < png.length; i++) if ((bytes[i] & 255) != png[i]) return null;
            return "image/png";
        }
        return null;
    }
    public static boolean validLiveJpeg(byte[] bytes) {
        if (!"image/jpeg".equals(mediaType(bytes))) return false;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        return options.outWidth > 0 && options.outHeight > 0
                && (long) options.outWidth * options.outHeight <= 20000000;
    }
    public static RequestBody image(byte[] bytes) {
        String type = mediaType(bytes);
        if (type == null) throw new IllegalArgumentException("Invalid image type or size");
        return RequestBody.create(MediaType.parse(type), bytes);
    }
}
