package com.iritech.irissample;

import android.widget.EditText;

/** Form-only required fields; CSV and existing student edits keep their own optional rules. */
final class StudentFormValidation {
    private StudentFormValidation() {}
    static boolean validate(boolean edit, EditText id, EditText name, EditText email,
                            EditText phone, EditText password) {
        EditText[] fields = {id, name, email, phone, password};
        EditText first = null;
        for (int i = 0; i < fields.length; i++) {
            EditText field = fields[i];
            String value = field.getText().toString().trim();
            String error = null;
            if ((!edit || i < 2) && value.isEmpty())
                error = field.getContext().getString(R.string.student_field_required);
            else if (i == 2) error = StudentValidation.emailError(value);
            else if (i == 3) error = StudentValidation.phoneError(value);
            field.setError(error);
            if (first == null && error != null) first = field;
        }
        if (first != null) first.requestFocus();
        return first == null;
    }
}
