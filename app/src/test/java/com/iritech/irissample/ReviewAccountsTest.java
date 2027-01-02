package com.iritech.irissample;

import com.google.gson.JsonObject;
import com.iritech.irissample.auth.StudentIdentity;
import okhttp3.Request;
import okio.Buffer;
import org.junit.Test;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static com.iritech.irissample.AccessPolicy.Action.*;
import static com.iritech.irissample.AccessPolicy.Decision.*;
import static org.junit.Assert.*;

public class ReviewAccountsTest {
    private StudentIdentity identity() {
        StudentIdentity user = new StudentIdentity();
        user.role = "STUDENT";
        user.accountId = "A";
        user.studentId = "S";
        user.fullName = "Test";
        user.email = "test@example.invalid";
        return user;
    }

    // 02 · StudentIdentity.matches cho đổi tên hiển thị nhưng phải nhận ra việc đổi chủ phiên.
    @Test public void renameKeepsIdentityButChangingAccountDoesNot() {
        StudentIdentity original = identity(), current = identity();
        current.fullName = "Updated";
        assertTrue(original.matches(current));
        current.accountId = "B";
        assertFalse(original.matches(current));
        assertFalse(original.matches(null));
    }

    // 02 · isValid yêu cầu mã, tên và đúng vai trò để tránh nhận hồ sơ thiếu hoặc nhầm giảng viên.
    @Test public void incompleteOrStaffResponseCannotIdentifyStudent() {
        StudentIdentity user = identity();
        user.studentId = null;
        assertFalse(user.isValid());
        user = identity();
        user.fullName = "  ";
        assertFalse(user.isValid());
        user = identity();
        user.role = "ADMIN";
        assertFalse(user.isValid());
    }

    // 03 · AccessPolicy.decide từ chối vai trò lạ và hành động thiếu kể cả khi có quyền sở hữu.
    @Test public void unknownStaffAccessFailsClosed() {
        for (String role : new String[]{null, "", "STUDENT", "admin", "other"})
            assertEquals(DENY, AccessPolicy.decide(role, ATTENDANCE, true));
        assertEquals(DENY, AccessPolicy.decide("SUPER_ADMIN", null, true));
    }

    // 03 · decide trả OWN_ONLY để lớp gọi kiểm tra phạm vi môn, không cấp quyền toàn cục.
    @Test public void classroomScopeRemainsExplicit() {
        for (boolean owned : new boolean[]{true, false}) {
            assertEquals(OWN_ONLY, AccessPolicy.decide("ADMIN", STUDENT_IMPORT, owned));
            assertEquals(OWN_ONLY, AccessPolicy.decide("ADMIN", ATTENDANCE, owned));
            assertEquals(ALLOW, AccessPolicy.decide("SUPER_ADMIN", ATTENDANCE, owned));
        }
    }

    // 05 · decide phân biệt xem hồ sơ cá nhân và quản lý tài khoản giảng viên để tránh cấp thừa quyền.
    @Test public void ownProfileDoesNotGrantStaffManagement() {
        assertEquals(ALLOW, AccessPolicy.decide("ADMIN", PROFILE, false));
        assertEquals(DENY, AccessPolicy.decide("ADMIN", ADMIN_MANAGE, true));
        assertEquals(ALLOW, AccessPolicy.decide("SUPER_ADMIN", ADMIN_MANAGE, false));
    }

    // 12 · isValidDob dùng lịch nghiêm ngặt và giới hạn năm, cần phân biệt năm nhuận thế kỷ.
    @Test public void calendarAndYearBoundaries() {
        for (String date : new String[]{"1/1/1900", "29-02-2000", "31/12/2100"})
            assertTrue(StudentDobPassword.isValidDob(date));
        for (String date : new String[]{null, " ", "31/12/1899", "01/01/2101", "29/02/1900",
                "29/02/2100", "31/04/2020", "00/01/2020", "1/13/2020"})
            assertFalse(StudentDobPassword.isValidDob(date));
    }

