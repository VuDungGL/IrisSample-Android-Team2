package com.iritech.irissample;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.iritech.irissample.sync.model.FaceIdentifyResponse;
import org.junit.Test;
import static org.junit.Assert.*;

public class R50ServerResponseTest {
    @Test public void createdAndAlreadyExistsKeepOfficialIdentityAndOriginalTimes() {
        for (String status : new String[]{"created","already_exists"}) {
            FaceIdentifyResponse r = new Gson().fromJson(R50ContractFixtures.identify(status), FaceIdentifyResponse.class);
            assertTrue(r.validFor("QA-C1")); assertEquals("QA-S1", r.student_id);
            assertEquals("09:05:00", r.checkin_time); assertEquals("2026-12-27", r.checkin_date);
        }
    }
    @Test public void inconsistentIdentityTimeModelOrStatusIsRejected() {
        for (int change = 0; change < 8; change++) {
            FaceIdentifyResponse r = new Gson().fromJson(R50ContractFixtures.identify("created"), FaceIdentifyResponse.class);
            if (change == 0) r.subject_id = "other"; if (change == 1) r.checkin.student_id = "other";
            if (change == 2) r.checkin.checkin_time = "09:06:00"; if (change == 3) r.created = false;
            if (change == 4) r.model = "mbf"; if (change == 5) r.checkin_date = "2026-02-30";
            if (change == 6) r.score = Double.NaN; if (change == 7) r.checkin = null;
            assertFalse("mutation " + change, r.validFor("QA-C1"));
        }
    }
    @Test public void studentAndStaffNullableStatisticsStayNull() {
        StudentSelfApi.Summary student = new Gson().fromJson("{\"student_id\":\"QA-S1\",\"items\":[{\"subject_id\":\"QA-C1\",\"subject_name\":\"QA Course\","
                + "\"total_sessions\":null,\"present_count\":null,\"absent_count\":null,\"attendance_rate\":null}]}", StudentSelfApi.Summary.class);
        assertNull(student.items.get(0).attendance_rate); assertNull(student.items.get(0).present_count);
        ServerCourseSummary staff = new Gson().fromJson("{\"subject_id\":\"QA-C1\",\"total_sessions\":0,\"items\":[{\"student_id\":\"QA-S1\",\"present_count\":0,\"absent_count\":0,\"attendance_rate\":null}]}", ServerCourseSummary.class);
        assertTrue(staff.validFor("QA-C1")); assertEquals("Chưa có tỷ lệ", staff.items.get(0).rateText());
    }
    @Test public void coursesAndHistoryMapAllNewFieldsAndPagination() {
        StudentSelfApi.CoursePage page = new Gson().fromJson("{\"items\":[{\"subject_id\":\"QA-C1\",\"credits\":3,\"description\":\"QA\",\"instructor_name\":\"QA Lecturer\",\"semester_start_date\":\"2026-12-01\",\"semester_end_date\":\"2026-12-31\"}],\"total\":51,\"limit\":50,\"offset\":0,\"has_more\":true}", StudentSelfApi.CoursePage.class);
        assertEquals(51, page.total); assertEquals(50, page.limit); assertTrue(page.has_more);
        assertEquals(Integer.valueOf(3), page.items.get(0).credits); assertEquals("QA", page.items.get(0).description);
        StudentSelfApi.HistoryPage history = new Gson().fromJson("{\"items\":[{\"subject_name\":\"QA Course\",\"checkin_time\":\"09:05:00\"}],\"total\":2,\"limit\":1,\"offset\":1,\"has_more\":false}", StudentSelfApi.HistoryPage.class);
        assertEquals(1, history.offset); assertEquals("QA Course", history.items.get(0).subject_name);
    }
    @Test public void missingOrFractionalStudentCountIsNotAnInventedZero() {
        JsonObject row = new JsonObject(); assertNull(ServerCourseApi.count(row));
        row.addProperty("student_count", 30); assertEquals(Integer.valueOf(30), ServerCourseApi.count(row));
        row.addProperty("student_count", 1.5); assertNull(ServerCourseApi.count(row));
        row.addProperty("student_count", -1); assertNull(ServerCourseApi.count(row));
    }
}
