package com.iritech.irissample;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import okhttp3.MediaType;
import okhttp3.ResponseBody;

/** The documented face-review response is JPEG. Bound bytes before allocating a bitmap. */
final class PhotoResponse {
    private PhotoResponse() { }
    static byte[] readJpeg(ResponseBody body) throws IOException {
        MediaType type = body == null ? null : body.contentType();
        if (type == null || !"image".equalsIgnoreCase(type.type()) || !"jpeg".equalsIgnoreCase(type.subtype())
                || body.contentLength() > PhotoUpload.MAX_BYTES) throw new IllegalArgumentException("Invalid preview response");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[16 * 1024];
        try (InputStream input = body.byteStream()) {
            int read;
            while ((read = input.read(buffer, 0, Math.min(buffer.length, PhotoUpload.MAX_BYTES - out.size() + 1))) != -1) {
                if (read > PhotoUpload.MAX_BYTES - out.size()) throw new IllegalArgumentException("Preview too large");
                out.write(buffer, 0, read);
            }
        }
        byte[] bytes = out.toByteArray();
        if (!"image/jpeg".equals(PhotoUpload.mediaType(bytes))) throw new IllegalArgumentException("Invalid JPEG preview");
        return bytes;
    }
}
