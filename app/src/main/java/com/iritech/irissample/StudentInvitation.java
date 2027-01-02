package com.iritech.irissample;

import com.google.gson.JsonObject;

final class StudentInvitation {
    static final String SENT = "Đã tạo tài khoản và gửi email cho sinh viên.";
    static final String UNCONFIRMED = "Đã lưu hồ sơ. Máy chủ chưa xác nhận gửi email. Hãy nhờ quản trị viên kiểm tra.";
    static final String NO_DOB = "Đã lưu hồ sơ. Cần ngày sinh hợp lệ để cấp tài khoản.";
    static final String NO_EMAIL = "Đã lưu hồ sơ. Cần bổ sung email để cấp tài khoản.";
    static final String PENDING = "Đã lưu hồ sơ. Đang yêu cầu cấp tài khoản và gửi email.";
    private StudentInvitation() {}

    static String message(JsonObject result) {
        // Only legacy servers omit this field. Never provision twice on a partial success.
        if (result == null || !result.has("invitation_status")) return ServerFaceRequest.REGISTRATION_SUCCESS;
        switch (InvitationHistory.registration(result)) {
            case SENT: return SENT;
            case FAILED: return "Đã tạo tài khoản nhưng gửi email lỗi. Liên hệ quản trị viên.";
            case NO_DOB: return NO_DOB;
            case NO_EMAIL: return NO_EMAIL;
            case CONFLICT: return "Đã lưu hồ sơ. Tài khoản hoặc email đã tồn tại.";
            case NOT_CONFIGURED: return "Đã lưu hồ sơ. Máy chủ chưa cấu hình gửi email.";
            case PROVISION_FAILED: return "Đã lưu hồ sơ. Hãy nhờ quản trị viên kiểm tra tài khoản.";
            default: return UNCONFIRMED;
        }
    }

    static JsonObject notification(String recipient, String name, String details) {
        JsonObject body = new JsonObject();
        body.addProperty("event", "student_account_created");
        body.addProperty("recipient", recipient);
        body.addProperty("name", name);
        body.addProperty("details", details);
        return body;
    }

    static JsonObject reminder(String recipient) {
        return notification(recipient, "bạn",
                "Hãy đăng nhập IriAegis bằng email nhận thư và mật khẩu hiện tại. "
                        + "Nếu chưa nhận được mật khẩu hoặc không đăng nhập được, hãy liên hệ quản trị viên. "
                        + "Thư này không thay đổi mật khẩu của bạn.");
    }
}
