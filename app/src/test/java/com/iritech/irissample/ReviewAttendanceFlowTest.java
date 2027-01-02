package com.iritech.irissample;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.SystemClock;
import com.iritech.irissample.database.face.FaceDatabase;
import java.util.Random;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29, application = android.app.Application.class)
public class ReviewAttendanceFlowTest {
    private Context context;

    private JSONObject scan(int seconds) throws Exception {
        return new JSONObject().put("subject_id", "C").put("subject_name", "Demo")
                .put("ticket", "fixture").put("ticket_seconds", seconds).put("already_checked_in", false);
    }

    // 18. Flow.scanned nhận cả hai biên và tính hạn theo đồng hồ đơn điệu để không hết hạn sớm.
    @Test public void ticketBoundsUseElapsedTime() throws Exception {
        for (int seconds : new int[]{1, 120}) {
            QrScanActivity.Flow flow = new QrScanActivity.Flow();
            long start = SystemClock.elapsedRealtime();
            flow.scanned(scan(seconds));
            assertNotNull(flow.ticket);
            assertTrue(flow.deadline >= start + seconds * 1000L);
            assertTrue(flow.deadline <= SystemClock.elapsedRealtime() + seconds * 1000L);
            assertNull(flow.message);
        }
    }

    // 18. Flow.scanned phải bỏ vé cũ khi thời hạn sai để không tái sử dụng vé ngoài khoảng.
    @Test public void invalidLifetimeDiscardsExistingTicket() throws Exception {
        for (int seconds : new int[]{-1, 0, 121}) {
            QrScanActivity.Flow flow = new QrScanActivity.Flow();
            flow.scanned(scan(60));
            flow.scanned(scan(seconds));
            assertNull(flow.ticket);
            assertNotNull(flow.message);
        }
    }

    // 18. Theo missing và scanned, dữ liệu thiếu hoặc sai kiểu không đủ để mở camera.
    @Test public void invalidScanPayloadCannotBecomeReady() throws Exception {
        for (JSONObject data : new JSONObject[]{scan(60).put("subject_id", JSONObject.NULL),
                scan(60).put("subject_name", " "), scan(60).put("ticket", 1),
                scan(60).put("already_checked_in", "false"), new JSONObject()}) {
            QrScanActivity.Flow flow = new QrScanActivity.Flow();
            flow.scanned(data);
            assertNull(flow.ticket);
            assertNotNull(flow.message);
        }
    }

    // 18. Flow.success đối chiếu mã môn để không hiển thị biên nhận lớp khác.
    @Test public void receiptForOtherCourseIsRejected() throws Exception {
        QrScanActivity.Flow flow = new QrScanActivity.Flow();
        flow.scanned(scan(30));
        flow.success(scan(30).put("subject_id", "OTHER").put("status", "created")
                .put("checkin_time", "10:00").put("checkin_date", "2026-01-01"));
        assertNull(flow.ticket);
        assertNull(flow.time);
        assertNotNull(flow.message);
    }

    // 18. Flow.success phân biệt bản ghi mới với bản đã có và thu hồi vé sau cả hai.
    @Test public void receiptStatusAndTicketConsumption() throws Exception {
        for (String status : new String[]{"created", "already_exists"}) {
            QrScanActivity.Flow flow = new QrScanActivity.Flow();
            flow.scanned(scan(30));
            flow.success(scan(30).put("status", status).put("checkin_time", "10:00")
                    .put("checkin_date", "2026-01-01"));
            assertEquals("already_exists".equals(status), flow.already);
            assertEquals("10:00", flow.time);
            assertNull(flow.ticket);
            assertNull(flow.message);
        }
    }

    private SQLiteDatabase fixture() {
        context = RuntimeEnvironment.getApplication();
        FaceDatabase.closeInstance();
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
        context.getSharedPreferences("attendance_sync_preferences", 0).edit().clear().commit();
        AccessPolicy.signOut();
        AuthorizedTestSession.start(context);
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        helper.createSubject("DEMO", "Demo", null, helper.getAdminIdByEmail(AccessPolicy.email()), null);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.execSQL("INSERT INTO students(student_id,full_name) VALUES('S1','Demo')");
        db.execSQL("INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES('S1','DEMO','Enrolled')");
        return db;
    }

    @After public void cleanup() {
        if (context == null) return;
        AccessPolicy.signOut();
        FaceDatabase.closeInstance();
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
    }

    // 17, 19. recordReceipt chặn trùng ca, draw chỉ chọn người có mặt và mark bỏ kết quả sai ca.
    @Test public void staleSpotCheckCannotChangePendingOrDuplicateAttendance() {
        SQLiteDatabase db = fixture();
        Random random = new Random(7);
        assertEquals(0, SpotCheckStore.draw(context, "DEMO", 1, random));
        assertNotNull(AttendanceRecorder.recordReceipt(context, "S1", "DEMO"));
        assertNull(AttendanceRecorder.recordReceipt(context, "S1", "DEMO"));
        assertEquals(0, SpotCheckStore.draw(context, "DEMO", 0, random));
        assertEquals(1, SpotCheckStore.draw(context, "DEMO", 2, random));
        assertFalse(SpotCheckStore.mark(context, "DEMO", "S1", SpotCheckStore.MISSING,
                SpotCheckStore.BY_HAND, null));
        SpotCheckStore.Item item = SpotCheckStore.items(db, "DEMO").get(0);
        assertEquals(SpotCheckStore.PENDING, item.result);
        assertTrue(SpotCheckStore.mark(context, "DEMO", "S1", SpotCheckStore.MISSING,
                SpotCheckStore.BY_HAND, item.slot));
        assertEquals(SpotCheckStore.MISSING, SpotCheckStore.items(db, "DEMO").get(0).result);
        assertNull(AttendanceRecorder.recordReceipt(context, "S1", "DEMO"));
    }

    // 19. Theo SpotCheckStore.writable, mất phiên phải chặn cả rút thăm lẫn ghi nhận kết quả.
    @Test public void signedOutSessionCannotDrawOrMark() {
        fixture();
        AccessPolicy.signOut();
        assertThrows(SecurityException.class, () -> SpotCheckStore.draw(context, "DEMO", 1, new Random(7)));
        assertThrows(SecurityException.class, () -> SpotCheckStore.mark(context, "DEMO", "S1",
                SpotCheckStore.PRESENT, SpotCheckStore.BY_HAND, null));
    }
}
