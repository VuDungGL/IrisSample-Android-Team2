
package com.iritech.irissample.auth;

import android.content.Context;

import com.google.gson.JsonParseException;
import com.google.gson.stream.MalformedJsonException;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.api.SyncApiFactory;

import java.net.SocketTimeoutException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class AuthRepository {

    private final AuthApi authApi;
    private final AuthTokenStore tokens = new AuthTokenStore.Memory();
    private LoginResponse pendingIdentity;
    private AdminFaceChallenge faceChallenge;
    private String captureIdentity;
    private long generation;
    private Call<?> activeCall;

    public AuthRepository(Context context) {


        AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);

        String serverUrl = prefs.getServerUrl();

        if (serverUrl == null || serverUrl.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Chưa cấu hình địa chỉ máy chủ"
            );
        }

        serverUrl = SyncApiFactory.normalizeAndValidateBaseUrl(serverUrl);

        OkHttpClient client = new OkHttpClient.Builder()
                .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .authenticator(
                        new TokenAuthenticator(tokens, serverUrl, new OkHttpClient.Builder()
                                .connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
                                .writeTimeout(20, TimeUnit.SECONDS).build())
                )
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(serverUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        authApi = retrofit.create(AuthApi.class);
    }

    public AuthRepository(Context context, AuthApi api) {
        this.authApi = api;
    }

    public void login(
            String email,
            String password,
            LoginCallback callback
    ) {
        discard();
        final long attempt = generation;
        LoginRequest request = new LoginRequest(email, password);
        Call<LoginResponse> loginCall = authApi.login(request);
        activeCall = loginCall;
        loginCall.enqueue(new Callback<LoginResponse>() {

            @Override
            public void onResponse(
                    Call<LoginResponse> call,
                    Response<LoginResponse> response
            ) {

                if (attempt != generation || activeCall != call) return;
                activeCall = null;
                LoginResponse body = response.body();
                if (response.isSuccessful() && body != null && body.requiresFaceVerification) {
                    try {
                        faceChallenge = new AdminFaceChallenge(body, android.os.SystemClock.elapsedRealtime());
                        captureIdentity = java.util.UUID.randomUUID().toString();
                        callback.onFaceRequired(body);
                    } catch (IllegalArgumentException invalid) {
                        discard();
                        callback.onError("Phản hồi xác thực khuôn mặt không hợp lệ.");
                    }
                    return;
                }

                if (response.isSuccessful()
                        && body != null
                        && body.accessToken != null
                        && !body.accessToken.trim().isEmpty()
                        && validIdentity(body)) {

                    pendingIdentity = body;
                    tokens.setAuthToken(body.accessToken);
                    tokens.setRefreshToken(body.refreshToken);
                    callback.onSuccess(body);

                } else {
                    discard();
                    callback.onError(loginError(response.code()));
                }
            }

            @Override
            public void onFailure(
                    Call<LoginResponse> call,
                    Throwable t
            ) {
                if (attempt != generation || activeCall != call) return;
                discard();
                callback.onError(loginFailure(t));
            }
        });
    }

    public interface LoginCallback {
        void onSuccess(LoginResponse response);
        void onError(String message);
        default void onFaceRequired(LoginResponse challenge) {
            onError("Máy chủ yêu cầu xác thực khuôn mặt trước khi đăng nhập.");
        }
    }

    public String getCaptureIdentity() { return captureIdentity; }

    public void verifyFace(String capture, byte[] photo, LoginCallback callback) {
        if (activeCall != null || faceChallenge == null || captureIdentity == null || !captureIdentity.equals(capture)
                || faceChallenge.expired(android.os.SystemClock.elapsedRealtime())
                || !com.iritech.irissample.PhotoUpload.validLiveJpeg(photo)) {
            discard(); callback.onError("Phiên xác thực khuôn mặt không còn hợp lệ. Hãy đăng nhập lại."); return;
        }
        AdminFaceChallenge challenge = faceChallenge;
        captureIdentity = null; // This exact live capture can be consumed once.
        long attempt = generation;
        byte[] owned = photo.clone();
        okhttp3.MultipartBody.Part image = okhttp3.MultipartBody.Part.createFormData(
                "image", "capture.jpg", com.iritech.irissample.PhotoUpload.image(owned));
        Call<LoginResponse> verify = authApi.verifyFace(challenge.authorization(), image);
        activeCall = verify;
        verify.enqueue(new Callback<LoginResponse>() {
            @Override public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                java.util.Arrays.fill(owned, (byte) 0);
                if (generation != attempt || activeCall != call) return;
                activeCall = null;
                LoginResponse result = response.body();
                if (response.code() == 200 && challenge.accepts(result, android.os.SystemClock.elapsedRealtime())) {
                    faceChallenge = null;
                    pendingIdentity = result;
                    tokens.setAuthToken(result.accessToken);
                    tokens.setRefreshToken(result.refreshToken);
                    callback.onSuccess(result);
                } else {
                    com.iritech.irissample.network.ApiError.Parsed error = com.iritech.irissample.network.ApiError.parse(response);
                    String reason = "";
                    if (error.details != null && error.details.has("reason")) {
                        try { reason = error.details.get("reason").getAsString(); } catch (RuntimeException ignored) { }
                    }
                    String key = "FACE_QUALITY_FAILED".equals(error.code) ? error.code + ":" + reason : error.code;
                    String message = com.iritech.irissample.network.FaceApiError.message(key, -1);
                    discard();
                    callback.onError(message == null ? "Chưa xác thực được khuôn mặt. Hãy đăng nhập lại." : message);
                }
            }
            @Override public void onFailure(Call<LoginResponse> call, Throwable failure) {
                java.util.Arrays.fill(owned, (byte) 0);
                if (generation != attempt || activeCall != call) return;
                discard(); callback.onError(loginFailure(failure));
            }
        });
    }


    public void getCurrentUser(MeCallback callback) {
        final long attempt = generation;

        String token = tokens.getAuthToken();

        if (token == null || token.trim().isEmpty()) {
            callback.onError("Chưa có JWT. Vui lòng đăng nhập lại.");
            return;
        }

        authApi.getCurrentUser("Bearer " + token)
                .enqueue(new Callback<MeResponse>() {

                    @Override
                    public void onResponse(
                            Call<MeResponse> call,
                            Response<MeResponse> response
                    ) {
                        if (attempt != generation) return;
                        if (response.isSuccessful()
                                && response.body() != null
                                && matchesLogin(response.body())) {

                            callback.onSuccess(response.body());

                        } else {
                            discard();
                            callback.onError(httpError(response.code()));
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<MeResponse> call,
                            Throwable t
                    ) {
                        if (attempt != generation) return;
                        callback.onError(
                                "Không thể kết nối máy chủ. Vui lòng thử lại."
                        );
                    }
                });
    }

    public String getAccessToken() { return tokens.getAuthToken(); }
    public String getRefreshToken() { return tokens.getRefreshToken(); }
    public void discard() {
        generation++;
        if (activeCall != null) activeCall.cancel();
        activeCall = null; faceChallenge = null; captureIdentity = null;
        pendingIdentity = null; tokens.clearAuthSession();
    }

    private static boolean validIdentity(LoginResponse body) {
        if (body.student != null) return body.admin == null && body.student.isValid();
        return body.admin != null && validStaff(body.admin.adminId, body.admin.email,
                body.admin.fullName, body.admin.role);
    }

    private boolean matchesLogin(MeResponse me) {
        LoginResponse login = pendingIdentity;
        if (login == null) return false;
        if (login.student != null) return me.admin == null && login.student.matches(me.student);
        return me.student == null && me.admin != null
                && validStaff(me.admin.adminId, me.admin.email, me.admin.fullName, me.admin.role)
                && login.admin.adminId.equals(me.admin.adminId)
                && login.admin.email.equals(me.admin.email)
                && login.admin.role.equals(me.admin.role);
    }

    private static boolean validStaff(String id, String email, String name, String role) {
        return id != null && !id.trim().isEmpty() && email != null && !email.trim().isEmpty()
                && name != null && !name.trim().isEmpty()
                && ("ADMIN".equals(role) || "SUPER_ADMIN".equals(role));
    }

    private static String loginFailure(Throwable failure) {
        if (failure instanceof SocketTimeoutException) {
            return "Máy chủ phản hồi quá chậm. Vui lòng thử lại.";
        }
        if (failure instanceof JsonParseException || failure instanceof MalformedJsonException) {
            return "Phản hồi đăng nhập từ máy chủ không hợp lệ.";
        }
        return "Không thể kết nối máy chủ. Hãy kiểm tra địa chỉ máy chủ và kết nối mạng.";
    }

    private static String loginError(int code) {
        if (code == 401 || code == 403) {
            return "Tài khoản hoặc mật khẩu không hợp lệ trên máy chủ đã chọn.";
        }
        if (code == 404 || code == 405) {
            return "Địa chỉ đã chọn không hỗ trợ đăng nhập. Hãy kiểm tra Cấu hình máy chủ.";
        }
        if (code == 429) return "Đã thử đăng nhập quá nhiều lần. Vui lòng đợi rồi thử lại.";
        if (code >= 200 && code < 300) return "Phản hồi đăng nhập từ máy chủ không hợp lệ.";
        return httpError(code);
    }

    private static String httpError(int code) {
        if (code == 401 || code == 403) return "Thông tin đăng nhập không hợp lệ hoặc đã hết hạn.";
        return "Máy chủ chưa thể xác thực tài khoản. Vui lòng thử lại.";
    }

    public interface MeCallback {
        void onSuccess(MeResponse response);
        void onError(String message);
    }

}
