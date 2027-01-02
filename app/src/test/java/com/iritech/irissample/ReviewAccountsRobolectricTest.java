package com.iritech.irissample;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static com.iritech.irissample.StudentFaceModel.State.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29, application = Application.class)
public class ReviewAccountsRobolectricTest {
    private final Context app = RuntimeEnvironment.getApplication();

    @After public void clearSession() {
        AccessPolicy.clearSession(app);
    }

    // 01 · Theo AppShortcuts.forward, chỉ chuyển đích hợp lệ sau đăng nhập, bỏ thông tin ngoài.
    @Test public void recognizedShortcutForwardsOnlyDestination() {
        for (String target : new String[]{AppShortcuts.COURSES, AppShortcuts.SCHEDULE, AppShortcuts.NEXT_CLASS}) {
            Intent destination = new Intent();
            AppShortcuts.forward(new Intent(target).putExtra("extra", true), destination);
            assertEquals(target, destination.getStringExtra(AppShortcuts.EXTRA));
            assertEquals(1, destination.getExtras().size());
        }
    }

    // 01 · forward không nhận đích từ extras giả khi action rỗng, lạ hoặc thiếu Intent.
    @Test public void ignoreSpoofedShortcut() {
        for (Intent source : new Intent[]{null, new Intent(), new Intent(""),
                new Intent("unknown").putExtra(AppShortcuts.EXTRA, AppShortcuts.COURSES)}) {
            Intent destination = new Intent();
            AppShortcuts.forward(source, destination);
            assertFalse(destination.hasExtra(AppShortcuts.EXTRA));
        }
    }

    // 03 · saveSession và restoreSession phải khôi phục đúng tài khoản khi app mở lại trong hạn.
    @Test public void validSessionRestoresEmail() {
        AccessPolicy.signIn("test@example.invalid");
        AccessPolicy.saveSession(app);
        AccessPolicy.signOut();
        AccessPolicy.restoreSession(app);
        assertEquals("test@example.invalid", AccessPolicy.email());
    }

    // 03 · restoreSession chỉ chấp nhận tuổi từ 0 đến dưới 12 giờ, xóa cả phiên sai đồng hồ.
    @Test public void expiredFutureAndMissingTimesClearSession() {
        SharedPreferences prefs = app.getSharedPreferences("login_session", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        for (long time : new long[]{now - 12L * 3600000, now + 60000, 0}) {
            AccessPolicy.signIn("test@example.invalid");
            prefs.edit().putString("email", AccessPolicy.email()).putLong("signed_in_at", time).apply();
            AccessPolicy.restoreSession(app);
            assertNull(AccessPolicy.email());
            assertTrue(prefs.getAll().isEmpty());
        }
    }

    // 04 · Theo PasswordRecoveryContext.matches, chưa đăng nhập vẫn khôi phục được nếu giữ bộ dữ liệu.
    @Test public void anonymousRecoveryRequiresOriginalMode() {
        assertFalse(PasswordRecoveryContext.matches(app, null));
        Bundle initial = PasswordRecoveryContext.capture(app);
        assertTrue(PasswordRecoveryContext.matches(app, initial));
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(app);
        prefs.setServerMode(!prefs.isServerMode());
        assertFalse(PasswordRecoveryContext.matches(app, initial));
    }

    // 04 · capture lưu cả phiên bản đăng nhập để loại phản hồi cũ khi cùng email đăng nhập lại.
    @Test public void sameEmailNewSessionInvalidatesRecovery() {
        AccessPolicy.signIn("test@example.invalid");
        Bundle initial = PasswordRecoveryContext.capture(app);
        AccessPolicy.signIn("test@example.invalid");
        assertFalse(PasswordRecoveryContext.matches(app, initial));
    }

    // 04 · capture đánh dấu chuyển tài khoản để tránh áp dụng phản hồi lúc đổi chủ.
    @Test public void accountTransitionInvalidatesRecovery() {
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(app);
        prefs.setAccountTransitionPending(false);
        Bundle initial = PasswordRecoveryContext.capture(app);
        prefs.setAccountTransitionPending(true);
        assertFalse(PasswordRecoveryContext.matches(app, initial));
    }

    // 15 · GET trong StudentFaceModel.apply ưu tiên chờ duyệt, yêu cầu cập nhật làm mẫu cũ mất hiệu lực.
    @Test public void pendingReviewTakesPriorityOverOldRegistration() {
        StudentFaceModel model = new StudentFaceModel();
        model.apply(false, 200, "{\"registered\":true,\"pending\":false}");
        assertEquals(REGISTERED, model.state.getValue());
        model.apply(false, 200, "{\"registered\":true,\"pending\":false,\"needs_update\":true}");
        assertEquals(MISSING, model.state.getValue());
        model.apply(false, 200, "{\"registered\":true,\"pending\":true,\"needs_update\":true}");
        assertEquals(PENDING, model.state.getValue());
    }

    // 15 · apply chỉ công nhận POST 202 có pending kiểu boolean để không báo gửi thành công nhầm.
    @Test public void submissionRequiresExplicitPending() {
        StudentFaceModel model = new StudentFaceModel();
        model.apply(true, 202, "{\"pending\":true}");
        assertEquals(PENDING, model.state.getValue());
        model.apply(true, 202, "{\"pending\":\"true\"}");
        assertEquals(ERROR, model.state.getValue());
        model.apply(true, 200, "{\"pending\":true}");
        assertEquals(ERROR, model.state.getValue());
    }

    // 15 · apply yêu cầu đủ hai cờ GET và theo comment phải ẩn nội dung trả về bị lỗi.
    @Test public void invalidResponsesNeverEchoPayload() {
        StudentFaceModel model = new StudentFaceModel();
        for (String body : new String[]{"raw-marker", "", "{\"pending\":false}",
                "{\"pending\":false,\"registered\":1}"}) {
            model.apply(false, 200, body);
            assertEquals(ERROR, model.state.getValue());
            assertFalse(model.error.contains("raw-marker"));
        }
    }

    // 15 · apply phân loại lỗi mạng, quyền, ảnh và giới hạn để người dùng biết nên thử lại hay đổi ảnh.
    @Test public void faceUploadFailuresExplainNextAction() {
        StudentFaceModel model = new StudentFaceModel();
        int[] statuses = {0, 403, 413, 429};
        String[] codes = {"NETWORK", "FORBIDDEN", "PHOTO_TOO_LARGE", "LIMIT"};
        for (int i = 0; i < statuses.length; i++) {
            model.apply(true, statuses[i], "");
            assertEquals(ERROR, model.state.getValue());
            assertEquals(StudentFaceModel.message(codes[i]), model.error);
        }
    }
}
