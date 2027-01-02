package com.iritech.irissample;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.Canvas;

import com.iritech.irissample.database.face.FaceDatabase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowCanvas;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Kịch bản nghiệp vụ: ghi điểm danh, lịch học, thống kê chuyên cần, báo cáo và sao lưu. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class KichBanDiemDanhRobolectricTest {
    private static final String SUPER = "super.kichban@example.test", OWNER = "owner.kichban@example.test";
    private static final String PASSWORD = "test-only-password";
    private static final String EVERY_DAY = "Thứ 2, Thứ 3, Thứ 4, Thứ 5, Thứ 6, Thứ 7, Chủ nhật - ";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Context context;
    private DatabaseHelper helper;
    private SQLiteDatabase db;
    private String owner;

    @Before public void setUp() {
        reset();
        helper = DatabaseHelper.getInstance(context);
        assertTrue(helper.insertSuperAdmin(SUPER, PASSWORD, "Super", "", "", "", null, ""));
        AccessPolicy.signIn(SUPER);
        assertTrue(helper.insertAdmin(OWNER, PASSWORD, "Owner", null, null, null, null, null, "GV-1"));
        owner = helper.getAdminIdByEmail(OWNER);
        assertTrue(helper.createSubject("OWN", "Môn chính", null, owner, owner) != -1);
        db = helper.getWritableDatabase();
        semester("OWN", "01/09/2026", "31/12/2026");
        for (String id : new String[]{"A", "B"}) {
            db.execSQL("INSERT INTO students(student_id,full_name) VALUES(?,?)", new Object[]{id, "Tên " + id});
            db.execSQL("INSERT INTO enrollments(student_id,subject_id,enrollment_status) VALUES(?,'OWN','Enrolled')",
                    new Object[]{id});
        }
        AccessPolicy.signIn(OWNER);
    }

    @After public void tearDown() {
        worker.shutdownNow();
        reset();
    }

    private void reset() {
        context = RuntimeEnvironment.getApplication();
        AccessPolicy.signOut();
        FaceDatabase.closeInstance();
        DatabaseHelper.resetInstance();
        context.deleteDatabase("attendance.db");
        new File(context.getNoBackupFilesDir(), "local-operation-audit.db").delete();
        context.getSharedPreferences("attendance_sync_preferences", Context.MODE_PRIVATE).edit().clear().commit();
    }

    private void semester(String subject, String from, String to) {
        db.execSQL("UPDATE subjects SET semester_start_date=?,semester_end_date=? WHERE subject_id=?",
                new Object[]{from, to, subject});
    }

    private void checkin(String student, String date, String time) {
        db.execSQL("INSERT INTO checkin_history(student_id,subject_id,checkin_date,checkin_time) VALUES(?,'OWN',?,?)",
                new Object[]{student, date, time});
    }

    private AttendanceSummary summary() { return AttendanceSummary.of(DatabaseHelper.getInstance(context), "OWN"); }

    private int count(String table) {
        try (Cursor rows = DatabaseHelper.getInstance(context).getReadableDatabase()
                .rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            assertTrue(rows.moveToFirst());
            return rows.getInt(0);
        }
    }

    private static String refusal(Runnable action) {
        return assertThrows(IllegalArgumentException.class, action::run).getMessage();
    }

    // ---- Ghi điểm danh -------------------------------------------------------------------------

    @Test public void buoiDaLoaiKhongNhanDiemDanhMoiChoDenKhiKhoiPhuc() {
        Date now = new Date();
        String slot = AttendanceRecorder.currentSlot(db, "OWN", DatabaseHelper.dateKey(AttendanceDate.formatVietnam(now)), now);
        String day = AttendanceRecorder.displayDay(slot);
        AttendanceAdjustments.setIgnored(context, "OWN", day, true);

        assertThrows(IllegalStateException.class, () -> AttendanceRecorder.record(context, "A", "OWN"));
        assertEquals("bị từ chối thì không được để lại lượt quét", 0, count("checkin_history"));

        AttendanceAdjustments.setIgnored(context, "OWN", day, false);
        assertTrue(AttendanceRecorder.record(context, "A", "OWN"));
        assertFalse("quét lần hai trong cùng buổi", AttendanceRecorder.record(context, "A", "OWN"));
        assertEquals(1, count("checkin_history"));
    }

    /** Hạn điểm danh muộn là 15 phút sau giờ tan lớp, nên lớp tan 23:55 còn nhận đến 00:10. */
    // ---- Nhiều buổi trong một ngày ---------------------------------------------------------------

    @Test public void themBuoiSaiThiBaoLyDoVaKhongGhiGi() {
        checkin("A", "01/10/2026", "08:00:00");

        assertEquals("Ngày nằm ngoài học kỳ",
                refusal(() -> AttendanceAdjustments.addSession(context, "OWN", "31/08/2026")));
        assertEquals("Ngày nằm ngoài học kỳ",
                refusal(() -> AttendanceAdjustments.addSession(context, "OWN", "01/01/2027")));
        assertEquals("Buổi học đã tồn tại",
                refusal(() -> AttendanceAdjustments.addSession(context, "OWN", "01/10/2026")));
        assertEquals("Hãy thêm buổi đầu ngày trước",
                refusal(() -> AttendanceAdjustments.addSession(context, "OWN", "02/10/2026 13:00")));
        assertEquals("Giờ không hợp lệ",
                refusal(() -> AttendanceAdjustments.addSession(context, "OWN", "01/10/2026 24:00")));
        semester("OWN", "01/09/2026", "31/12/2999");
        assertEquals("Chưa đến giờ học",
                refusal(() -> AttendanceAdjustments.addSession(context, "OWN", "30/12/2999")));

        assertEquals(0, count("local_class_sessions"));
        assertEquals(1, summary().totalSessions);
    }

    @Test public void gopCaGiuaChiDonVaoCaNgayTruocVaGiuCaSau() {
        checkin("A", "01/10/2026", "08:00:00");
        checkin("A", "01/10/2026", "15:05:00");
        checkin("B", "01/10/2026", "13:05:00");
        AttendanceAdjustments.addSession(context, "OWN", "01/10/2026 13:00");
        AttendanceAdjustments.addSession(context, "OWN", "01/10/2026 15:00");
        assertEquals(3, summary().totalSessions);
        assertEquals(1, summary().row("A").absent());
        assertEquals(2, summary().row("B").absent());

        AttendanceAdjustments.mergeShift(context, "OWN", "01/10/2026 13:00");

        assertEquals(Arrays.asList("01/10/2026", "01/10/2026 15:00"), summary().sessionDays);
        assertEquals(0, summary().row("A").absent());
        assertEquals(Collections.singletonList("01/10/2026 15:00"), summary().row("B").absentDays);
        assertEquals("gộp ca không được xóa lượt quét", 3, count("checkin_history"));
        assertEquals("Ca không còn tồn tại",
                refusal(() -> AttendanceAdjustments.mergeShift(context, "OWN", "01/10/2026 13:00")));
    }

    // ---- Thống kê chuyên cần -----------------------------------------------------------------------

    /** Ngày kỳ để trống phải giống chưa nhập: vẫn tính mọi buổi, không được làm mất cảnh báo. */
    @Test public void kyHocDeTrongNgayKetThucVanTinhDuCacBuoiVang() {
        for (int day = 1; day <= 4; day++) checkin("A", "0" + day + "/10/2026", "08:00:00");
        semester("OWN", "01/09/2026", null);
        assertEquals(4, summary().totalSessions);
        assertEquals("1 quá 20%", summary().warningText());

        semester("OWN", "01/09/2026", "");
        assertEquals(4, summary().totalSessions);
        assertEquals("1 quá 20%", summary().warningText());
    }

    @Test public void rutNganHocKyRoiKeoLaiKhongMatLuotDiemDanh() {
        checkin("A", "01/09/2026", "08:00:00");
        checkin("A", "2026-12-31", "08:00:00");
        assertEquals("ngày đầu và ngày cuối kỳ đều được tính", 2, summary().row("A").attended);

        assertTrue(helper.updateSubjectSemester("OWN", "02/09/2026", "30/12/2026"));
        assertEquals(0, summary().totalSessions);
        assertTrue(helper.updateSubjectSemester("OWN", "01/09/2026", "31/12/2026"));

        assertEquals(2, summary().row("A").attended);
        assertEquals(2, summary().row("B").absent());
    }

    @Test public void lyDoCoPhepVaTongSoBuoiChiNhanTrongGioiHan() {
        checkin("A", "01/10/2026", "08:00:00");
        String longest = String.join("", Collections.nCopies(AttendanceAdjustments.MAX_REASON, "a"));
        refusal(() -> AttendanceAdjustments.excuse(context, "OWN", "B", "01/10/2026", longest + "a"));
        assertEquals(1, summary().row("B").absent());
        AttendanceAdjustments.excuse(context, "OWN", "B", "01/10/2026", longest);
        AttendanceAdjustments.excuse(context, "OWN", "B", "2026-10-01", "Lý do đã sửa");
        assertEquals(Collections.singletonMap("01/10/2026", "Lý do đã sửa"), summary().row("B").excusedDays);

        AttendanceAdjustments.setPlannedSessions(context, "OWN", 200);
        refusal(() -> AttendanceAdjustments.setPlannedSessions(context, "OWN", 201));
        refusal(() -> AttendanceAdjustments.setPlannedSessions(context, "OWN", -1));
        assertEquals("nhập sai không được đổi số cũ", 200, AttendanceAdjustments.plannedSessions(db, "OWN"));
    }

    @Test public void ngayGhiDanhKhongDuocOTuongLaiHoacChoNguoiNgoaiLop() {
        checkin("A", "01/10/2026", "08:00:00");
        db.execSQL("INSERT INTO students(student_id,full_name) VALUES('NGOAI','Ngoài lớp')");

        assertEquals("Ngày ghi danh không được sau hôm nay",
                refusal(() -> AttendanceAdjustments.setJoinDate(context, "OWN", "B", "31/12/2999")));
        assertEquals("Ngày không hợp lệ",
                refusal(() -> AttendanceAdjustments.setJoinDate(context, "OWN", "B", "31/02/2026")));
        assertEquals("Sinh viên không thuộc lớp",
                refusal(() -> AttendanceAdjustments.setJoinDate(context, "OWN", "NGOAI", "01/10/2026")));
        assertEquals(0, count("local_join_dates"));

        AttendanceAdjustments.setJoinDate(context, "OWN", "B", "01/10/2026");
        assertEquals("vào lớp đúng ngày học thì buổi đó vẫn tính vắng", 1, summary().row("B").absent());
        AttendanceAdjustments.setJoinDate(context, "OWN", "B", "02/10/2026");
        assertEquals(0, summary().row("B").absent());
    }

    // ---- Lịch học ------------------------------------------------------------------------------------

    @Test public void doiNgayHocKyGayTrungLichThiBiTuChoiVaGiuNgayCu() {
        db.execSQL("UPDATE subjects SET time_slot='Thứ 2 - 7:00 đến 9:00' WHERE subject_id='OWN'");
        db.execSQL("INSERT INTO subjects(subject_id,subject_name,time_slot,instructor_id,semester_start_date,semester_end_date)"
                + " VALUES('SAU','Kỳ sau','Thứ 2 - 8:00 đến 10:00',?,'04/01/2027','30/04/2027')", new Object[]{owner});

        // Chủ nhật 03/01/2027 chưa chạm buổi nào; thứ Hai 04/01/2027 thì trùng.
        assertTrue(helper.updateSubjectSemester("OWN", "01/09/2026", "03/01/2027"));
        assertThrows(ScheduleConflictGuard.Conflict.class,
                () -> helper.updateSubjectSemester("OWN", "01/09/2026", "04/01/2027"));
        assertEquals("03/01/2027", helper.getSubjectSemesterRange("OWN")[1]);
    }

    // ---- Báo cáo ---------------------------------------------------------------------------------------

    @Test public void csvChuyenCanTachCoPhepVaBoBuoiDaLoai() {
        for (int day = 1; day <= 5; day++) checkin("A", "0" + day + "/10/2026", "08:00:00");
        AttendanceAdjustments.excuse(context, "OWN", "B", "01/10/2026", "Ốm");
        AttendanceAdjustments.setIgnored(context, "OWN", "05/10/2026", true);

        String csv = summary().toCsv("OWN", "Môn chính");

        assertTrue(csv, csv.contains("Số buổi đã điểm danh: 4\r\n"));
        assertTrue(csv, csv.contains("A;Tên A;;4;0;0;4;0%;\r\n"));
        assertTrue(csv, csv.contains("B;Tên B;;0;3;1;4;75%;Quá 20%\r\n"));
    }

    @Test @GraphicsMode(GraphicsMode.Mode.LEGACY)
    public void pdfInDuMoiSinhVienMotLanVaChiKyOTrangCuoi() {
        List<String[]> rows = new ArrayList<>();
        for (int i = 1; i <= 53; i++) rows.add(new String[]{"SV" + String.format(Locale.ROOT, "%03d", i), "Có mặt"});
        AttendancePdf pdf = new AttendancePdf("BẢNG", "Môn", "GV", "01/10/2026", "", new String[]{"Mã", "Trạng thái"},
                new int[]{1, 1}, rows);
        List<String> printed = new ArrayList<>();
        for (int page = 0; page < pdf.pages(); page++) {
            Canvas canvas = new Canvas(Bitmap.createBitmap(AttendancePdf.WIDTH, AttendancePdf.HEIGHT, Bitmap.Config.ARGB_8888));
            pdf.draw(canvas, page);
            ShadowCanvas drawn = Shadows.shadowOf(canvas);
            boolean signature = false;
            for (int i = 0; i < drawn.getTextHistoryCount(); i++) {
                ShadowCanvas.TextHistoryEvent event = drawn.getDrawnTextEvent(i);
                assertTrue("chữ không được tràn khỏi trang: " + event.text, event.y > 0 && event.y < AttendancePdf.HEIGHT);
                if (event.text.startsWith("SV")) printed.add(event.text);
                signature |= event.text.contains("Ký và ghi rõ họ tên");
            }
            assertEquals(page == pdf.pages() - 1, signature);
        }
        List<String> expected = new ArrayList<>();
        for (String[] row : rows) expected.add(row[0]);
        assertEquals(expected, printed);
    }

    // ---- Sao lưu và khôi phục ----------------------------------------------------------------------------

    private File backup() throws Exception {
        AccessPolicy.signIn(SUPER);
        File file = worker.submit(() -> new BackupRestoreHelper(context).backupDatabase(PASSWORD)).get(60, TimeUnit.SECONDS);
        assertNotNull("sao lưu phải tạo được tệp", file);
        db = DatabaseHelper.getInstance(context).getWritableDatabase();
        return file;
    }

    private boolean restore(File file, String password) throws Exception {
        boolean restored = worker.submit(() -> new BackupRestoreHelper(context).restoreDatabase(file, password))
                .get(60, TimeUnit.SECONDS);
        db = DatabaseHelper.getInstance(context).getWritableDatabase();
        return restored;
    }

    @Test public void khoiPhucTraLaiCaLuotQuetLanDieuChinhCuaGiangVien() throws Exception {
        checkin("A", "01/10/2026", "08:00:00");
        checkin("A", "02/10/2026", "08:00:00");
        checkin("A", "03/10/2026", "08:00:00");
        AttendanceAdjustments.addSession(context, "OWN", "01/10/2026 13:00");
        AttendanceAdjustments.excuse(context, "OWN", "B", "01/10/2026", "Ốm có giấy");
        AttendanceAdjustments.setIgnored(context, "OWN", "03/10/2026", true);
        AttendanceAdjustments.setJoinDate(context, "OWN", "A", "01/10/2026");
        AttendanceAdjustments.setPlannedSessions(context, "OWN", 15);
        String before = summary().toCsv("OWN", "Môn chính");
        File file = backup();
        try {
            for (String table : new String[]{"checkin_history", "local_class_sessions", "local_attendance_excused",
                    "local_attendance_ignored_days", "local_join_dates", "local_attendance_plan"}) db.delete(table, null, null);
            assertEquals(0, summary().totalSessions);

            assertTrue(restore(file, PASSWORD));

            assertEquals(before, summary().toCsv("OWN", "Môn chính"));
            assertEquals(Collections.singletonMap("01/10/2026", "Ốm có giấy"), summary().row("B").excusedDays);
            assertEquals(Collections.singletonList("03/10/2026"), summary().ignoredDays);
            assertEquals("20261001", summary().row("A").joined);
            assertEquals(15, AttendanceAdjustments.plannedSessions(db, "OWN"));
        } finally { file.delete(); }
    }

    @Test public void khoiPhucTepHongHoacSaiMatKhauGiuNguyenDuLieuDangCo() throws Exception {
        checkin("A", "01/10/2026", "08:00:00");
        File file = backup();
        try {
            checkin("A", "02/10/2026", "08:00:00");
            assertFalse(restore(file, "wrong-password"));
            assertEquals(2, count("checkin_history"));

            try (RandomAccessFile damaged = new RandomAccessFile(file, "rw")) { damaged.setLength(damaged.length() / 2); }
            assertFalse(restore(file, PASSWORD));
            assertEquals(2, count("checkin_history"));
            assertEquals(2, summary().row("A").attended);
        } finally { file.delete(); }
    }
}
