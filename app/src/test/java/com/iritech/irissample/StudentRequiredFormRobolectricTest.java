package com.iritech.irissample;

import android.widget.EditText;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StudentRequiredFormRobolectricTest {
    private EditText[] fields() {
        String[] values = {"SV103", "Test Student", "student@example.com", "0912345678", "secret"};
        EditText[] fields = new EditText[5];
        for (int i = 0; i < fields.length; i++) {
            fields[i] = new EditText(RuntimeEnvironment.getApplication());
            fields[i].setText(values[i]);
        }
        return fields;
    }
    private boolean valid(boolean edit, EditText[] f) {
        return StudentFormValidation.validate(edit, f[0], f[1], f[2], f[3], f[4]);
    }
    @Test public void everyCreateFieldIsRequiredIncludingWhitespaceOnly() {
        for (int i = 0; i < 5; i++) {
            EditText[] f = fields();
            f[i].setText("   ");
            assertFalse("Missing field " + i, valid(false, f));
            assertNotNull(f[i].getError());
        }
    }
    @Test public void allValidFieldsPassAndErrorsClearAfterCorrection() {
        EditText[] f = fields();
        f[2].setText("");
        assertFalse(valid(false, f));
        f[2].setText("student@example.com");
        assertTrue(valid(false, f));
        for (EditText field : f) assertNull(field.getError());
    }
    @Test public void editKeepsContactAndPasswordOptionalButRequiresIdAndName() {
        EditText[] f = fields();
        for (int i = 2; i < 5; i++) f[i].setText("");
        assertTrue(valid(true, f));
        f[1].setText("");
        assertFalse(valid(true, f));
        assertNotNull(f[1].getError());
    }
    @Test public void invalidEmailAndPhoneAreBothFlaggedInCreateAndEdit() {
        for (boolean edit : new boolean[]{false, true}) {
            EditText[] f = fields();
            f[2].setText("emailkhonghople"); f[3].setText("abc123xyz");
            assertFalse(valid(edit, f));
            assertNotNull(f[2].getError()); assertNotNull(f[3].getError());
        }
    }
}
