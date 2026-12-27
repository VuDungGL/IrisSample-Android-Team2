package com.iritech.irissample.sync.model;

/** Authoritative server attendance result. No client-generated identity or time. */
public final class FaceIdentifyResponse {
    public String status, student_id, full_name, subject_id, checkin_date, checkin_time, model, message;
    public Boolean created, already_checked_in;
    public Double score, threshold;
    public Checkin checkin;
    public static final class Checkin {
        public Long checkin_id, seq;
        public String student_id, subject_id, checkin_date, checkin_time, uuid, updated_at, deleted_at;
    }
    public boolean validFor(String subject) {
        boolean fresh = "created".equals(status) && Boolean.TRUE.equals(created) && Boolean.FALSE.equals(already_checked_in);
        boolean previous = "already_exists".equals(status) && Boolean.FALSE.equals(created) && Boolean.TRUE.equals(already_checked_in);
        return (fresh || previous) && !blank(student_id) && !blank(full_name) && subject != null && subject.equals(subject_id)
                && validDate(checkin_date) && checkin_time != null && checkin_time.matches("(?:[01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d")
                && "r50".equals(model) && score != null && threshold != null && Double.isFinite(score) && Double.isFinite(threshold)
                && score >= -1 && score <= 1 && threshold >= -1 && threshold <= 1 && score >= threshold
                && checkin != null && student_id.equals(checkin.student_id) && subject_id.equals(checkin.subject_id)
                && checkin_date.equals(checkin.checkin_date) && checkin_time.equals(checkin.checkin_time)
                && checkin.checkin_id != null && checkin.checkin_id > 0 && !blank(checkin.uuid) && checkin.deleted_at == null;
    }
    private static boolean validDate(String value) {
        if (value == null || !value.matches("\\d{4}-\\d{2}-\\d{2}")) return false;
        java.text.SimpleDateFormat date = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT);
        date.setLenient(false);
        try { return date.parse(value) != null; } catch (java.text.ParseException invalid) { return false; }
    }
    private static boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
