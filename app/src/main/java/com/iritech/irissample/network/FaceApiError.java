package com.iritech.irissample.network;

/** Business decisions use status/code/reason, never the server's free-text message. */
public final class FaceApiError {
    public final int status, attemptsLeft;
    public final String code, reason;
    private FaceApiError(int status, String code, String reason, int attempts) {
        this.status = status; this.code = code; this.reason = reason; this.attemptsLeft = attempts;
    }
    public static FaceApiError parse(int status, String body) {
        ApiError.Parsed parsed = ApiError.parse(body);
        String code = parsed.code, reason = "";
        int attempts = -1;
        if (parsed.details != null) {
            try {
                com.google.gson.JsonElement value = parsed.details.get("reason");
                if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) reason = value.getAsString();
                value = parsed.details.get("attempts_left");
                if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                    double number = value.getAsDouble();
                    if (number >= 0 && number <= 5 && number == Math.rint(number)) attempts = (int) number;
                }
            } catch (RuntimeException invalidOptionalHint) { attempts = -1; }
        }
        if (status == 401) code = "UNAUTHORIZED";
        else if (status == 403 && !"NOT_ENROLLED".equals(code)) code = "FORBIDDEN";
        else if (status == 429) code = "TOO_MANY_ATTEMPTS";
        else if (status == 503 && code.isEmpty()) code = "SERVICE_UNAVAILABLE";
        else if (code.isEmpty()) code = status == 0 ? "RESULT_UNKNOWN" : "INVALID_RESPONSE";
        return new FaceApiError(status, code, reason, attempts);
    }
    public String key() { return "FACE_QUALITY_FAILED".equals(code) ? code + ":" + reason : code; }
    public String message() { return message(key(), attemptsLeft); }
    public static String message(String key, int attempts) {
        if (key != null && key.startsWith("FACE_QUALITY_FAILED:")) {
            switch (key.substring(key.indexOf(':') + 1)) {
                case "MASK_DETECTED": return "Hãy tháo khẩu trang và chụp lại khuôn mặt.";
                case "FACE_OCCLUDED": return "Khuôn mặt đang bị che khuất. Hãy để rõ toàn bộ khuôn mặt.";
                case "BLURRY": return "Ảnh bị mờ. Hãy giữ yên và chụp lại ở nơi đủ sáng.";
                case "SPOOF_DETECTED": return "Chưa xác nhận được người thật. Hãy thực hiện lại xác thực trực tiếp.";
                default: return "Ảnh chưa đạt chất lượng. Hãy chụp lại khuôn mặt rõ nét, không bị che khuất.";
            }
        }
        switch (key == null ? "" : key) {
            case "FACE_QUALITY_FAILED": return "Ảnh chưa đạt chất lượng. Hãy chụp lại khuôn mặt rõ nét.";
            case "FACE_NOT_DETECTED": return "Không phát hiện khuôn mặt. Hãy nhìn vào camera và chụp lại.";
            case "MULTIPLE_FACES": return "Ảnh có nhiều khuôn mặt. Chỉ để một người trong khung hình.";
            case "FACE_NOT_MATCHED": return "Khuôn mặt không khớp. " + (attempts == 0 ? "Đã hết lượt thử; hãy liên hệ giảng viên."
                    : "Hãy xác thực lại." + (attempts > 0 ? " Bạn còn " + attempts + " lượt." : ""));
            case "FACE_SERVICE_ERROR":
            case "SERVICE_UNAVAILABLE": return "Dịch vụ nhận diện tạm thời không khả dụng. Hãy thử lại sau.";
            case "FORBIDDEN": return "Tài khoản không có quyền thực hiện thao tác này.";
            case "UNAUTHORIZED": return "Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.";
            case "RESULT_UNKNOWN": return "Chưa xác nhận được kết quả do mất kết nối. Hãy kiểm tra lịch sử trên máy chủ trước khi thực hiện lại.";
            default: return null;
        }
    }
}
