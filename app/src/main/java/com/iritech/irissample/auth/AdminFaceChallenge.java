package com.iritech.irissample.auth;

import java.util.Objects;

/** No session credentials are published by this pending authentication state. */
public final class AdminFaceChallenge {
    private final LoginResponse initial;
    private final long deadline;
    public AdminFaceChallenge(LoginResponse initial, long nowMillis) {
        if (initial == null || !initial.requiresFaceVerification || !staff(initial) || initial.student != null
                || blank(initial.faceVerifyToken) || initial.expiresIn <= 0 || !"Bearer".equalsIgnoreCase(initial.tokenType)
                || !blank(initial.accessToken) || !blank(initial.refreshToken))
            throw new IllegalArgumentException("Invalid face challenge");
        this.initial = initial;
        this.deadline = nowMillis + initial.expiresIn * 1000L;
    }
    public boolean expired(long nowMillis) { return nowMillis >= deadline; }
    String authorization() { return "Bearer " + initial.faceVerifyToken; }
    public boolean accepts(LoginResponse result, long nowMillis) {
        return !expired(nowMillis) && result != null && staff(result) && result.student == null
                && !result.requiresFaceVerification && Boolean.TRUE.equals(result.verified) && Boolean.TRUE.equals(result.matched)
                && "MATCHED".equals(result.status) && "r50".equals(result.model)
                && Objects.equals(initial.admin.adminId, result.adminId)
                && Objects.equals(initial.admin.adminId, result.admin.adminId)
                && Objects.equals(initial.admin.email, result.admin.email) && Objects.equals(initial.admin.role, result.admin.role)
                && !blank(result.accessToken) && !blank(result.refreshToken)
                && !initial.faceVerifyToken.equals(result.accessToken) && !initial.faceVerifyToken.equals(result.refreshToken)
                && "Bearer".equalsIgnoreCase(result.tokenType) && result.expiresIn > 0;
    }
    private static boolean staff(LoginResponse value) {
        return value.admin != null && !blank(value.admin.adminId) && !blank(value.admin.email)
                && !blank(value.admin.fullName) && ("ADMIN".equals(value.admin.role) || "SUPER_ADMIN".equals(value.admin.role));
    }
    private static boolean blank(String text) { return text == null || text.trim().isEmpty(); }
}
