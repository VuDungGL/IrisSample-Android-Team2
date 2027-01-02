package com.iritech.irissample;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReviewAttendanceRulesTest {
    // 16. FaceCaptureLivenessGate.allows buộc hoàn tất lại sau invalidate để bỏ kết quả cũ.
    @Test public void invalidatedRecognitionCannotReuseNewCompletion() {
        FaceCaptureLivenessGate gate = new FaceCaptureLivenessGate();
        gate.resume();
        long first = gate.session();
        assertFalse(gate.allows(first));
        gate.complete();
        assertTrue(gate.allows(first));
        gate.invalidate();
        long second = gate.session();
        assertFalse(gate.isCurrent(first));
        assertFalse(gate.allows(second));
        gate.complete();
        assertTrue(gate.allows(second));
        assertFalse(gate.allows(first));
    }

    // 16. Theo pause/resume, callback lúc camera nghỉ không được mở khóa lần chụp sau.
    @Test public void pausedCompletionCannotAuthorizeResume() {
        FaceCaptureLivenessGate gate = new FaceCaptureLivenessGate();
        gate.resume();
        long old = gate.session();
        gate.pause();
        gate.complete();
        assertFalse(gate.isCurrent(gate.session()));
        gate.resume();
        assertFalse(gate.allows(gate.session()));
        assertFalse(gate.isCurrent(old));
    }

    // 17. storageDay dùng ngày của ca để không lệch sang ngày quét sau nửa đêm.
    @Test public void leapDaySlotUsesSelectedDate() {
        assertEquals("2000-02-29", AttendanceRecorder.storageDay("20000229100:05"));
        assertEquals("29/02/2000", AttendanceRecorder.displayDay("20000229100:05"));
    }

    // 17. Theo AttendanceDate.toIso, năm tròn thế kỷ không chia hết cho 400 không có 29/2.
    @Test public void nonLeapCenturyCannotRollOverToMarch() {
        assertThrows(IllegalArgumentException.class, () -> AttendanceRecorder.storageDay("21000229"));
    }

    // 17. recordReceipt kiểm tra mã trước khi truy cập DB, tránh ghi khi thiếu định danh.
    @Test public void missingKeysRejectedBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class, () -> AttendanceRecorder.recordReceipt(null, null, "C"));
        assertThrows(IllegalArgumentException.class, () -> AttendanceRecorder.recordReceipt(null, "S", "   "));
    }

    private AttendanceSummary.Row row(int missed, int total) {
        return new AttendanceSummary.Row("S", "Demo", null, total - missed, total,
                Collections.nCopies(missed, "01/01/2026"), Collections.emptyMap());
    }

    // 20. Row.absentPercent và level tránh chia cho 0 và không cảnh báo khi chưa có buổi.
    @Test public void noSessionsNoAlert() {
        assertEquals(0, row(0, 0).absentPercent());
        assertEquals(AttendanceSummary.Level.OK, row(0, 0).level());
    }

    // 20. Mốc của Row.level là 15% và trên 20%, không đổi mức ở đúng 20%.
    @Test public void warningIncludesBothEndpoints() {
        assertEquals(AttendanceSummary.Level.WARNING, row(3, 20).level());
        assertEquals(AttendanceSummary.Level.WARNING, row(4, 20).level());
        assertEquals(AttendanceSummary.Level.DANGER, row(5, 20).level());
        assertEquals(-1, row(5, 20).absencesLeft(20));
    }

    // 20. Theo chú thích Row.level, làm tròn số hiển thị không làm đổi cảnh báo.
    @Test public void roundedDisplayDoesNotChangeSeverity() {
        assertEquals(15, row(4, 27).absentPercent());
        assertEquals(AttendanceSummary.Level.OK, row(4, 27).level());
        assertEquals(20, row(11, 54).absentPercent());
        assertEquals(AttendanceSummary.Level.DANGER, row(11, 54).level());
    }

    // 20. Row.absent trừ buổi có phép để không phạt sinh viên, mẫu số vẫn giữ nguyên.
    @Test public void excusedDayExcludedFromPenalty() {
        AttendanceSummary.Row r = new AttendanceSummary.Row("S", "Demo", null, 3, 5,
                Collections.singletonList("01/01/2026"), Collections.singletonMap("02/01/2026", "Demo"));
        assertEquals(1, r.absent());
        assertEquals(20, r.absentPercent());
        assertEquals(AttendanceSummary.Level.WARNING, r.level());
        assertEquals(0, r.absencesLeft(5));
    }

    // 21. CsvReportCells.join phải giữ số cột khi dữ liệu null, có dấu phân cách và xuống dòng.
    @Test public void semicolonReportPreservesEmptyColumnsAndQuotedLines() {
        assertEquals(";\"A;B\";\"C\"\"D\r\nE\";", CsvReportCells.join(";", null, "A;B", "C\"D\r\nE", ""));
    }

    // 21. Theo CsvReportCells.cell, BOM và khoảng trắng không được che công thức, dấu thiếu giờ vẫn giữ.
    @Test public void formulaGuardPreservesMissingTime() {
        for (String sign : new String[]{"=", "+", "-", "@"}) {
            String field = "\uFEFF\u00A0" + sign + "1";
            assertEquals("'" + field, CsvReportCells.cell(field, ","));
        }
        assertEquals("-", CsvReportCells.cell("-", ","));
        assertEquals("'\tDemo", CsvReportCells.cell("\tDemo", ","));
    }
}
