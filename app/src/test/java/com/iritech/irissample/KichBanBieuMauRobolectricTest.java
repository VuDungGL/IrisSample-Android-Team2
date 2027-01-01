package com.iritech.irissample;

import android.content.Context;
import android.util.TypedValue;
import android.widget.EditText;
import com.google.android.material.textfield.TextInputLayout;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

/** Kịch bản biểu mẫu đăng ký tài khoản. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class KichBanBieuMauRobolectricTest {
    @Before public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        AccessPolicy.signOut(); DatabaseHelper.resetInstance(); context.deleteDatabase("attendance.db");
    }

    private static RegisterAdminActivity open() {
        return Robolectric.buildActivity(RegisterAdminActivity.class).setup().get();
    }

    @After public void tearDown() { IrisApplication.setDarkModeEnabled(RuntimeEnvironment.getApplication(), false); }

    @Test public void wrongPhoneNamesTheRuleAndTheRedBorderClearsOnEdit() {
        RegisterAdminActivity screen = open();
        int[] ids = {R.id.editTextEmail, R.id.editTextPassword, R.id.editTextConfirmPassword, R.id.editTextFullName};
        String[] values = {"a@example.test", "test-only", "test-only", "Giang Vien"};
        for (int i = 0; i < ids.length; i++) ((EditText) screen.findViewById(ids[i])).setText(values[i]);
        EditText phone = screen.findViewById(R.id.editTextPhone);
        TextInputLayout box = screen.findViewById(R.id.tilPhone);
        phone.setText("1234567890");

        screen.findViewById(R.id.buttonRegister).performClick();
        assertEquals("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0", box.getError().toString());

        phone.setText("0234567890");
        assertNull(box.getError());
    }

    @Test public void birthDatePickerIsLightByDay() { assertTrue(pickerIsLight()); }

    @Test @Config(qualifiers = "night") public void birthDatePickerIsDarkAtNight() {
        IrisApplication.setDarkModeEnabled(RuntimeEnvironment.getApplication(), true);
        assertFalse(pickerIsLight());
    }

    private static boolean pickerIsLight() {
        open().findViewById(R.id.editTextDob).performClick();
        TypedValue light = new TypedValue();
        assertTrue(ShadowDialog.getLatestDialog().getContext().getTheme()
                .resolveAttribute(android.R.attr.textColorPrimary, light, true));
        int color = light.resourceId == 0 ? light.data : ShadowDialog.getLatestDialog().getContext().getColor(light.resourceId);
        return android.graphics.Color.luminance(color) < 0.5f;
    }
}
