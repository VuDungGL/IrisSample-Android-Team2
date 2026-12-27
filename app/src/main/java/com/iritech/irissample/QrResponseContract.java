package com.iritech.irissample;

import org.json.JSONArray;
import org.json.JSONObject;

/** Validate declared QR fields before displaying counts, scheduling rotation or accepting a receipt. */
final class QrResponseContract {
    private QrResponseContract() { }

    static boolean session(JSONObject data, String subject, String session) {
        if (!strings(data, "qr_session_id", "subject_id", "subject_name", "code", "expires_at")
                || subject == null || !subject.equals(data.optString("subject_id"))
                || session != null && !session.equals(data.optString("qr_session_id"))
                || !data.optString("code").startsWith("IRIQR1.")
                || !integer(data.opt("checked_in"), 0, Integer.MAX_VALUE)
                || !integer(data.opt("enrolled"), 0, Integer.MAX_VALUE)
                || !integer(data.opt("rotate_seconds"), 1, Integer.MAX_VALUE)) return false;
        Object refresh = data.opt("refresh_in");
        if (!(refresh instanceof Number)) return false;
        double seconds = ((Number) refresh).doubleValue();
        // The countdown renders seconds as an int. Do not coerce, overflow or invent a server interval.
        if (!Double.isFinite(seconds) || seconds < 0 || seconds > Integer.MAX_VALUE) return false;
        JSONArray recent = data.optJSONArray("recent");
        if (recent == null || recent.length() > 5) return false;
        for (int i = 0; i < recent.length(); i++)
            if (!strings(recent.optJSONObject(i), "student_id", "full_name", "checkin_time")) return false;
        return true;
    }

    static boolean scan(JSONObject data) {
        return strings(data, "subject_id", "subject_name", "ticket")
                && integer(data.opt("ticket_seconds"), 1, 120)
                && data.opt("already_checked_in") instanceof Boolean;
    }

    static boolean receipt(JSONObject data, String subject) {
        if (!strings(data, "subject_id", "subject_name", "status", "checkin_date", "checkin_time")
                || subject == null || !subject.equals(data.optString("subject_id"))) return false;
        String status = data.optString("status"), date = data.optString("checkin_date");
        if (!("created".equals(status) || "already_exists".equals(status))
                || !date.matches("\\d{4}-\\d{2}-\\d{2}")
                || !data.optString("checkin_time").matches("(?:[01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d")) return false;
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT);
        format.setLenient(false);
        try { return format.parse(date) != null; }
        catch (java.text.ParseException invalid) { return false; }
    }

    static boolean checkinStatus(int http, JSONObject data) {
        return data != null && (http == 201 && "created".equals(data.opt("status"))
                || http == 200 && "already_exists".equals(data.opt("status")));
    }

    private static boolean strings(JSONObject data, String... keys) {
        if (data == null) return false;
        for (String key : keys)
            if (!(data.opt(key) instanceof String) || data.optString(key).trim().isEmpty()) return false;
        return true;
    }

    private static boolean integer(Object value, int minimum, int maximum) {
        if (!(value instanceof Number)) return false;
        double number = ((Number) value).doubleValue();
        return Double.isFinite(number) && number >= minimum && number <= maximum && number == Math.rint(number);
    }
}
