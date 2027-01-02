package com.iritech.irissample;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tính toán chuỗi đi học liên tiếp (streak) và số buổi còn được phép nghỉ
 * trước khi chạm ngưỡng cấm thi 20% cho màn hình Sinh viên.
 */
final class StudentAttendanceInsights {
    private StudentAttendanceInsights() {}

    /** Đếm số buổi điểm danh gần nhất có ngày hợp lệ (không trùng ngày). */
    static int computeRecentAttendedStreak(List<StudentSelfApi.History> items) {
        if (items == null || items.isEmpty()) return 0;
        Set<String> days = new LinkedHashSet<>();
        for (StudentSelfApi.History h : items) {
            if (h == null || h.checkin_date == null) continue;
            String d = h.checkin_date.trim();
            if (!d.isEmpty()) days.add(d);
        }
        return days.size();
    }

    /**
     * Số buổi vắng tối đa còn được phép trước khi vượt ngưỡng 20% của tổng số buổi đã học.
     * Trả về < 0 nếu đã vượt ngưỡng cấm thi.
     */
    static int remainingAllowedAbsences(int totalSessions, int absentCount) {
        if (totalSessions <= 0) return 0;
        int maxAllowed = (int) Math.floor(totalSessions * (AttendanceSummary.DANGER_PERCENT / 100.0));
        return maxAllowed - Math.max(0, absentCount);
    }

    static String summaryBadgeText(int streakDays, List<StudentSelfApi.CourseSummary> summaries) {
        int atRisk = 0;
        if (summaries != null) {
            for (StudentSelfApi.CourseSummary cs : summaries) {
                if (cs == null || cs.absence_rate == null) continue;
                double pct = cs.absence_rate <= 1.0 ? cs.absence_rate * 100.0 : cs.absence_rate;
                if (pct >= AttendanceSummary.WARNING_PERCENT) atRisk++;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (streakDays > 0) {
            sb.append("Chuỗi đi học gần đây: ").append(streakDays).append(" buổi");
        }
        if (atRisk > 0) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(atRisk).append(" môn cần chú ý chuyên cần");
        } else if (summaries != null && !summaries.isEmpty()) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append("Tất cả các môn đều an toàn");
        }
        return sb.toString();
    }
}
