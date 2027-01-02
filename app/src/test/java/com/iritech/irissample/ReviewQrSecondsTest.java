package com.iritech.irissample;

import android.os.SystemClock;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29, application = android.app.Application.class)
public class ReviewQrSecondsTest {
    // 18. Giữ các trường khác hợp lệ để chỉ kiểm tra thời hạn vé.
    private JSONObject scan(Object seconds) throws Exception {
        return new JSONObject().put("subject_id", "C").put("subject_name", "Demo")
                .put("ticket", "fixture").put("ticket_seconds", seconds).put("already_checked_in", false);
    }

    // 18. Cả số nguyên và chuỗi chữ số phải cho đúng hạn ở hai biên.
    @Test public void integerAndDigitStringLifetimesSetDeadline() throws Exception {
        for (Object value : new Object[]{1, 120, 60L, "1", "120", "0060"}) {
            QrScanActivity.Flow flow = new QrScanActivity.Flow();
            long duration = Integer.parseInt(value.toString()) * 1000L;
            long start = SystemClock.elapsedRealtime();
            flow.scanned(scan(value));
            assertEquals("fixture", flow.ticket);
            assertNull(flow.message);
            assertTrue(flow.deadline >= start + duration);
            assertTrue(flow.deadline <= SystemClock.elapsedRealtime() + duration);
        }
    }

    // 18. Phản hồi sai phải hủy cả vé trước để tránh dùng lại vé cũ.
    private void assertRejected(Object... values) throws Exception {
        for (Object value : values) {
            QrScanActivity.Flow flow = new QrScanActivity.Flow();
            flow.scanned(scan(60));
            assertNotNull(flow.ticket);
            flow.scanned(scan(value));
            assertNull(String.valueOf(value), flow.ticket);
            assertNotNull(flow.message);
        }
    }

    // 18. Cắt phần lẻ hoặc ép kiểu có thể biến thời hạn sai thành số giây hợp lệ.
    @Test public void rejectsFractionsAndNonDigitFormats() throws Exception {
        assertRejected(1.5, 120.5, 60.0, "1.5", "60.0", "1e2", "+1", " 1", "1 ", "1x", "");
    }

    // 18. Trường thiếu hoặc sai kiểu không đủ để cấp vé.
    @Test public void rejectsMissingNullAndWrongTypes() throws Exception {
        assertRejected(null, JSONObject.NULL, true, false, new JSONObject(), new JSONArray());
    }

    // 18. Ép số lớn về int có thể biến 4294967297 thành 1 giây.
    @Test public void rejectsOutOfRangeAndOverflow() throws Exception {
        assertRejected(-1, 0, 121, "-1", "0", "121", 4294967297L, "4294967297",
                "999999999999999999999999999999");
    }
}
