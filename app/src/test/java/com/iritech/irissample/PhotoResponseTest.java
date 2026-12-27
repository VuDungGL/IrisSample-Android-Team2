package com.iritech.irissample;

import java.io.IOException;
import okhttp3.MediaType;
import okhttp3.ResponseBody;
import okio.Buffer;
import okio.BufferedSource;
import org.junit.Test;
import static org.junit.Assert.*;

/** Synthetic solid-black JPEG and generated non-image byte streams only. */
public class PhotoResponseTest {
    @Test public void acceptsJpegAndKeepsItsBytes() throws Exception {
        byte[] jpeg = R50ContractFixtures.jpeg();
        try (ResponseBody body = ResponseBody.create(MediaType.parse("image/jpeg"), jpeg)) {
            assertArrayEquals(jpeg, PhotoResponse.readJpeg(body));
        }
    }
    @Test public void rejectsWrongOrMissingMimeBeforeDecoding() {
        for (String mime : new String[]{null,"application/json","image/png","text/html"}) {
            try (ResponseBody body = ResponseBody.create(mime == null ? null : MediaType.parse(mime), R50ContractFixtures.jpeg())) {
                assertThrows(IllegalArgumentException.class, () -> PhotoResponse.readJpeg(body));
            }
        }
    }
    @Test public void rejectsOversizedContentLengthBeforeReadingBody() {
        try (ResponseBody body = new ResponseBody() {
            public MediaType contentType() { return MediaType.parse("image/jpeg"); }
            public long contentLength() { return PhotoUpload.MAX_BYTES + 1L; }
            public BufferedSource source() { throw new AssertionError("Oversized body must not be read"); }
            public void close() { }
        }) {
            assertThrows(IllegalArgumentException.class, () -> PhotoResponse.readJpeg(body));
        }
    }
    @Test public void rejectsOversizedBodyWithoutAContentLength() {
        Buffer source = new Buffer().write(new byte[PhotoUpload.MAX_BYTES + 2]);
        try (ResponseBody body = new ResponseBody() {
            public MediaType contentType() { return MediaType.parse("image/jpeg"); }
            public long contentLength() { return -1; }
            public BufferedSource source() { return source; }
        }) {
            assertThrows(IllegalArgumentException.class, () -> PhotoResponse.readJpeg(body));
            assertEquals(1, source.size()); // Stop after one byte beyond the limit, not after consuming the stream.
        }
    }
    @Test public void rejectsNonJpegPayloadDespiteJpegMime() {
        try (ResponseBody body = ResponseBody.create(MediaType.parse("image/jpeg"), new byte[]{1,2,3})) {
            assertThrows(IllegalArgumentException.class, () -> PhotoResponse.readJpeg(body));
        }
        assertThrows(IllegalArgumentException.class, () -> PhotoResponse.readJpeg(null));
    }
    @Test public void acceptsUnknownLengthJpeg() throws IOException {
        byte[] jpeg = R50ContractFixtures.jpeg();
        Buffer source = new Buffer().write(jpeg);
        try (ResponseBody body = new ResponseBody() {
            public MediaType contentType() { return MediaType.parse("image/jpeg; charset=binary"); }
            public long contentLength() { return -1; }
            public BufferedSource source() { return source; }
        }) {
            assertArrayEquals(jpeg, PhotoResponse.readJpeg(body));
        }
    }
}
