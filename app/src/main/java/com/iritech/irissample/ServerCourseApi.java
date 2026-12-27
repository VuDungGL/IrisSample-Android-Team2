package com.iritech.irissample;

import android.content.Context;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.iritech.irissample.network.ApiError;
import com.iritech.irissample.sync.api.SyncApiFactory;
import com.iritech.irissample.sync.api.SyncApiService;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Screen-owned REST reads/writes; never inserts a local attendance or Outbox row. */
final class ServerCourseApi {
    interface Result<T> { void done(T data, String error); }
    private final Context app;
    private final String subject;
    private final ExistingStudentEnrollmentRepository actor;
    private final SyncApiService api;
    private final List<Call<?>> calls = new ArrayList<>();
    private boolean closed;
    ServerCourseApi(Context context, String subject) {
        app = context.getApplicationContext(); this.subject = subject;
        actor = new ExistingStudentEnrollmentRepository(app, subject, ExistingStudentEnrollmentRepository.identity(app));
        api = SyncApiFactory.createPhotoService(app);
    }
    private boolean current() {
        return !closed && actor.sameIdentity() && new AndroidSyncPrefs(app).isServerMode()
                && AccessPolicy.can(DatabaseHelper.getInstance(app), subject == null
                    ? AccessPolicy.Action.SUBJECT_LIST : AccessPolicy.Action.ATTENDANCE, subject);
    }
    void cancel() {
        closed = true;
        for (Call<?> call : calls) call.cancel();
        calls.clear();
    }
    private <T> void send(Call<T> call, int expectedStatus, Result<T> result) {
        if (!current()) { result.done(null, "FORBIDDEN"); return; }
        calls.add(call);
        call.enqueue(new Callback<T>() {
            @Override public void onResponse(Call<T> request, Response<T> response) {
                calls.remove(request);
                if (closed || request.isCanceled()) return;
                if (!current()) { result.done(null, "FORBIDDEN"); return; }
                if (response.code() == expectedStatus) result.done(response.body(), null);
                else {
                    String code = ApiError.parse(response).code;
                    if (response.code() == 401) code = "UNAUTHORIZED";
                    else if (response.code() == 403) code = "FORBIDDEN";
                    result.done(null, code.isEmpty() ? "INVALID_RESPONSE" : code);
                }
            }
            @Override public void onFailure(Call<T> request, Throwable failure) {
                calls.remove(request);
                if (!closed && !request.isCanceled()) result.done(null, "NETWORK");
            }
        });
    }
    void summary(String from, String to, Result<ServerCourseSummary> result) {
        send(api.attendanceSummary(subject, isoDate(from), isoDate(to)), 200, (body, error) -> {
            if (error == null && (body == null || !body.validFor(subject))) error = "INVALID_RESPONSE";
            result.done(error == null ? body : null, error);
        });
    }
    void unenroll(String student, Result<Void> result) {
        if (!AccessPolicy.can(DatabaseHelper.getInstance(app), AccessPolicy.Action.STUDENT_UNENROLL, subject)) {
            result.done(null, "FORBIDDEN"); return;
        }
        send(api.unenroll(subject, student), 204, result); // Retrofit skips a body for HTTP 204.
    }
    void subjectCount(Result<Integer> result) {
        send(api.subject(subject), 200, (body, error) -> {
            if (error != null) { result.done(null, error); return; }
            JsonObject row = body != null && body.has("subject") && body.get("subject").isJsonObject()
                    ? body.getAsJsonObject("subject") : body;
            Integer count = count(row);
            result.done(count, count == null ? "INVALID_RESPONSE" : null);
        });
    }
    void counts(Result<Map<String,Integer>> result) { countPage(0, new LinkedHashMap<>(), result); }
    private void countPage(int offset, Map<String,Integer> counts, Result<Map<String,Integer>> result) {
        send(api.subjects(100, offset), 200, (body, error) -> {
            if (error != null) { result.done(null, error); return; }
            try {
                JsonArray rows = body.has("items") ? body.getAsJsonArray("items") : body.getAsJsonArray("subjects");
                int total = body.get("total").getAsInt();
                if (rows == null || total < offset || rows.size() == 0 && offset < total
                        || rows.size() > 100 || offset + rows.size() > total) throw new IllegalArgumentException();
                for (JsonElement value : rows) {
                    JsonObject row = value.getAsJsonObject();
                    String id = row.get("subject_id").getAsString();
                    Integer count = count(row);
                    if (id.trim().isEmpty() || count == null || counts.put(id, count) != null) throw new IllegalArgumentException();
                }
                int next = offset + rows.size();
                if (next < total) countPage(next, counts, result);
                else result.done(counts, null);
            } catch (RuntimeException malformed) { result.done(null, "INVALID_RESPONSE"); }
        });
    }
    static Integer count(JsonObject row) {
        try {
            JsonElement value = row == null ? null : row.get("student_count");
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return null;
            double number = value.getAsDouble();
            return number >= 0 && number <= Integer.MAX_VALUE && number == Math.rint(number) ? (int) number : null;
        } catch (RuntimeException malformed) { return null; }
    }
    static String isoDate(String date) {
        if (date == null || date.trim().isEmpty()) return null;
        String key = DatabaseHelper.dateKey(date);
        if (!key.matches("\\d{8}")) throw new IllegalArgumentException("Invalid date filter");
        String iso = key.substring(0,4) + "-" + key.substring(4,6) + "-" + key.substring(6,8);
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT);
        format.setLenient(false);
        try { format.parse(iso); return iso; }
        catch (java.text.ParseException invalid) { throw new IllegalArgumentException("Invalid date filter", invalid); }
    }
}
