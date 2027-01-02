package com.iritech.irissample;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.Locale;

/**
 * Quy tắc tính điểm chuyên cần (thang 10) cấu hình theo từng môn học:
 * điểm = clamp(maxScore - absent * absentPenalty - late * latePenalty - excused * excusedPenalty, 0, maxScore).
 */
final class AttendanceScorePolicy {
    private static final String PREFS = "attendance_score_policy";
    static final double DEFAULT_MAX = 10.0;
    static final double DEFAULT_ABSENT_PENALTY = 1.5;
    static final double DEFAULT_LATE_PENALTY = 0.5;
    static final double DEFAULT_EXCUSED_PENALTY = 0.0;

    final double maxScore;
    final double absentPenalty;
    final double latePenalty;
    final double excusedPenalty;

    AttendanceScorePolicy(double maxScore, double absentPenalty, double latePenalty, double excusedPenalty) {
        this.maxScore = Math.max(1.0, maxScore);
        this.absentPenalty = Math.max(0.0, absentPenalty);
        this.latePenalty = Math.max(0.0, latePenalty);
        this.excusedPenalty = Math.max(0.0, excusedPenalty);
    }

    static AttendanceScorePolicy load(Context context, String subjectId) {
        if (context == null || subjectId == null) {
            return new AttendanceScorePolicy(DEFAULT_MAX, DEFAULT_ABSENT_PENALTY,
                    DEFAULT_LATE_PENALTY, DEFAULT_EXCUSED_PENALTY);
        }
        SharedPreferences p = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        double max = Double.longBitsToDouble(p.getLong(k(subjectId, "max"), Double.doubleToRawLongBits(DEFAULT_MAX)));
        double abs = Double.longBitsToDouble(p.getLong(k(subjectId, "abs"), Double.doubleToRawLongBits(DEFAULT_ABSENT_PENALTY)));
        double late = Double.longBitsToDouble(p.getLong(k(subjectId, "late"), Double.doubleToRawLongBits(DEFAULT_LATE_PENALTY)));
        double exc = Double.longBitsToDouble(p.getLong(k(subjectId, "exc"), Double.doubleToRawLongBits(DEFAULT_EXCUSED_PENALTY)));
        return new AttendanceScorePolicy(max, abs, late, exc);
    }

    static void save(Context context, String subjectId, AttendanceScorePolicy policy) {
        if (context == null || subjectId == null || policy == null) return;
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(k(subjectId, "max"), Double.doubleToRawLongBits(policy.maxScore))
                .putLong(k(subjectId, "abs"), Double.doubleToRawLongBits(policy.absentPenalty))
                .putLong(k(subjectId, "late"), Double.doubleToRawLongBits(policy.latePenalty))
                .putLong(k(subjectId, "exc"), Double.doubleToRawLongBits(policy.excusedPenalty))
                .apply();
    }

    double compute(int absentCount, int lateCount, int excusedCount) {
        double raw = maxScore
                - Math.max(0, absentCount) * absentPenalty
                - Math.max(0, lateCount) * latePenalty
                - Math.max(0, excusedCount) * excusedPenalty;
        double clamped = Math.max(0.0, Math.min(maxScore, raw));
        return Math.round(clamped * 10.0) / 10.0;
    }

    String format(int absentCount, int lateCount, int excusedCount) {
        double score = compute(absentCount, lateCount, excusedCount);
        return String.format(Locale.US, "%.1f", score);
    }

    static void showConfigDialog(Context context, String subjectId, Runnable onSaved) {
        AttendanceScorePolicy cur = load(context, subjectId);
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = FeatureUi.dp(context, 16);
        form.setPadding(pad, pad, pad, pad);

        EditText etMax = addField(context, form, "Thang điểm tối đa", String.valueOf(cur.maxScore));
        EditText etAbs = addField(context, form, "Trừ mỗi buổi vắng không phép", String.valueOf(cur.absentPenalty));
        EditText etLate = addField(context, form, "Trừ mỗi buổi đi muộn", String.valueOf(cur.latePenalty));
        EditText etExc = addField(context, form, "Trừ mỗi buổi vắng có phép", String.valueOf(cur.excusedPenalty));

        new AlertDialog.Builder(context)
                .setTitle("Cấu hình điểm chuyên cần")
                .setView(form)
                .setPositiveButton("Lưu", (d, w) -> {
                    try {
                        double max = Double.parseDouble(etMax.getText().toString().trim());
                        double abs = Double.parseDouble(etAbs.getText().toString().trim());
                        double late = Double.parseDouble(etLate.getText().toString().trim());
                        double exc = Double.parseDouble(etExc.getText().toString().trim());
                        save(context, subjectId, new AttendanceScorePolicy(max, abs, late, exc));
                        AppNotice.makeText(context, "Đã lưu quy tắc tính điểm chuyên cần", Toast.LENGTH_SHORT).show();
                        if (onSaved != null) onSaved.run();
                    } catch (NumberFormatException e) {
                        AppNotice.makeText(context, "Vui lòng nhập số hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private static EditText addField(Context context, LinearLayout parent, String label, String value) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextSize(13f);
        parent.addView(tv);
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setText(value);
        parent.addView(et);
        return et;
    }

    private static String k(String subjectId, String field) {
        return subjectId + "_" + field;
    }
}
