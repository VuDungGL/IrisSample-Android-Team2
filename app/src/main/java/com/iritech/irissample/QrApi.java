package com.iritech.irissample;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.iritech.irissample.auth.TokenAuthenticator;
import com.iritech.irissample.database.face.Mbf512SimilarityCalculator;
import com.iritech.irissample.network.ApiError;
import com.iritech.irissample.network.FaceApiError;
import com.iritech.irissample.sync.api.SyncApiFactory;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** No disk cache, request logging or redirects. The student client owns its token refresh. */
final class QrApi {
    private static final String SESSIONS = "api/v1/attendance/qr/sessions";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient ADMIN = new OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build();
    private static final class MainThread {
        static final Handler MAIN = new Handler(Looper.getMainLooper());
    }

    private QrApi() {}

    interface Callback {
        void onResult(JSONObject data, String error, int attemptsLeft);
    }

    static Call open(Context context, String subjectId, Callback callback) {
        JsonObject body = new JsonObject();
        body.addProperty("subject_id", subjectId);
        return lecturer(context, null, RequestBody.create(JSON, body.toString()), false, callback);
    }

    static Call poll(Context context, String id, Callback callback) {
        return lecturer(context, id, null, false, callback);
    }

    static Call close(Context context, String id, Callback callback) {
        return lecturer(context, id, RequestBody.create(null, new byte[0]), false, callback);
    }

    static Call capabilities(Context context, Callback callback) {
        return lecturer(context, null, null, true, capabilityCallback(null, callback));
    }

    static Call capabilities(StudentSession session, Callback callback) {
        session.qrCapable = false;
        return enqueue(studentClient(session), new Request.Builder()
                .url(session.server + "api/v1/attendance/qr/capabilities"), null,
                capabilityCallback(session, callback));
    }

    private static Callback capabilityCallback(StudentSession session, Callback callback) {
        return (data, error, attempts) -> {
            String invalid = error;
            if (data != null && error == null) {
                try { invalid = QrCapabilities.error(new com.google.gson.JsonParser().parse(data.toString()).getAsJsonObject()); }
                catch (RuntimeException malformed) { invalid = "QR_UNSUPPORTED"; }
            } else if ("INVALID_RESPONSE".equals(error) || "NOT_FOUND".equals(error)) invalid = "QR_UNSUPPORTED";
            if (session != null) session.qrCapable = invalid == null;
            callback.onResult(invalid == null ? data : null, invalid, attempts);
        };
    }

    private static Call lecturer(Context context, String id, RequestBody body, boolean capability, Callback callback) {
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
        String token = prefs.getAuthToken().trim();
        if (!prefs.isServerMode() || token.isEmpty() || AccessPolicy.email() == null)
            return fail(callback, "UNAUTHORIZED");
        try {
            String base = SyncApiFactory.normalizeAndValidateBaseUrl(prefs.getServerUrl());
            OkHttpClient client = ADMIN.newBuilder()
                    .authenticator(new TokenAuthenticator(context.getApplicationContext(), base)).build();
            Request.Builder request = lecturerRequest(base, token, id, body, capability).newBuilder();
            return enqueue(client, request, body, callback);
        } catch (IllegalArgumentException invalid) {
            return fail(callback, "NETWORK");
        }
    }

    static Request lecturerRequest(String base, String token, String id, RequestBody body, boolean capability) {
        HttpUrl.Builder url = HttpUrl.get(base + (capability ? "api/v1/attendance/qr/capabilities" : SESSIONS)).newBuilder();
        if (id != null) {
            if (id.trim().isEmpty() || ".".equals(id) || "..".equals(id)) throw new IllegalArgumentException("Invalid QR session");
            url.addPathSegment(id);
            if (body != null) url.addPathSegment("close");
        }
        Request.Builder request = new Request.Builder().url(url.build()).header("Authorization", "Bearer " + token)
                .header("Cache-Control", "no-store").header("Accept", "application/json");
        if (body != null) request.post(body);
        return request.build();
    }

    static Request studentRequest(String base, String endpoint, RequestBody body) {
        if (!"qr-scan".equals(endpoint) && !"qr-checkin".equals(endpoint)) throw new IllegalArgumentException("Unknown QR endpoint");
        return new Request.Builder().url(base + "api/v1/student/me/" + endpoint)
                .header("Accept", "application/json").header("Cache-Control", "no-store").post(body).build();
    }

    static Call scan(StudentSession session, String code, Callback callback) {
        if (!session.qrCapable) return fail(callback, "QR_UNSUPPORTED");
        if (code == null || !code.startsWith("IRIQR1.")) return fail(callback, "QR_INVALID");
        JsonObject body = new JsonObject();
        body.addProperty("code", code);
        return student(session, "qr-scan", RequestBody.create(JSON, body.toString()), callback);
    }

    static Call checkin(StudentSession session, String ticket, byte[] photo, Callback callback) {
        if (!session.qrCapable) return fail(callback, "QR_UNSUPPORTED");
        if (ticket == null || ticket.trim().isEmpty()) return fail(callback, "TICKET_EXPIRED");
        if (PhotoUpload.mediaType(photo) == null) return fail(callback, "INVALID_FACE");
        byte[] owned = photo.clone();
        RequestBody body = checkinBody(ticket, owned);
        return enqueue(studentClient(session), studentRequest(session.server, "qr-checkin", body).newBuilder(), body, callback, owned);
    }

    static RequestBody checkinBody(String ticket, byte[] photo) {
        if (ticket == null || ticket.trim().isEmpty()) throw new IllegalArgumentException("Ticket required");
        String type = PhotoUpload.mediaType(photo);
        return new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("ticket", ticket)
                .addFormDataPart("image", "capture" + ("image/png".equals(type) ? ".png" : ".jpg"), PhotoUpload.image(photo)).build();
    }