    // 12 · passwordFromDob chuẩn hóa ngày tháng một chữ số để hai kiểu nhập cho cùng kết quả.
    @Test public void paddedAndUnpaddedDatesAgree() {
        String result = StudentDobPassword.passwordFromDob("1-3-2000");
        assertNotNull(result);
        assertEquals(8, result.length());
        assertTrue(result.equals(StudentDobPassword.passwordFromDob("01/03/2000")));
    }

    private String invitation(String status) {
        JsonObject response = new JsonObject();
        response.addProperty("invitation_status", status);
        return StudentInvitation.message(response);
    }

    // 12 · StudentInvitation.message tách lỗi cấu hình và lỗi gửi để không báo nhầm đã gửi.
    @Test public void distinguishMailOutcomes() {
        assertEquals(StudentInvitation.SENT, invitation("sent"));
        assertTrue(invitation("mail_failed").contains("gửi email lỗi"));
        assertTrue(invitation("not_configured").contains("chưa cấu hình"));
        assertTrue(invitation("failed").contains("kiểm tra tài khoản"));
    }

    // 12 · Các nhánh kiểm tra dữ liệu trong message hướng dẫn bổ sung hồ sơ hoặc xử lý trùng.
    @Test public void distinguishProvisioningProblems() {
        assertEquals(StudentInvitation.NO_DOB, invitation("invalid_dob"));
        assertEquals(StudentInvitation.NO_EMAIL, invitation("no_email"));
        assertTrue(invitation("conflict").contains("đã tồn tại"));
    }

    // 12 · Comment tương thích máy chủ cũ của message chỉ áp dụng khi thiếu trường trạng thái.
    @Test public void absentAndMalformedInvitationStatusesDiffer() {
        JsonObject response = new JsonObject();
        assertEquals(ServerFaceRequest.REGISTRATION_SUCCESS, StudentInvitation.message(null));
        assertEquals(ServerFaceRequest.REGISTRATION_SUCCESS, StudentInvitation.message(response));
        response.addProperty("invitation_status", true);
        assertEquals(StudentInvitation.UNCONFIRMED, StudentInvitation.message(response));
        for (String value : new String[]{null, "", "unknown"})
            assertEquals(StudentInvitation.UNCONFIRMED, invitation(value));
    }

    private StudentSelfApi api() {
        return new Retrofit.Builder().baseUrl("https://example.invalid/")
                .addConverterFactory(GsonConverterFactory.create()).build().create(StudentSelfApi.class);
    }

    // 13 · @Query history bỏ lọc null, giữ mã môn có ký tự đặc biệt và vị trí trang tiếp.
    @Test public void historyFilterDoesNotInjectQueryFields() {
        assertEquals("https://example.invalid/api/v1/student/me/history?offset=0",
                api().history(0, null).request().url().toString());
        String filter = "A+B & C";
        okhttp3.HttpUrl url = api().history(20, filter).request().url();
        assertEquals(filter, url.queryParameter("subject_id"));
        assertEquals("20", url.queryParameter("offset"));
        assertEquals(2, url.querySize());
    }

    // 13 · @Headers summary yêu cầu số liệu theo buổi đã ghi nhận để tránh nhầm mẫu số.
    @Test public void summaryUsesRecordedBasis() {
        assertEquals("recorded", api().summary().request().header("X-Attendance-Basis"));
    }

    // 13 · Theo mô tả StudentSelfApi, PATCH liên hệ dựa vào phiên, không gửi mã hay quyền.
    @Test public void updateContactOnlySendsProvidedContactFields() throws Exception {
        Request request = api().updateContact(new StudentSelfApi.Contact("test@example.invalid", null)).request();
        assertEquals("PATCH", request.method());
        assertEquals("/api/v1/student/me", request.url().encodedPath());
        Buffer buffer = new Buffer();
        request.body().writeTo(buffer);
        assertEquals("{\"email\":\"test@example.invalid\"}", buffer.readUtf8());
    }
}
