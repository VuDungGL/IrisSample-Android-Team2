package com.iritech.irissample;

import android.app.Application;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Transport/state-only contract tests; no database, camera, biometric input or live Server. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class, manifest = Config.NONE)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
public class QrResponseContractRobolectricTest {
    private JSONObject session() throws Exception {
        return new JSONObject("{\"qr_session_id\":\"QA-session\",\"subject_id\":\"QA-course\","
                + "\"subject_name\":\"QA Course\",\"code\":\"IRIQR1.synthetic\",\"expires_at\":\"2026-12-27T09:00:00Z\","
                + "\"checked_in\":0,\"enrolled\":0,\"rotate_seconds\":15,\"refresh_in\":8.25,\"recent\":[]}");
    }
    private JSONObject scan() throws Exception {
        return new JSONObject("{\"subject_id\":\"QA-course\",\"subject_name\":\"QA Course\",\"ticket\":\"qa-ticket\","
                + "\"ticket_seconds\":120,\"already_checked_in\":false}");
    }
    private JSONObject receipt(String status) throws Exception {
        return new JSONObject("{\"subject_id\":\"QA-course\",\"subject_name\":\"QA Course\",\"status\":\"" + status
                + "\",\"checkin_date\":\"2026-12-27\",\"checkin_time\":\"08:05:00\"}");
    }
    @Test public void officialZeroCountsAndFractionalRefreshRemainValid() throws Exception {
        assertTrue(QrResponseContract.session(session(), "QA-course", null));
        assertTrue(QrResponseContract.session(session().put("refresh_in", 0), "QA-course", "QA-session"));
    }
    @Test public void missingSessionFieldsNeverBecomeZeroCountsOrDefaultRotation() throws Exception {
        for (String key : new String[]{"qr_session_id","subject_id","subject_name","code","expires_at",
                "checked_in","enrolled","rotate_seconds","refresh_in","recent"}) {
            JSONObject response = session(); response.remove(key);
            assertFalse(key, QrResponseContract.session(response,"QA-course",null));
        }
        assertFalse(QrResponseContract.session(null,"QA-course",null));
    }
    @Test public void invalidNumericCountsAndTimingsCannotBeCoerced() throws Exception {
        for (Object bad : new Object[]{"0", -1, .5, true, JSONObject.NULL})
            assertFalse(QrResponseContract.session(session().put("checked_in",bad),"QA-course",null));
        for (Object bad : new Object[]{"15", 0, -1, 1.5})
            assertFalse(QrResponseContract.session(session().put("rotate_seconds",bad),"QA-course",null));
        for (Object bad : new Object[]{"8", -1, 3e20})
            assertFalse(QrResponseContract.session(session().put("refresh_in",bad),"QA-course",null));
        assertThrows(org.json.JSONException.class, () -> session().put("refresh_in", Double.POSITIVE_INFINITY));
    }
    @Test public void responsesCannotSwitchCourseOrQrSession() throws Exception {
        assertFalse(QrResponseContract.session(session(),"OTHER",null));
        assertFalse(QrResponseContract.session(session(),"QA-course","OTHER"));
        assertFalse(QrResponseContract.session(session().put("code","OLD_PROTOCOL"),"QA-course",null));
    }
    @Test public void recentListRequiresDocumentedFieldsAndAtMostFiveRows() throws Exception {
        JSONObject row = new JSONObject("{\"student_id\":\"QA-S1\",\"full_name\":\"QA\",\"checkin_time\":\"08:05:00\"}");
        JSONArray recent = new JSONArray();
        for (int i=0;i<5;i++) recent.put(row);
        assertTrue(QrResponseContract.session(session().put("recent",recent),"QA-course",null));
        recent.put(row); assertFalse(QrResponseContract.session(session().put("recent",recent),"QA-course",null));
        assertFalse(QrResponseContract.session(session().put("recent",new JSONArray().put(new JSONObject())),"QA-course",null));
    }
    @Test public void scanRequiresExactNumericTtlAndBooleanAlreadyFlag() throws Exception {
        assertTrue(QrResponseContract.scan(scan()));
        for(Object bad:new Object[]{"120",120.5,121,0,-1,JSONObject.NULL})
            assertFalse(QrResponseContract.scan(scan().put("ticket_seconds",bad)));
        assertFalse(QrResponseContract.scan(scan().put("already_checked_in","false")));
        assertFalse(QrResponseContract.scan(null));
    }
    @Test public void malformedScanNeverPreparesATicket() throws Exception {
        QrScanActivity.Flow flow = new QrScanActivity.Flow();
        flow.scanned(scan().put("ticket_seconds","120"));
        assertNull(flow.ticket); assertNotNull(flow.message); assertEquals(0,flow.deadline);
    }
    @Test public void receiptRejectsWrongOwnerInvalidCalendarAndInvalidTime() throws Exception {
        assertFalse(QrResponseContract.receipt(receipt("created"),"OTHER"));
        assertFalse(QrResponseContract.receipt(receipt("created").put("checkin_date","2026-02-30"),"QA-course"));
        assertFalse(QrResponseContract.receipt(receipt("created").put("checkin_time","25:00:00"),"QA-course"));
        assertFalse(QrResponseContract.receipt(receipt("created").put("checkin_time",805),"QA-course"));
        assertFalse(QrResponseContract.receipt(receipt("pending"),"QA-course"));
        assertFalse(QrResponseContract.receipt(null,"QA-course"));
    }
    @Test public void alreadyExistingReceiptKeepsOfficialDateAndTime() throws Exception {
        QrScanActivity.Flow flow = new QrScanActivity.Flow(); flow.scanned(scan());
        flow.success(receipt("already_exists"));
        assertTrue(flow.already); assertEquals("2026-12-27",flow.date); assertEquals("08:05:00",flow.time); assertNull(flow.ticket);
    }
    @Test public void invalidReceiptNeverPublishesSuccessTime() throws Exception {
        QrScanActivity.Flow flow = new QrScanActivity.Flow(); flow.scanned(scan());
        flow.success(receipt("created").put("checkin_date","invalid"));
        assertNull(flow.time); assertNull(flow.date); assertNull(flow.ticket); assertNotNull(flow.message);
    }
    @Test public void qrCheckinRequiresConsistentHttpAndBodyStatus() throws Exception {
        assertTrue(QrResponseContract.checkinStatus(201,receipt("created")));
        assertTrue(QrResponseContract.checkinStatus(200,receipt("already_exists")));
        assertFalse(QrResponseContract.checkinStatus(200,receipt("created")));
        assertFalse(QrResponseContract.checkinStatus(201,receipt("already_exists")));
        assertFalse(QrResponseContract.checkinStatus(202,receipt("created")));
        String[] error = new String[1];
        QrApi.parseCheckin(200,receipt("created").toString(),(data,code,attempts)->{assertNull(data);error[0]=code;});
        assertEquals("INVALID_RESPONSE",error[0]);
    }
    @Test public void qrCheckinStillPropagatesStructuredServerErrors() {
        String[] error = new String[1];
        QrApi.parseCheckin(410,"{\"error\":{\"code\":\"TICKET_EXPIRED\"}}",(data,code,attempts)->{
            assertNull(data);error[0]=code;
        });
        assertEquals("TICKET_EXPIRED",error[0]);
    }
}
