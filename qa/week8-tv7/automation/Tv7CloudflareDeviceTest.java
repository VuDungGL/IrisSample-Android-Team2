package com.iritech.irissample;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.sync.api.RetrofitSyncApi;
import com.iritech.irissample.sync.api.SyncApiFactory;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.data.SQLiteSyncRepository;
import com.iritech.irissample.sync.manager.SyncManager;
import com.iritech.irissample.sync.model.SyncResult;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/** Runs only against a disposable QA tunnel published for this release. */
@RunWith(AndroidJUnit4.class)
public class Tv7CloudflareDeviceTest {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final String SUBJECT = "TV7QADEC16";
    private final Bundle args = InstrumentationRegistry.getArguments();
    private final OkHttpClient client = new OkHttpClient.Builder().followRedirects(false)
            .followSslRedirects(false).callTimeout(12, TimeUnit.SECONDS).build();
    private Context base;
    private String url;

    @Before public void requireQaPackageAndTunnel() {
        base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(base.getPackageName().endsWith(".qa"));
        url = args.getString("server_url", "");
        assertTrue("Use the published temporary QA URL", url.matches("https://[a-z0-9-]+\\.trycloudflare\\.com/"));
    }

    @Test public void settingsCheckReachesBothHealthEndpoints() throws Exception {
        expect("rootHealth", "GET", "health", null, null, 200, null);
        expect("apiHealth", "GET", "api/v1/health", null, null, 200, null);
        try (ActivityScenario<ServerSettingsActivity> activity = ActivityScenario.launch(ServerSettingsActivity.class)) {
            activity.onActivity(screen -> {
                ((EditText) screen.findViewById(R.id.editServerUrl)).setText(url);
                screen.findViewById(R.id.btnTestConnection).performClick();
            });
            AtomicReference<String> status = new AtomicReference<>("");
            long deadline = SystemClock.elapsedRealtime() + 16_000;
            do {
                activity.onActivity(screen -> status.set(((TextView) screen
                        .findViewById(R.id.txtConnectionStatus)).getText().toString()));
                if (status.get().contains("HTTP 200")) break;
                SystemClock.sleep(300);
            } while (SystemClock.elapsedRealtime() < deadline);
            assertTrue("Connection button: " + status.get(), status.get().contains("HTTP 200"));
            record("settingsUi", status.get());
        }
    }

    @Test public void registrationValidationConflictAndInvalidPhoto() throws Exception {
        String token = login().getString("access_token");
        String id = fixtureId();
        JSONObject student = student(id);
        try {
            expect("createStudent", "POST", "api/v1/students", token, json(student), 201, null);
            JSONObject read = expect("readStudent", "GET", "api/v1/students/" + id, token, null, 200, null);
            assertEquals(id, read.optJSONObject("student") == null ? read.getString("student_id")
                    : read.getJSONObject("student").getString("student_id"));
            expect("duplicateStudentId", "POST", "api/v1/students", token, json(student), 409, "STUDENT_CONFLICT");
            expect("missingStudentId", "POST", "api/v1/students", token,
                    json(new JSONObject().put("full_name", "Sinh viên thử nghiệm")), 422, "VALIDATION_ERROR");
            String invalidPhotoStudent = fixtureId();
            MultipartBody upload = new MultipartBody.Builder().setType(MultipartBody.FORM)
                    .addFormDataPart("student_id", invalidPhotoStudent)
                    .addFormDataPart("full_name", "Sinh viên kiểm thử")
                    .addFormDataPart("subject_id", SUBJECT)
                    .addFormDataPart("checkin_password", "QaFixtureOnly9")
                    .addFormDataPart("photo", "invalid.jpg", RequestBody.create(MediaType.parse("image/jpeg"), "invalid-image"))
                    .build();
            expect("invalidStudentPhoto", "POST", "api/v1/students", token, upload, 400, "INVALID_PHOTO");
            expect("invalidPhotoLeavesNoStudent", "GET", "api/v1/students/" + invalidPhotoStudent,
                    token, null, 404, "STUDENT_NOT_FOUND");
        } finally {
            deleteFixture(id, token);
        }
    }

    @Test public void expiredQaAccessTokenCanBeRefreshed() throws Exception {
        JSONObject session = login();
        String expired = args.getString("expired_access_token");
        assertNotNull("Use an expired access token from the isolated QA issuer", expired);
        expect("expiredToken", "GET", "api/v1/auth/me", expired, null, 401, "INVALID_TOKEN");
        JSONObject refreshed = expect("refreshToken", "POST", "api/v1/auth/refresh",
                session.getString("refresh_token"), json(new JSONObject()), 200, null);
        expect("currentUserAfterRefresh", "GET", "api/v1/auth/me", refreshed.getString("access_token"), null, 200, null);
    }

