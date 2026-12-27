package com.iritech.irissample;

import com.iritech.irissample.auth.AuthApi;
import com.iritech.irissample.sync.api.SyncApiService;
import com.iritech.irissample.sync.util.MultipartHelper;
import java.io.File;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import org.junit.Test;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import static org.junit.Assert.*;

/** Actual loopback HTTP requests, synthetic credentials/images only. No live Server claim. */
public class R50HttpContractTest {
    static final class Wire implements AutoCloseable {
        final ServerSocket server;
        final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor();
        final LinkedBlockingQueue<Captured> requests = new LinkedBlockingQueue<>();
        volatile int status = 200;
        volatile String response = "{}";
        Wire() throws Exception {
            server = new ServerSocket(0,16,InetAddress.getByName("127.0.0.1"));
            worker.submit(() -> {
                while(!server.isClosed()) {
                    try(Socket socket=server.accept()) {
                        socket.setSoTimeout(5000);
                        java.io.InputStream in=socket.getInputStream();
                        java.io.ByteArrayOutputStream headers=new java.io.ByteArrayOutputStream();
                        int state=0, next;
                        while(state!=4 && (next=in.read())!=-1) {
                            headers.write(next);
                            state=(state==0||state==2) ? (next==13?state+1:0) : (next==10?state+1:0);
                            if(headers.size()>65536)throw new java.io.IOException("Oversized test request header");
                        }
                        String[] lines=headers.toString("ISO-8859-1").split("\r\n");
                        Captured captured=new Captured();captured.method=lines[0].split(" ")[0];captured.path=lines[0].split(" ")[1];
                        int length=0;
                        for(String line:lines){
                            int colon=line.indexOf(':');if(colon<0)continue;
                            String key=line.substring(0,colon).trim(),value=line.substring(colon+1).trim();
                            if("Content-Length".equalsIgnoreCase(key))length=Integer.parseInt(value);
                            if("Content-Type".equalsIgnoreCase(key))captured.type=value;
                            if("Authorization".equalsIgnoreCase(key))captured.authorization=value;
                        }
                        captured.body=new byte[length];int read=0;
                        while(read<length){int n=in.read(captured.body,read,length-read);if(n<0)throw new java.io.EOFException();read+=n;}
                        requests.add(captured);
                        byte[] bytes=status==204?new byte[0]:response.getBytes(StandardCharsets.UTF_8);
                        java.io.OutputStream out=socket.getOutputStream();
                        out.write(("HTTP/1.1 "+status+" QA\r\nContent-Type: application/json\r\nContent-Length: "+bytes.length+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
                        out.write(bytes);out.flush();
                    } catch(java.io.IOException failure) { if(!server.isClosed())throw new RuntimeException(failure); }
                }
            });
        }
        String base() { return "http://127.0.0.1:" + server.getLocalPort() + "/"; }
        Captured take() throws Exception { Captured c = requests.poll(5, TimeUnit.SECONDS); assertNotNull(c); return c; }
        <T> T api(Class<T> type) { return new Retrofit.Builder().baseUrl(base()).client(client())
                .addConverterFactory(GsonConverterFactory.create()).build().create(type); }
        @Override public void close() throws Exception { server.close();worker.shutdownNow();assertTrue(worker.awaitTermination(5,TimeUnit.SECONDS)); }
    }
    static final class Captured {
        String method, path, authorization, type; byte[] body;
        String text() { return new String(body, StandardCharsets.ISO_8859_1); }
    }
    private static OkHttpClient client() {
        return new OkHttpClient.Builder().retryOnConnectionFailure(false).followRedirects(false)
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("Authorization", chain.request().header("Authorization") == null ? "Bearer qa-student" : chain.request().header("Authorization"))
                        .build())).build();
    }
    private static void onlyPhotoFields(Captured captured, String... names) {
        assertEquals("POST", captured.method); assertTrue(captured.type.startsWith("multipart/form-data; boundary="));
        for (String name : names) assertTrue(captured.text(), captured.text().contains("name=\"" + name + "\""));
        for (String forbidden : new String[]{"face_embedding", "embedding_model", "student_id", "uuid", "checkin_date", "checkin_time"})
            assertFalse(forbidden, captured.text().contains("name=\"" + forbidden));
        assertTrue(captured.text().contains("Content-Type: image/jpeg"));
    }
    @Test public void qrCheckinIsMultipartTicketAndImageWithStudentAuthorization() throws Exception {
        try (Wire wire = new Wire()) {
            wire.status = 201;
            RequestBody body = QrApi.checkinBody("qa-ticket", R50ContractFixtures.jpeg());
            try (Response ignored = client().newCall(QrApi.studentRequest(wire.base(), "qr-checkin", body)).execute()) { }
            Captured c = wire.take(); assertEquals("/api/v1/student/me/qr-checkin", c.path);
            assertEquals("Bearer qa-student", c.authorization); onlyPhotoFields(c, "ticket", "image");
            assertEquals(2, ((MultipartBody) body).parts().size());
        }
    }
    @Test public void faceRegistrationUsesOnlyPhotoAnd202DoesNotBecomeRegistered() throws Exception {
        try (Wire wire = new Wire()) {
            wire.status = 202; wire.response = "{\"pending\":true}";
            try (Response response = client().newCall(StudentFaceModel.faceRequest(wire.base(), R50ContractFixtures.jpeg())).execute()) {
                assertEquals(202, response.code()); assertFalse(response.body().string().contains("registered"));
            }
            Captured c = wire.take(); assertEquals("/api/v1/student/me/face-request", c.path); onlyPhotoFields(c, "photo");
            assertEquals(1, ((MultipartBody) StudentFaceModel.faceRequestBody(R50ContractFixtures.jpeg())).parts().size());
        }
    }
    @Test public void qrCapabilitiesPollAndEmptyCloseUseExactMethodPathAndHeader() throws Exception {
        try (Wire wire = new Wire()) {
            try (Response ignored = client().newCall(QrApi.lecturerRequest(wire.base(), "qa-staff", null, null, true)).execute()) { }
            Captured c = wire.take(); assertEquals("GET", c.method); assertEquals("/api/v1/attendance/qr/capabilities", c.path);
            assertEquals("Bearer qa-staff", c.authorization); assertEquals(0, c.body.length);
            try (Response ignored = client().newCall(QrApi.lecturerRequest(wire.base(), "qa-staff", "QA-Session", null, false)).execute()) { }
            c = wire.take(); assertEquals("GET", c.method); assertEquals("/api/v1/attendance/qr/sessions/QA-Session", c.path);
            Request close = QrApi.lecturerRequest(wire.base(), "qa-staff", "QA-Session", RequestBody.create(null, new byte[0]), false);
            try (Response ignored = client().newCall(close).execute()) { }
            c = wire.take(); assertEquals("POST", c.method); assertEquals("/api/v1/attendance/qr/sessions/QA-Session/close", c.path);
            assertEquals(0, c.body.length); assertNull(c.type);
        }
    }
    @Test public void identifySendsOnlySubjectAndImageAndMapsOfficialStudentAndTime() throws Exception {
        File photo = File.createTempFile("qa-contract-", ".jpg");
        try (Wire wire = new Wire()) {
            Files.write(photo.toPath(), R50ContractFixtures.jpeg()); wire.status = 201; wire.response = R50ContractFixtures.identify("created");
            retrofit2.Response<com.iritech.irissample.sync.model.FaceIdentifyResponse> result = wire.api(SyncApiService.class)
                    .identifyFaceOnline(MultipartHelper.createTextBody("QA-C1"), MultipartHelper.prepareImagePart("image", photo)).execute();
            assertEquals(201, result.code()); assertTrue(result.body().validFor("QA-C1"));
            Captured c = wire.take(); assertEquals("/api/v1/attendance/face/identify", c.path); onlyPhotoFields(c, "subject_id", "image");
            wire.status = 200; wire.response = R50ContractFixtures.identify("already_exists");
            result = wire.api(SyncApiService.class).identifyFaceOnline(MultipartHelper.createTextBody("QA-C1"), MultipartHelper.prepareImagePart("image", photo)).execute();
            assertEquals(200, result.code()); assertTrue(result.body().already_checked_in); assertEquals("09:05:00", result.body().checkin_time);
        } finally { photo.delete(); }
    }
    @Test public void adminFaceVerificationUsesTemporaryHeaderAndOnlyImage() throws Exception {
        try (Wire wire = new Wire()) {
            wire.api(AuthApi.class).verifyFace("Bearer qa-temporary", MultipartBody.Part.createFormData("image", "capture.jpg", PhotoUpload.image(R50ContractFixtures.jpeg()))).execute();
            Captured c = wire.take(); assertEquals("/api/v1/auth/face-verify", c.path);
            assertEquals("Bearer qa-temporary", c.authorization); onlyPhotoFields(c, "image");
            assertFalse(c.text().contains("qa-temporary"));
        }
    }
    @Test public void summaryUsesOptionalIsoDateQueriesAndUnenrollAcceptsEmpty204() throws Exception {
        try (Wire wire = new Wire()) {
            SyncApiService api = wire.api(SyncApiService.class);
            wire.response = "{\"subject_id\":\"QA-C1\",\"total_sessions\":0,\"items\":[]}";
            assertTrue(api.attendanceSummary("QA-C1", "2026-12-01", "2026-12-27").execute().isSuccessful());
            Captured c = wire.take(); assertEquals("GET", c.method);
            assertEquals("/api/v1/subjects/QA-C1/attendance-summary?date_from=2026-12-01&date_to=2026-12-27", c.path);
            wire.status = 204; wire.response = "";
            retrofit2.Response<Void> result = api.unenroll("QA-C1", "QA-S1").execute();
            assertEquals(204, result.code()); assertNull(result.body()); c = wire.take();
            assertEquals("DELETE", c.method); assertEquals("/api/v1/subjects/QA-C1/students/QA-S1", c.path); assertEquals(0, c.body.length);
        }
    }
    @Test public void badImagesAndOversizedUploadsAreRejectedBeforeTransport() {
        assertThrows(IllegalArgumentException.class, () -> QrApi.checkinBody("qa-ticket", new byte[]{1,2,3}));
        assertThrows(IllegalArgumentException.class, () -> StudentFaceModel.faceRequestBody(new byte[PhotoUpload.MAX_BYTES + 1]));
        assertThrows(IllegalArgumentException.class, () -> QrApi.checkinBody("", R50ContractFixtures.jpeg()));
    }
}
