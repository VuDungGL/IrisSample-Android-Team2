package com.iritech.irissample;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.iritech.irissample.database.face.Mbf512SimilarityCalculator;
import com.iritech.irissample.network.ApiError;
import com.iritech.irissample.network.FaceApiError;
import java.io.IOException;
import java.util.Arrays;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONException;
import org.json.JSONObject;

/** One in-flight capture or submission across configuration changes. No saved state. */
public final class StudentFaceModel extends ViewModel {
    static final String TITLE = "Khuôn mặt điểm danh";
    static final int OPEN_FACE = Activity.RESULT_FIRST_USER + 7;
    static final int CAPTURE = 204;
    enum State {
        LOADING("Đang kiểm tra…"), MISSING("Chưa đăng ký"), PENDING("Chờ giảng viên duyệt"),
        NEEDS_UPDATE("Cần cập nhật khuôn mặt R50"),
        REGISTERED("Đã đăng ký"), CAMERA("Đang chụp ảnh…"), SENDING("Đang gửi yêu cầu…"),
        ERROR("Chạm để kiểm tra lại");
        final String label;
        State(String label) { this.label = label; }
    }

    final MutableLiveData<State> state = new MutableLiveData<>();
    private Call active;
    private StudentSession owner;
    private State beforeCapture;
    String error;

    void attach(StudentSession session) {
        if (owner == null) owner = session;
    }

    void refresh(Context context) {
        StudentSession current = StudentSession.current(context);
        if (current == null || current != owner || active != null || state.getValue() == State.CAMERA) return;
        enqueue(context.getApplicationContext(), null);
    }

    Intent capture(Context context) {
        State status = state.getValue();
        if (owner == null || owner != StudentSession.current(context) || active != null
                || (status != State.MISSING && status != State.PENDING && status != State.NEEDS_UPDATE)) return null;
        beforeCapture = status;
        state.setValue(State.CAMERA);
        return new Intent(context, FaceCaptureActivity.class)
                .putExtra(FaceCaptureActivity.EXTRA_MODE, FaceCaptureActivity.MODE_FACE_REQUEST)
                .putExtra(FaceCaptureActivity.EXTRA_QR_IDENTITY, owner.qrIdentity)
                .putExtra(FaceCaptureActivity.EXTRA_REQUIRE_LIVENESS, true)
                .putExtra(FaceCaptureActivity.EXTRA_PHOTO_ONLY, true);
    }

    void captured(Context context, int result, Intent data) {
        byte[] jpeg = data == null ? null : data.getByteArrayExtra(FaceCaptureActivity.RESULT_FACE_JPEG);
        try {
            if (state.getValue() != State.CAMERA || owner != StudentSession.current(context)) return;
            if (result != Activity.RESULT_OK || data == null) {
                state.setValue(beforeCapture);
            } else if (data.getBooleanExtra(FaceCaptureActivity.RESULT_LIVENESS_FAILED, true)
                    || !data.getBooleanExtra(FaceCaptureActivity.RESULT_FACE_MATCHED, false)
                    || !PhotoUpload.validLiveJpeg(jpeg)) {
                error = message("INVALID_FACE");
                state.setValue(beforeCapture);
            } else {
                enqueue(context.getApplicationContext(), jpeg.clone());
            }
        } finally {
            wipe(jpeg);
            if (data != null) {
                data.removeExtra(FaceCaptureActivity.RESULT_FACE_JPEG);
                data.removeExtra(FaceCaptureActivity.RESULT_MBF_EMBEDDING);
            }
        }
    }

    private static void wipe(byte[] photo) {
        if (photo != null) Arrays.fill(photo, (byte) 0);
    }

    static RequestBody faceRequestBody(byte[] photo) {
        if (!"image/jpeg".equals(PhotoUpload.mediaType(photo))) throw new IllegalArgumentException("JPEG required");
        return new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("photo", "face.jpg", PhotoUpload.image(photo)).build();
    }

    private void enqueue(Context app, byte[] photo) {
        boolean post = photo != null;
        active = owner.client.newBuilder().retryOnConnectionFailure(false).followRedirects(false)
                .build().newCall(faceRequest(owner.server, photo));
        state.setValue(post ? State.SENDING : State.LOADING);
        active.enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException ignored) { finish(call, 0, ""); }
            @Override public void onResponse(Call call, Response response) {
                try (Response result = response) {
                    finish(call, result.code(), result.body() == null ? "" : result.body().string());
                } catch (IOException ignored) { onFailure(call, ignored); }
            }
            private void finish(Call call, int status, String body) {
                wipe(photo);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (active != call || call.isCanceled()) return;
                    active = null;
                    if (owner != StudentSession.current(app)) return;
                    if (status == 401) StudentSession.clear();
                    apply(post, status, body);
                });
            }
        });
    }

    static Request faceRequest(String server, byte[] photo) {
        Request.Builder request = new Request.Builder()
                .url(server + "api/v1/student/me/" + (photo == null ? "face" : "face-request"))
                .header("Cache-Control", "no-store").header("Accept", "application/json");
        if (photo != null) request.post(faceRequestBody(photo));
        return request.build();
    }

    void apply(boolean post, int status, String body) {
        if (status == (post ? 202 : 200)) {
            try {
                JSONObject json = new JSONObject(body);
                if (post && Boolean.TRUE.equals(json.opt("pending"))) {
                    state.setValue(State.PENDING);
                    return;
                }
                if (!post && json.opt("registered") instanceof Boolean && json.opt("pending") instanceof Boolean
                        && json.opt("needs_update") instanceof Boolean) {
                    state.setValue(json.getBoolean("pending") ? State.PENDING
                            : json.getBoolean("needs_update") ? State.NEEDS_UPDATE
                            : json.getBoolean("registered") ? State.REGISTERED : State.MISSING);
                    return;
                }
            } catch (JSONException ignored) { /* Never display the raw response. */ }
        }
        String code = status == 429 ? "LIMIT" : status == 413 ? "PHOTO_TOO_LARGE"
                : status == 0 ? "NETWORK" : status == 403 ? "FORBIDDEN" : ApiError.parse(body).code;
        FaceApiError face = FaceApiError.parse(status, body);
        String specific = face.message();
        error = specific == null ? message(code) : specific;
        state.setValue("FACE_ALREADY_REGISTERED".equals(code) ? State.REGISTERED : State.ERROR);
    }

    static String message(String code) {
        switch (code) {
            case "FACE_ALREADY_REGISTERED": return "Bạn đã đăng ký khuôn mặt. Hãy liên hệ giảng viên nếu cần thay đổi.";
            case "LIMIT": return "Bạn đã gửi 5 yêu cầu hôm nay. Hãy thử lại vào ngày mai.";
            case "FORBIDDEN": return "Tài khoản này không có quyền đăng ký khuôn mặt.";
            case "NETWORK": return "Không kết nối được máy chủ. Hãy kiểm tra mạng rồi chạm để tải lại trạng thái.";
            case "PHOTO_TOO_LARGE": return "Ảnh quá lớn. Hãy chụp lại.";
            case "INVALID_PHOTO":
            case "INVALID_FACE": return "Không xác minh được khuôn mặt. Hãy nhìn thẳng và chụp lại ở nơi đủ sáng.";
            default: return "Chưa xác nhận được yêu cầu. Hãy chạm để tải lại trạng thái khuôn mặt.";
        }
    }

    @Override protected void onCleared() {
        if (active != null) active.cancel();
        active = null;
        owner = null;
    }
}
