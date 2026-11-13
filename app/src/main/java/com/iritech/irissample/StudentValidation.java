package com.iritech.irissample;

import java.util.regex.Pattern;

/** Shared optional contact rules for forms, CSV and persistence. */
public final class StudentValidation {
    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@"
            + "[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+");
    private StudentValidation() {}
    public static String emailError(String value) {
        String email = value == null ? "" : value.trim();
        return email.isEmpty() || (email.length() <= 254 && EMAIL.matcher(email).matches())
                ? null : "Email không hợp lệ. Vui lòng nhập dạng ten@example.com";
    }
    public static String phoneError(String value) {
        String phone = value == null ? "" : value.trim();
        return phone.isEmpty() || phone.matches("[0-9]+")
                ? null : "Số điện thoại chỉ được chứa chữ số (0–9)";
    }
    public static void requireValid(String id, String name, String email, String phone) {
        if (id == null || id.trim().isEmpty() || name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Vui lòng nhập mã sinh viên và họ tên");
        String error = emailError(email);
        if (error == null) error = phoneError(phone);
        if (error != null) throw new IllegalArgumentException(error);
    }
}
