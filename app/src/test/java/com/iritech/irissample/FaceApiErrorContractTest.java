package com.iritech.irissample;

import com.iritech.irissample.network.FaceApiError;
import org.junit.Test;
import static org.junit.Assert.*;

public class FaceApiErrorContractTest {
    private String error(String code, String details) {
        return "{\"error\":{\"code\":\"" + code + "\",\"message\":\"private diagnostic\",\"details\":" + details + "}}";
    }
    @Test public void qualityReasonsRemainDistinctAndNeverUseFreeText() {
        for (String reason : new String[]{"MASK_DETECTED","FACE_OCCLUDED","BLURRY","SPOOF_DETECTED","FUTURE_REASON"}) {
            FaceApiError e = FaceApiError.parse(422, error("FACE_QUALITY_FAILED", "{\"reason\":\"" + reason + "\"}"));
            assertEquals(reason, e.reason); assertNotNull(e.message()); assertFalse(e.message().contains("private diagnostic"));
        }
        assertNotEquals(FaceApiError.message("FACE_NOT_DETECTED", -1), FaceApiError.message("FACE_QUALITY_FAILED:BLURRY", -1));
    }
    @Test public void unauthorizedAndForbiddenAreDifferentAnd503PreservesFaceServiceCode() {
        assertEquals("UNAUTHORIZED", FaceApiError.parse(401, "{}").code);
        assertEquals("FORBIDDEN", FaceApiError.parse(403, "{}").code);
        assertEquals("NOT_ENROLLED", FaceApiError.parse(403, error("NOT_ENROLLED", "{}")).code);
        assertEquals("FACE_SERVICE_ERROR", FaceApiError.parse(503, error("FACE_SERVICE_ERROR", "{}")).code);
        assertEquals("SERVICE_UNAVAILABLE", FaceApiError.parse(503, "{}").code);
    }
    @Test public void attemptsAreOptionalFiniteIntegersWithinServerLimit() {
        for (int n = 0; n <= 5; n++) assertEquals(n, FaceApiError.parse(422,
                error("FACE_NOT_MATCHED", "{\"attempts_left\":" + n + "}")).attemptsLeft);
        for (String value : new String[]{"-1","6","1.5","null","\"2\""})
            assertEquals(-1, FaceApiError.parse(422, error("FACE_NOT_MATCHED", "{\"attempts_left\":" + value + "}")).attemptsLeft);
        assertEquals("TOO_MANY_ATTEMPTS", FaceApiError.parse(429, "{}").code);
    }
    @Test public void timeoutAndMalformedResponsesNeverMeanAttendanceSuccess() {
        assertEquals("RESULT_UNKNOWN", FaceApiError.parse(0, "").code);
        assertEquals("INVALID_RESPONSE", FaceApiError.parse(200, "not-json").code);
        assertTrue(FaceApiError.message("RESULT_UNKNOWN", -1).contains("lịch sử"));
    }
    @Test public void ticketRegistrationAndClassWindowCodesAreRetained() {
        for (String code : new String[]{"TICKET_EXPIRED","QR_EXPIRED","FACE_NOT_REGISTERED","FACE_ALREADY_REGISTERED","NOT_CLASS_TIME","MULTIPLE_FACES"})
            assertEquals(code, FaceApiError.parse(410, error(code, "{}")).code);
    }
}
