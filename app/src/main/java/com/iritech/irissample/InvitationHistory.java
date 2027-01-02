package com.iritech.irissample;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.iritech.irissample.network.ApiError;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import retrofit2.Response;

/** Last observations on this device. Never save server payloads, email addresses or credentials. */
final class InvitationHistory {
    enum Mail {
        UNKNOWN("Chưa có thông tin"),
        SENT("Máy chủ xác nhận đã gửi"),
        FAILED("Gửi thất bại"),
        UNCONFIRMED("Chưa xác nhận kết quả gửi"),
        NO_EMAIL("Thiếu địa chỉ email"),
        NO_DOB("Ngày sinh chưa hợp lệ"),
        CONFLICT("Tài khoản hoặc email đã tồn tại"),
        NOT_CONFIGURED("Máy chủ chưa cấu hình gửi thư"),
        PROVISION_FAILED("Không cấp được tài khoản"),
        UNSUPPORTED("Máy chủ chưa hỗ trợ gửi thư");

        final String label;
        Mail(String label) { this.label = label; }
    }

    private final SharedPreferences store;
    private final String scope;

    InvitationHistory(Context context) {
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
        store = context.getSharedPreferences("student_invitation_history", Context.MODE_PRIVATE);
        scope = digest(prefs.getServerUrl(), prefs.getServerAccountId(), prefs.getScopeSignature(), AccessPolicy.email());
    }

    private static String digest(String... fields) {
        try {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            for (String field : fields) {
                String framed = field == null ? "-1:" : field.length() + ":" + field;
                hash.update(framed.getBytes(StandardCharsets.UTF_8));
            }
            return Base64.encodeToString(hash.digest(), Base64.NO_WRAP | Base64.URL_SAFE);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private String key(String id) { return digest(scope, id); }

    void mail(String id, Mail value) {
        String key = key(id);
        store.edit().putString(key, value.name()).putLong(key + ".sentAt", System.currentTimeMillis()).apply();
    }

    void account(String id, String status) {
        String key = key(id);
        String value = "ACTIVE".equals(status) || "NONE".equals(status) || "DISABLED".equals(status)
                ? status : "UNKNOWN";
        store.edit().putString(key + ".account", value).putLong(key + ".checkedAt", System.currentTimeMillis()).apply();
    }

    Mail mail(String id) {
        try { return Mail.valueOf(store.getString(key(id), Mail.UNKNOWN.name())); }
        catch (IllegalArgumentException invalid) { return Mail.UNKNOWN; }
    }

    private String at(String key) {
        long when = store.getLong(key, 0);
        return when == 0 ? "" : " · " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(new Date(when));
    }

    String mailLabel(String id) {
        return "Thư gần nhất trên máy này · " + mail(id).label + at(key(id) + ".sentAt");
    }

    String accountLabel(String id) {
        String key = key(id);
        String label;
        switch (store.getString(key + ".account", "")) {
            case "ACTIVE": label = "Đang hoạt động"; break;
            case "NONE": label = "Chưa cấp"; break;
            case "DISABLED": label = "Đã khóa"; break;
            case "UNKNOWN": label = "Chưa xác nhận"; break;
            default: label = "Chưa kiểm tra";
        }
        return "Tài khoản · " + label + at(key + ".checkedAt");
    }

    static Mail registration(JsonObject response) {
        return registration(response == null ? null : response.get("invitation_status"));
    }

    static Mail registration(JsonElement status) {
        if (status == null || !status.isJsonPrimitive() || !status.getAsJsonPrimitive().isString())
            return Mail.UNCONFIRMED;
        switch (status.getAsString()) {
            case "sent": return Mail.SENT;
            case "mail_failed": return Mail.FAILED;
            case "no_email": return Mail.NO_EMAIL;
            case "invalid_dob": return Mail.NO_DOB;
            case "conflict": return Mail.CONFLICT;
            case "not_configured": return Mail.NOT_CONFIGURED;
            case "failed": return Mail.PROVISION_FAILED;
            default: return Mail.UNCONFIRMED;
        }
    }

    static Mail receipt(Response<JsonObject> response) {
        if (response == null) return Mail.UNCONFIRMED;
        if (!response.isSuccessful()) {
            String code = ApiError.code(response);
            if ("EMAIL_NOT_CONFIGURED".equals(code)) return Mail.NOT_CONFIGURED;
            if ("EMAIL_SEND_FAILED".equals(code)) return Mail.FAILED;
            if (response.code() == 404 || response.code() == 405) return Mail.UNSUPPORTED;
            return response.code() >= 400 && response.code() < 500 && response.code() != 408
                    ? Mail.FAILED : Mail.UNCONFIRMED;
        }
        JsonObject body = response.body();
        JsonElement sent = body == null ? null : body.get("sent");
        if (sent == null || !sent.isJsonPrimitive() || !sent.getAsJsonPrimitive().isBoolean()
                || (body.has("error") && !body.get("error").isJsonNull())) return Mail.UNCONFIRMED;
        return sent.getAsBoolean() ? Mail.SENT : Mail.FAILED;
    }
}
