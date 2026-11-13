package com.iritech.irissample;

import android.app.Activity;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.TextView;
import java.util.Arrays;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class Mod4PasswordRobolectricTest {
    @Test public void saltsAreUniqueAndCorrectPasswordVerifies() {
        String first = CheckinPassword.hash("matkhau123"), second = CheckinPassword.hash("matkhau123");
        assertTrue(first.startsWith("pbkdf2_sha256$600000$"));
        assertNotEquals(first, second);
        assertFalse(first.contains("matkhau123"));
        assertTrue(CheckinPassword.verify("matkhau123", first));
        assertFalse(CheckinPassword.verify("wrong", first));
        assertFalse(CheckinPassword.verify(first, first));
    }
    @Test public void blankEditPreservesHashAndChangeCreatesNewCredential() {
        String old = CheckinPassword.hash("old");
        assertEquals(old, CheckinPassword.forSave("", old));
        assertEquals(old, CheckinPassword.forSave(old, old));
        String changed = CheckinPassword.forSave("new", old);
        assertTrue(CheckinPassword.verify("new", changed));
        assertFalse(CheckinPassword.verify("old", changed));
        assertTrue(CheckinPassword.verify("legacy", CheckinPassword.forSave("", "legacy")));
    }
    @Test public void malformedHashesDoNotAuthenticateAsPlaintextAndEmptyIsDisabled() {
        for (String stored : Arrays.asList("pbkdf2_sha256$bad", "pbkdf2_sha256$999999999$AA==$AA==",
                "pbkdf2_sha256$1$???$???", "pbkdf2_unknown$1$AA==$AA==", "", null)) {
            assertFalse(CheckinPassword.verify(stored, stored));
            assertFalse(CheckinPassword.verify("password", stored));
        }
        assertTrue(CheckinPassword.verify("legacy", "legacy"));
    }
    @Test public void api23FallbackMatchesJceIncludingUnicodeAndMultipleRounds() throws Exception {
        byte[] salt = new byte[16];
        for (String password : new String[]{"password", "mật khẩu 🔐"}) {
            byte[] reference = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(password.toCharArray(), salt, 4096, 256)).getEncoded();
            assertArrayEquals(reference, CheckinPassword.deriveWithMac(password, salt, 4096));
        }
    }
    @Test public void requiredLabelsHaveRedSpanAndAccessibleDescriptionAndFollowEditMode() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        activity.setContentView(R.layout.activity_add_student);
        RequiredStudentLabels.apply(activity, false);
        for (int id : new int[]{R.id.label_student_id, R.id.label_student_name,
                R.id.label_student_email, R.id.label_student_phone, R.id.label_student_password}) {
            TextView label = activity.findViewById(id);
            assertTrue(label.getText().toString().endsWith("*"));
            assertTrue(label.getContentDescription().toString().contains("bắt buộc"));
            assertEquals(1, ((Spanned) label.getText()).getSpans(0, label.length(), ForegroundColorSpan.class).length);
        }
        RequiredStudentLabels.apply(activity, true);
        assertFalse(((TextView) activity.findViewById(R.id.label_student_email)).getText().toString().contains("*"));
        assertFalse(((TextView) activity.findViewById(R.id.label_student_phone)).getText().toString().contains("*"));
        assertFalse(((TextView) activity.findViewById(R.id.label_student_password)).getText().toString().contains("*"));
        assertTrue(((TextView) activity.findViewById(R.id.label_student_id)).getText().toString().contains("*"));
        activity.finish();
    }
}
