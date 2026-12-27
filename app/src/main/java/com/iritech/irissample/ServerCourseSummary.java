package com.iritech.irissample;

import java.util.List;

/** Nullable metrics must remain nullable, including valid courses with no result yet. */
public final class ServerCourseSummary {
    public String subject_id;
    public Integer total_sessions;
    public List<Row> items;
    public static final class Row {
        public String student_id, full_name;
        public Integer present_count, absent_count;
        public Double attendance_rate;
        public String rateText() {
            return attendance_rate == null ? "Chưa có tỷ lệ"
                    : String.format(java.util.Locale.getDefault(), "%.1f%%", attendance_rate * 100);
        }
    }
    public boolean validFor(String subject) {
        if (subject == null || !subject.equals(subject_id) || items == null || total_sessions != null && total_sessions < 0) return false;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Row row : items) {
            if (row == null || row.student_id == null || row.student_id.trim().isEmpty() || !seen.add(row.student_id)
                    || row.present_count != null && row.present_count < 0 || row.absent_count != null && row.absent_count < 0
                    || row.attendance_rate != null && (!Double.isFinite(row.attendance_rate) || row.attendance_rate < 0 || row.attendance_rate > 1)) return false;
        }
        return true;
    }
}
