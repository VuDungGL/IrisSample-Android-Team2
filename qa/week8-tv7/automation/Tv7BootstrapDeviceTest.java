package com.iritech.irissample;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.widget.EditText;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.material.textfield.TextInputLayout;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/** Runs only against an empty QA emulator before any other fixture is installed. */
@RunWith(AndroidJUnit4.class)
public class Tv7BootstrapDeviceTest {
    @Test public void firstLaunchRejectsBadSuperAdminEmailAndReopensRegistration() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();
        assertTrue("QA package required", context.getPackageName().endsWith(".qa"));
        assertTrue("Use a dedicated emulator", android.os.Build.HARDWARE.contains("ranchu"));
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        assertFalse("An empty QA database is required", helper.isSuperAdminExists());
        assertFalse("The QA emulator starts in Local Mode", new AndroidSyncPrefs(context).isServerMode());

        Activity first = openRegistration(instrumentation, context);
        try {
            instrumentation.runOnMainSync(() -> {
                ((EditText) first.findViewById(R.id.editTextEmail)).setText("super@.");
                ((EditText) first.findViewById(R.id.editTextFullName)).setText("TV7 Bootstrap QA");
                ((EditText) first.findViewById(R.id.editTextPassword)).setText("Tv7-Bootstrap-Only8");
                ((EditText) first.findViewById(R.id.editTextConfirmPassword)).setText("Tv7-Bootstrap-Only8");
                first.findViewById(R.id.buttonRegister).performClick();
                TextInputLayout email = first.findViewById(R.id.tilEmail);
                assertNotNull("Expected invalid email validation", email.getError());
            });
            assertFalse("An invalid form must not create the first admin", helper.isSuperAdminExists());
        } finally {
            instrumentation.runOnMainSync(first::finish);
        }
        Activity second = openRegistration(instrumentation, context);
        instrumentation.runOnMainSync(second::finish);
    }

    private Activity openRegistration(Instrumentation instrumentation, Context context) {
        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(
                RegisterAdminActivity.class.getName(), null, false);
        try {
            context.startActivity(new Intent(context, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            Activity activity = instrumentation.waitForMonitorWithTimeout(monitor, 15000);
            assertNotNull("Empty Local Mode must open the first Super Admin registration screen", activity);
            instrumentation.waitForIdleSync();
            return activity;
        } finally {
            instrumentation.removeMonitor(monitor);
        }
    }
}