    @Test public void attendanceFixtureRoundTripsFromApiToAndroidSqlite() throws Exception {
        JSONObject session = login();
        String token = session.getString("access_token");
        String id = fixtureId();
        String date = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString();
        String time = "07:37:02";
        String rowId = UUID.randomUUID().toString();
        String prefPrefix = "tv7-cloudflare-" + rowId;
        Context context = new ContextWrapper(new Cv1TestContext(base)) {
            @Override public Context getApplicationContext() { return this; }
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences(prefPrefix + name, mode);
            }
        };
        try {
            expect("attendanceFixtureStudent", "POST", "api/v1/students", token, json(student(id)), 201, null);
            JSONObject attendance = new JSONObject().put("student_id", id).put("subject_id", SUBJECT)
                    .put("checkin_date", date).put("checkin_time", time).put("uuid", rowId);
            expect("recordAttendanceFixture", "POST", "api/v1/attendance", token, json(attendance), 201, null);
            expect("sameAttendanceUuid", "POST", "api/v1/attendance", token, json(attendance), 200, null);
            JSONObject remote = expect("listAttendanceFixture", "GET", "api/v1/attendance?student_id=" + id,
                    token, null, 200, null);
            assertEquals(1, remote.getJSONArray("items").length());
            JSONObject entry = remote.getJSONArray("items").getJSONObject(0);
            assertEquals(id, entry.getString("student_id"));
            assertEquals(SUBJECT, entry.getString("subject_id"));
            assertEquals(time, entry.getString("checkin_time"));
            assertEquals(date, entry.getString("checkin_date"));

            context.deleteDatabase("attendance.db");
            AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
            prefs.setServerUrl(url);
            prefs.setServerMode(true);
            prefs.setAuthToken(token);
            prefs.setRefreshToken(session.getString("refresh_token"));
            SyncApiFactory.initialize(context);
            try (SQLiteSyncRepository repository = new SQLiteSyncRepository(context);
                 DatabaseHelper helper = new DatabaseHelper(context)) {
                SyncResult sync = new SyncManager(new RetrofitSyncApi(prefs), repository, prefs, null).sync();
                assertTrue("Attendance Pull: " + sync.getErrorType(), sync.isSuccess());
                try (Cursor cursor = helper.getReadableDatabase().rawQuery("SELECT student_id,subject_id,checkin_date,checkin_time "
                        + "FROM checkin_history WHERE student_id=?", new String[]{id})) {
                    assertTrue(cursor.moveToFirst());
                    assertEquals(id, cursor.getString(0));
                    assertEquals(SUBJECT, cursor.getString(1));
                    assertEquals(DatabaseHelper.dateKey(date), DatabaseHelper.dateKey(cursor.getString(2)));
                    assertEquals(time, cursor.getString(3));
                    assertFalse(cursor.moveToNext());
                }
                record("attendanceReconciled", "API and Android SQLite agree on student, subject, date, time and one row");
            }
        } finally {
            SyncApiFactory.initialize(base);
            context.deleteDatabase("attendance.db");
            context.getSharedPreferences("attendance_sync_preferences", Context.MODE_PRIVATE).edit().clear().commit();
            deleteFixture(id, token);
        }
    }

    @Test public void unavailableServerSurfacesTransportOrGatewayError() throws Exception {
        try (Response response = client.newCall(new Request.Builder().url(url + "api/v1/health").build()).execute()) {
            assertTrue("Expected gateway response, got " + response.code(), response.code() >= 500);
            record("connectionFailure", "HTTP " + response.code());
        } catch (IOException unavailable) {
            record("connectionFailure", unavailable.getClass().getSimpleName());
        }
    }

    private JSONObject login() throws Exception {
        return expect("login", "POST", "api/v1/auth/login", null, json(new JSONObject()
                .put("email", args.getString("server_email")).put("password", args.getString("server_password"))), 200, null);
    }

    private static JSONObject student(String id) throws Exception {
        return new JSONObject().put("student_id", id).put("full_name", "Sinh viên kiểm thử")
                .put("subject_id", SUBJECT).put("checkin_password", "QaFixtureOnly9");
    }

    private static String fixtureId() {
        return "TV7Q" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private static RequestBody json(JSONObject object) {
        return RequestBody.create(JSON, object.toString());
    }

    private JSONObject expect(String test, String method, String endpoint, String token, RequestBody body,
                              int http, String code) throws Exception {
        Request.Builder request = new Request.Builder().url(url + endpoint).method(method, body);
        if (token != null) request.header("Authorization", "Bearer " + token);
        try (Response response = client.newCall(request.build()).execute()) {
            String bodyText = response.body() == null ? "" : response.body().string();
            JSONObject result = bodyText.startsWith("{") ? new JSONObject(bodyText) : new JSONObject();
            JSONObject error = result.optJSONObject("error");
            String actual = error == null ? "" : error.optString("code");
            record(test, "HTTP " + response.code() + " " + actual);
            assertEquals(test + " (" + actual + ")", http, response.code());
            if (code != null) assertEquals(test, code, actual);
            return result;
        }
    }

    private void deleteFixture(String id, String token) throws Exception {
        Request request = new Request.Builder().url(url + "api/v1/students/" + id)
                .header("Authorization", "Bearer " + token).delete().build();
        try (Response response = client.newCall(request).execute()) {
            record("cleanupFixture", "HTTP " + response.code());
        }
    }

    private static void record(String name, String observed) {
        Bundle item = new Bundle();
        item.putString("tv7_" + name, observed);
        InstrumentationRegistry.getInstrumentation().sendStatus(2, item);
    }
}
