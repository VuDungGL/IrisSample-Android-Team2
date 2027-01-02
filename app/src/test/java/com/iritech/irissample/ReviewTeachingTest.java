package com.iritech.irissample;

import java.io.BufferedReader;
import java.io.StringReader;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReviewTeachingTest {
    // 06. SmartSchedulePlanner.inSemester tính theo ngày Việt Nam, tránh lệch ngày khi UTC còn hôm trước.
    @Test public void localSemesterIncludesExactlyOneDay() {
        long start = Instant.parse("2026-12-06T17:00:00Z").toEpochMilli();
        String day = "2026-12-07";
        assertFalse(SmartSchedulePlanner.inSemester(day, day, start - 1));
        assertTrue(SmartSchedulePlanner.inSemester(day, day, start));
        assertTrue(SmartSchedulePlanner.inSemester(day, day, start + 86399999L));
        assertFalse(SmartSchedulePlanner.inSemester(day, day, start + 86400000L));
    }

    // 06. inSemester cho phép thiếu mốc nhưng loại kỳ đảo hoặc sai ngày để tránh đếm nhầm.
    @Test public void openSemesterDiffersFromInvalidSemester() {
        long now = Instant.parse("2026-12-07T00:00:00Z").toEpochMilli();
        assertTrue(SmartSchedulePlanner.inSemester(null, "2026-12-07", now));
        assertFalse(SmartSchedulePlanner.inSemester("2026-12-08", null, now));
        assertFalse(SmartSchedulePlanner.inSemester("2026-12-08", "2026-12-07", now));
        assertFalse(SmartSchedulePlanner.inSemester("bad", null, now));
    }

    // 07. Theo quy tắc SubjectValidator, đo mã sau trim và chỉ cho phép dấu nối ở giữa.
    @Test public void subjectIdBoundsAfterTrim() {
        assertTrue(SubjectValidator.isValidSubjectId(" A1 "));
        assertTrue(SubjectValidator.isValidSubjectId(" A_1234567890123456-B "));
        for (String id : new String[]{null, " ", "A", "A_1234567890123456-BC", "A-", "_A", "A B"})
            assertFalse(id, SubjectValidator.isValidSubjectId(id));
    }

    // 07. isValidSubjectName yêu cầu chữ/số, tránh loại tên tiếng Việt hoặc nhận chuỗi trang trí.
    @Test public void subjectNameMustContainTextAtBounds() {
        String hundred = new String(new char[99]).replace('\0','-') + "Đ";
        assertTrue(SubjectValidator.isValidSubjectName(hundred));
        assertTrue(SubjectValidator.isValidSubjectName("Đồ"));
        for (String name : new String[]{null, "  ", "...", " Đ ", hundred + "A"})
            assertFalse(SubjectValidator.isValidSubjectName(name));
    }

    // 07. isValidTimeSlot cho phép bỏ trống nhưng chuyển giờ đã nhập sang AttendanceTimeUtils để kiểm tra.
    @Test public void optionalSlotCannotContainGarbage() {
        assertTrue(SubjectValidator.isValidTimeSlot(null));
        assertTrue(SubjectValidator.isValidTimeSlot("  "));
        assertFalse(SubjectValidator.isValidTimeSlot("???"));
    }

    // 08. ScheduleOverlap chỉ nhận ca trong ngày. Giữ kiểm tra biên giao nhau đúng một phút.
    @Test public void oneMinuteOverlapAndAdjacentClassesOnLastDayOfYear() {
        String day = "2026-12-31";
        String first = "Thứ 5 - 22:00 đến 23:01";
        assertTrue(ScheduleOverlap.overlaps(first, day, day, "Thứ 5 - 23:00 đến 23:44", day, day));
        assertFalse(ScheduleOverlap.overlaps(first, day, day, "Thứ 5 - 23:01 đến 23:44", day, day));
        assertThrows(IllegalArgumentException.class, () -> ScheduleOverlap.overlaps(
                "Thứ 5 - 23:00 đến 00:01", day, day, "Thứ 6 - 00:00 đến 01:00", "2027-01-01", "2027-01-01"));
    }

    // 08. overlaps loại lịch hỏng thay vì coi là không xung đột khi kiểm tra môn thứ hai.
    @Test public void malformedSecondSlotIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ScheduleOverlap.overlaps(
                "Thứ 2 - 07:00 đến 09:00",null,null,"bad",null,null));
    }

    // 10. indices giữ thứ tự phụ theo mã khi hai tên giống nhau, kể cả tên null và chiều giảm.
    @Test public void descendingNamesKeepRowIdentity() {
        assertEquals(Arrays.asList(2,0,1), StudentListOrder.indices(
                Arrays.asList("An", null, "An"), Arrays.asList("S3","S1","S2"), 1));
    }

    // 10. indices xử lý danh sách rỗng nhưng chặn lệch cột để tránh ghép nhầm ảnh.
    @Test public void emptyAndMismatchedStudentLists() {
        assertTrue(StudentListOrder.indices(Collections.emptyList(), Collections.emptyList(), 0).isEmpty());
        assertThrows(IllegalArgumentException.class, () ->
                StudentListOrder.indices(Collections.emptyList(), Collections.singletonList("S1"), 2));
    }

    // 10. indices so mã không phân biệt hoa thường, dùng thứ tự tự nhiên khi bằng nhau để ổn định phân trang.
    @Test public void oppositeCodeSortDirectionsHaveStableTieBreak() {
        java.util.List<String> names = Arrays.asList("A","B","C"), ids = Arrays.asList("s2","S2","S1");
        assertEquals(Arrays.asList(2,1,0), StudentListOrder.indices(names,ids,2));
        assertEquals(Arrays.asList(1,0,2), StudentListOrder.indices(names,ids,3));
    }

    private static BufferedReader csv(String data) { return new BufferedReader(new StringReader(data)); }

    // 14. StudentCsvParser chỉ đánh dấu mã sau kiểm tra thành công để dòng sửa đúng vẫn được nhập.
    @Test public void invalidFirstRowDoesNotReserveId() throws Exception {
        StudentCsvParser.Result result = StudentCsvParser.parse(csv(
                "\uFEFFFULL_NAME,student_id\r\n,S1\r\n\r\nValid,S1\r\nDuplicate,S1"));
        assertEquals(Collections.singletonList(4), result.lineNumbers);
        assertEquals(2, result.skipped);
        assertTrue(result.errors.get(0).startsWith("Dòng 2:"));
        assertTrue(result.errors.get(1).startsWith("Dòng 5:"));
    }

    // 14. Ba parser yêu cầu tiêu đề riêng, tránh xem trước nhầm loại tệp hoặc nhập tệp rỗng.
    @Test public void emptyFileAndStudentHeadersAreNotInterchangeable() {
        assertThrows(IllegalArgumentException.class, () -> StudentCsvParser.parse(csv("")));
        assertThrows(IllegalArgumentException.class, () -> TeacherCsvParser.parse(csv("student_id,full_name\n")));
        assertThrows(IllegalArgumentException.class, () -> SubjectCsvParser.parse(csv("student_id,full_name\n")));
    }
}
