package com.iritech.irissample;

import android.app.Activity;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.TextView;

final class RequiredStudentLabels {
    private RequiredStudentLabels() {}
    static void apply(Activity activity, boolean edit) {
        set(activity, R.id.label_student_id, R.string.student_id_label, true);
        set(activity, R.id.label_student_name, R.string.student_name_label, true);
        set(activity, R.id.label_student_email, R.string.student_email_label, !edit);
        set(activity, R.id.label_student_phone, R.string.student_phone_label, !edit);
        set(activity, R.id.label_student_password, R.string.student_password_label, !edit);
    }
    private static void set(Activity activity, int id, int text, boolean required) {
        TextView label = activity.findViewById(id);
        String name = activity.getString(text);
        label.setText(text(activity, text, required));
        label.setContentDescription(required ? activity.getString(R.string.student_required_accessibility, name) : name);
    }
    static CharSequence text(android.content.Context context, int text, boolean required) {
        String name = context.getString(text);
        SpannableString value = new SpannableString(required
                ? context.getString(R.string.student_required_label, name) : name);
        if (required) value.setSpan(new ForegroundColorSpan(
                androidx.core.content.ContextCompat.getColor(context, R.color.student_required)),
                value.length() - 1, value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return value;
    }
}