    private static OkHttpClient studentClient(StudentSession session) {
        return session.client.newBuilder().followRedirects(false).followSslRedirects(false)
                .retryOnConnectionFailure(false).build();
    }

    private static Call student(StudentSession session, String endpoint, RequestBody body, Callback callback) {
        Request.Builder request = studentRequest(session.server, endpoint, body).newBuilder();
        return enqueue(studentClient(session), request, body, callback);
    }

    private static Call fail(Callback callback, String error) {
        MainThread.MAIN.post(() -> callback.onResult(null, error, -1));
        return null;
    }

    private static Call enqueue(OkHttpClient client, Request.Builder request, RequestBody body, Callback callback) {
        return enqueue(client, request, body, callback, null);
    }

    private static Call enqueue(OkHttpClient client, Request.Builder request, RequestBody body, Callback callback, byte[] photo) {
        request.header("Cache-Control", "no-store").header("Accept", "application/json");
        if (body != null) request.post(body);
        Call call = client.newCall(request.build());
        call.enqueue(new okhttp3.Callback() {
            @Override public void onFailure(Call call, IOException e) {
                if (photo != null) java.util.Arrays.fill(photo, (byte) 0);
                deliver(null, call.request().url().encodedPath().endsWith("/qr-checkin") ? "RESULT_UNKNOWN" : "NETWORK", -1);
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                try (Response result = response) {
                    String body = result.body() == null ? "" : result.body().string();
                    if (call.request().url().encodedPath().endsWith("/qr-checkin"))
                        parseCheckin(result.code(), body, this::deliver);
                    else parse(result.code(), body, this::deliver);
                } catch (IOException e) {
                    onFailure(call, e);
                } finally {
                    if (photo != null) java.util.Arrays.fill(photo, (byte) 0);
                }
            }

            private void deliver(JSONObject data, String error, int attempts) {
                MainThread.MAIN.post(() -> {
                    if (!call.isCanceled()) callback.onResult(data, error, attempts);
                });
            }
        });
        return call;
    }

    static void parseCheckin(int status, String body, Callback callback) {
        parse(status, body, (data, error, attempts) -> {
            if (error == null && !QrResponseContract.checkinStatus(status, data))
                callback.onResult(null, "INVALID_RESPONSE", -1);
            else callback.onResult(data, error, attempts);
        });
    }

    static void parse(int status, String body, Callback callback) {
        if (status == 200 || status == 201) {
            try {
                callback.onResult(new JSONObject(body == null ? "" : body), null, -1);
            } catch (JSONException invalid) {
                callback.onResult(null, "INVALID_RESPONSE", -1);
            }
            return;
        }
        FaceApiError error = FaceApiError.parse(status, body);
        callback.onResult(null, error.key(), error.attemptsLeft);
    }

    static String message(String code, int attempts) {
        String face = FaceApiError.message(code, attempts);
        if (face != null) return face;
        switch (code == null ? "" : code) {
            case "QR_DISABLED": return "Máy chủ đang tắt điểm danh QR. Hãy liên hệ giảng viên.";
            case "QR_UNSUPPORTED": return "Máy chủ chưa hỗ trợ đầy đủ phiên bản QR dùng ảnh R50. Hãy liên hệ quản trị viên.";
            case "QR_INVALID": return "Mã không hợp lệ. Hãy quét mã điểm danh do giảng viên mở.";
            case "QR_EXPIRED": return "Mã đã hết hạn. Hãy quét mã mới trên màn hình giảng viên.";
            case "QR_CLOSED": return "Phiên điểm danh đã kết thúc. Hãy mở phiên mới nếu vẫn trong giờ học.";
            case "NOT_ENROLLED": return "Bạn chưa có tên trong lớp. Hãy nhờ giảng viên kiểm tra danh sách.";
            case "NOT_CLASS_TIME": return "Ngoài giờ quét mã. Hãy kiểm tra lịch học và quét trong 15 phút đầu buổi học hoặc 15 phút sau khi tan.";
            case "FACE_NOT_REGISTERED": return "Bạn chưa đăng ký khuôn mặt. Hãy mở “Khuôn mặt điểm danh” trong mục Tôi để đăng ký.";
            case "TOO_MANY_ATTEMPTS": return "Bạn đã thử quá nhiều lần. Hãy liên hệ giảng viên để được hỗ trợ.";
            case "TICKET_EXPIRED": return "Lượt xác thực đã hết hạn. Hãy quét lại mã điểm danh.";
            case "FACE_NOT_MATCHED":
                if (attempts == 0) return "Khuôn mặt không khớp và đã hết lượt thử. Hãy liên hệ giảng viên.";
                return "Khuôn mặt không khớp. Hãy nhìn thẳng và thử lại."
                        + (attempts > 0 ? " Bạn còn " + attempts + " lượt." : "");
            case "INVALID_FACE": return "Không đọc được khuôn mặt. Hãy đến nơi đủ sáng và thử lại.";
            case "CHECKIN_CANCELLED": return "Giảng viên đã hủy điểm danh hôm nay. Hãy liên hệ giảng viên để kiểm tra.";
            case "SERVICE_UNAVAILABLE": return "Máy chủ tạm thời không thể điểm danh. Hãy thử lại sau.";
            case "UNAUTHORIZED": return "Phiên đăng nhập hết hạn hoặc bạn không có quyền. Hãy đăng nhập lại.";
            case "NETWORK": return "Không kết nối được máy chủ. Hãy kiểm tra mạng và thử lại.";
            default: return "Không xác nhận được kết quả. Hãy kiểm tra lại điểm danh và thử lại.";
        }
    }
}
