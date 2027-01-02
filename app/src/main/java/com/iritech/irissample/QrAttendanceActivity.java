package com.iritech.irissample;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.worker.SyncWorkScheduler;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.Call;

/** The server owns the class window, rotation and attendance list. */
public final class QrAttendanceActivity extends AppCompatActivity {
    static final String LOCAL_HINT = "Hãy đăng nhập ở chế độ máy chủ để mở mã QR điểm danh.";
    private static final ExecutorService ROSTER = Executors.newSingleThreadExecutor();
    private static final long RECHECK_MS = 3000;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::countDown;
    private final Runnable poll = this::load;
    private final Runnable recheck = this::loadMissing;
    private final Runnable expire = this::expireCode;
    private ExistingStudentEnrollmentRepository identity;
    private AndroidSyncPrefs prefs;
    private String subjectId, sessionId;
    private int requestVersion, period;
    private long rotateAt;
    private boolean closing;
    private Call request;
    private LinearLayout card;
    private TextView title, count, status, note;
    private FilterChips chips;
    private LinearLayout list;
    /** Mã QR thường được chiếu cho cả lớp, nên tên bạn còn thiếu chỉ hiện khi giảng viên bấm xem. */
    private boolean showMissing;
    private int missingCount, missingVersion;
    private JSONArray recent;
    private List<AttendanceRoster.Student> missing;
    private IrisRing ring;
    private QrView qr;
    private Button retry, close;

    static Intent intent(Context context, String subjectId) {
        return new Intent(context, QrAttendanceActivity.class)
                .putExtra("subject_id", subjectId)
                .putExtra("USER_EMAIL", AccessPolicy.email())
                .putExtra("identity", ExistingStudentEnrollmentRepository.identity(context));
    }

    static boolean available(Context context, String subjectId) {
        AndroidSyncPrefs prefs = new AndroidSyncPrefs(context);
        return !TextUtils.isEmpty(subjectId) && prefs.isServerMode()
                && !prefs.isAccountTransitionPending() && !prefs.isScopeInvalid()
                && !TextUtils.isEmpty(prefs.getAuthToken().trim())
                && AccessPolicy.can(DatabaseHelper.getInstance(context), AccessPolicy.Action.ATTENDANCE, subjectId);
    }

    private boolean allowed() {
        if (isFinishing() || isDestroyed()) return false;
        if (AccessPolicy.matchesIntentEmail(getIntent())
                && identity != null && identity.sameIdentity()
                && available(this, subjectId)) return true;
        AppNotice.makeText(this, prefs.isServerMode() ? "Hãy đăng nhập lại bằng tài khoản phụ trách môn học."
                : LOCAL_HINT, Toast.LENGTH_LONG).show();
        finish();
        return false;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new AndroidSyncPrefs(this);
        subjectId = getIntent().getStringExtra("subject_id");
        Bundle actor = getIntent().getBundleExtra("identity");
        if (actor != null) identity = new ExistingStudentEnrollmentRepository(this, subjectId, actor);
        if (!allowed()) return;
        if (state != null) sessionId = state.getString("session");
        if (sessionId == null && !AttendanceRoster.requireStudents(this, subjectId)) { finish(); return; }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout page = FeatureUi.screen(this, "Điểm danh bằng QR");
        status = new TextView(this);
        FeatureUi.status(status);
        page.addView(status, -1, -2);
        status.setText("Đang tải mã QR…");

        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setVisibility(View.GONE);
        page.addView(card, -1, -2);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(16), dp(8), dp(8), dp(8));
        card.addView(head, -1, -2);
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        head.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        ring = new IrisRing(this, null);
        head.addView(ring, dp(78), dp(78));
        int ink = CourseTone.forSubject(subjectId).paint(head, ring);
        title = line(labels);
        title.setMaxLines(2);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ink);
        count = line(labels);
        count.setMaxLines(2);
        count.setTextSize(14);
        count.setTextColor(ink);
        qr = new QrView(this);
        card.addView(qr, -1, -2);

        retry = FeatureUi.button(page, "Thử lại");
        retry.setVisibility(View.GONE);
        retry.setOnClickListener(v -> load());
        chips = new FilterChips(this, null);
        LinearLayout.LayoutParams chipPlace = new LinearLayout.LayoutParams(-1, -2);
        chipPlace.topMargin = dp(12);
        page.addView(chips, chipPlace);
        note = line(page);
        note.setMaxLines(3);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        page.addView(list, -1, -2);

        // Danh sách có thể dài, nên nút kết thúc nằm ngoài phần cuộn.
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        int gutter = getResources().getDimensionPixelSize(R.dimen.ui_gutter);
        footer.setPadding(gutter, dp(8), gutter, dp(8));
        ((LinearLayout) page.getParent().getParent()).addView(footer, -1, -2);
        close = FeatureUi.button(footer, "Kết thúc");
        FeatureUi.primary(close);
        close.setVisibility(sessionId == null ? View.GONE : View.VISIBLE);
        close.setOnClickListener(v -> endSession());
        hideSession();
    }

    private int dp(int value) { return FeatureUi.dp(this, value); }

    private TextView line(LinearLayout parent) {
        TextView text = new TextView(this);
        FeatureUi.body(text);
        text.setMaxLines(1);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setPadding(0, dp(4), 0, dp(4));
        parent.addView(text, -1, -2);
        return text;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("session", sessionId);
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!closing && !isFinishing()) load();
    }

    @Override protected void onPause() {
        stopPolling();
        if (card != null) hideSession();
        super.onPause();
    }

    @Override protected void onDestroy() {
        stopPolling();
        if (isFinishing() || closing) {
            AppSystemNotifier.cancelOngoingQrSession(this);
        }
        super.onDestroy();
    }

    private void stopPolling() {
        timer.removeCallbacksAndMessages(null);
        requestVersion++;
        if (request != null) request.cancel();
        request = null;
    }

    void load() {
        if (closing || !allowed()) return;
        timer.removeCallbacks(poll);
        timer.removeCallbacks(expire);
        long usable = acceptedUntil() - SystemClock.elapsedRealtime();
        if (sessionId != null && usable <= 0) hideSession();
        else if (card.getVisibility() == View.VISIBLE) timer.postDelayed(expire, usable);
        if (request != null) { request.cancel(); request = null; }
        retry.setVisibility(View.GONE);
        if (card.getVisibility() != View.VISIBLE) status.setText("Đang tải mã QR…");
        int version = ++requestVersion;

        QrApi.Callback callback = (data, error, attempts) -> {
            if (version != requestVersion || !allowed()) return;
            request = null;
            if ("QR_CLOSED".equals(error)) {
                done(QrApi.message(error, attempts));
            } else if (("NETWORK".equals(error) || "SERVICE_UNAVAILABLE".equals(error))
                    && card.getVisibility() == View.VISIBLE) {
                // Mã đang hiện vẫn quét được, nên giữ nguyên trong lúc thử lại.
                status.setText("Mất kết nối máy chủ. Đang thử lại…");
                timer.postDelayed(poll, 3000);
            } else if (error != null) {
                failed(QrApi.message(error, attempts));
                if (sessionId != null && ("NETWORK".equals(error) || "SERVICE_UNAVAILABLE".equals(error)))
                    timer.postDelayed(poll, 5000);
            } else {
                render(data);
                if (card.getVisibility() == View.VISIBLE) {
                    long now = SystemClock.elapsedRealtime();
                    timer.postDelayed(poll, Math.max(100, rotateAt - now));
                }
            }
        };
        if (sessionId != null) {
            request = QrApi.poll(this, sessionId, callback);
        } else {
            request = QrApi.capabilities(this, (data, error, attempts) -> {
                if (version != requestVersion || !allowed()) return;
                if (error != null || !QrApi.supportsPhoto(data)) {
                    callback.onResult(null, error == null ? "QR_UNSUPPORTED" : error, attempts);
                    return;
                }
                if (!AttendanceRoster.requireStudents(this, subjectId)) { finish(); return; }
                request = QrApi.open(this, subjectId, callback);
            });
        }
    }

    /** Máy chủ nhận mã của chu kỳ hiện tại và chu kỳ liền trước; chừa 2 giây cho việc gửi mã. */
    private long acceptedUntil() { return rotateAt + Math.max(0, period - 2) * 1000L; }

    private void expireCode() {
        hideSession();
        status.setText("Đang tải mã QR…");
    }

    /** Tăng sáng khi hiện mã để điện thoại sinh viên dễ đọc, rồi trả lại mức sáng của máy. */
    private void brightness(float value) {
        WindowManager.LayoutParams window = getWindow().getAttributes();
        if (window.screenBrightness == value) return;
        window.screenBrightness = value;
        getWindow().setAttributes(window);
    }

    private void hideSession() {
        card.setVisibility(View.GONE);
        brightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE);
        missingVersion++;
        timer.removeCallbacks(recheck);
        recent = null;
        missing = null;
        chips.setVisibility(View.GONE);
        note.setVisibility(View.GONE);
        list.removeAllViews();
    }

    private void showList() {
        chips.setVisibility(View.VISIBLE);
        chips.show(new String[]{"Vừa điểm danh", "Chưa điểm danh (" + missingCount + ")"},
                showMissing ? 1 : 0, index -> {
                    showMissing = index == 1;
                    showList();
                    if (showMissing) loadMissing();
                });
        list.removeAllViews();
        String message = null;
        if (!showMissing) {
            for (int i = 0; recent != null && i < recent.length(); i++) {
                JSONObject student = recent.optJSONObject(i);
                if (student != null) row(student.optString("checkin_time") + "   " + student.optString("full_name"));
            }
            if (list.getChildCount() == 0) message = "Chưa có sinh viên nào điểm danh.";
        } else if (missingCount == 0) {
            message = "Cả lớp đã điểm danh.";
        } else if (missing == null) {
            message = "Đang tải danh sách…";
        } else {
            for (AttendanceRoster.Student student : missing)
                row((TextUtils.isEmpty(student.name) ? "" : student.name + "   ") + student.id);
            if (missing.size() != missingCount)
                message = "Đang cập nhật. Tên trong danh sách có thể chưa khớp với số trên.";
        }
        note.setText(message);
        note.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void row(String text) {
        TextView row = line(list);
        row.setMaxLines(2); // tên dài không được che mất mã sinh viên
        row.setBackgroundResource(R.drawable.iris_row);
        row.setText(text);
    }

    /** Máy chủ chỉ gửi vài bạn mới nhất; danh sách còn thiếu lấy từ lớp và lượt điểm danh đã đồng bộ về máy. */
    private void loadMissing() {
        timer.removeCallbacks(recheck);
        int version = ++missingVersion;
        if (!showMissing || missingCount == 0 || card.getVisibility() != View.VISIBLE) return;
        Set<String> justScanned = new HashSet<>();
        for (int i = 0; recent != null && i < recent.length(); i++) {
            JSONObject student = recent.optJSONObject(i);
            if (student != null) justScanned.add(student.optString("student_id"));
        }
        Context app = getApplicationContext();
        ROSTER.execute(() -> {
            List<AttendanceRoster.Student> found = new ArrayList<>();
            try {
                for (AttendanceRoster.Student student : AttendanceRoster.missing(app, subjectId))
                    if (!justScanned.contains(student.id)) found.add(student);
            } catch (RuntimeException unavailable) {
                // Đổi tài khoản hoặc cơ sở dữ liệu đang được thay; lượt tải mã kế tiếp sẽ kiểm tra lại quyền.
                return;
            }
            timer.post(() -> missingLoaded(version, found));
        });
    }

    void missingLoaded(int version, List<AttendanceRoster.Student> found) {
        if (version != missingVersion || isFinishing() || isDestroyed() || !identity.sameIdentity()) return;
        missing = found;
        showList();
        if (found.size() == missingCount) return;
        SyncWorkScheduler.triggerForegroundSyncIfServerMode(getApplicationContext());
        timer.postDelayed(recheck, RECHECK_MS);
    }

    private void failed(String message) {
        stopPolling();
        hideSession();
        status.setText(message);
        retry.setVisibility(View.VISIBLE);
    }

    void render(JSONObject data) {
        String id = data.optString("qr_session_id");
        String code = data.optString("code");
        if (TextUtils.isEmpty(id) || !subjectId.equals(data.optString("subject_id"))
                || sessionId != null && !sessionId.equals(id) || !code.startsWith("IRIQR1.")) {
            failed("Mã QR không hợp lệ. Hãy tải lại.");
            return;
        }
        sessionId = id;
        close.setVisibility(View.VISIBLE);
        try {
            qr.setCode(code);
        } catch (WriterException | IllegalArgumentException invalid) {
            failed("Không thể hiển thị mã QR. Hãy tải lại.");
            return;
        }
        status.setText("");
        card.setVisibility(View.VISIBLE);
        timer.removeCallbacks(expire);
        brightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL);
        String subjectName = data.optString("subject_name");
        int checkedIn = data.optInt("checked_in");
        int enrolled = data.optInt("enrolled");
        title.setText(subjectName);
        count.setText(checkedIn + "/" + enrolled + " sinh viên đã điểm danh");
        AppSystemNotifier.showOngoingQrSession(this, subjectId, subjectName, checkedIn, enrolled);
        recent = data.optJSONArray("recent");
        missingCount = Math.max(0, data.optInt("enrolled") - data.optInt("checked_in"));
        showList();
        loadMissing();
        int rotate = data.optInt("rotate_seconds", 15);
        period = rotate > 0 ? rotate : 15;
        double refresh = data.optDouble("refresh_in", period);
        if (Double.isNaN(refresh) || Double.isInfinite(refresh) || refresh < 0) refresh = period;
        rotateAt = SystemClock.elapsedRealtime() + Math.round(refresh * 1000);
        timer.removeCallbacks(tick);
        countDown();
    }

    private void countDown() {
        long remaining = rotateAt - SystemClock.elapsedRealtime();
        int seconds = (int) Math.max(0, (remaining + 999) / 1000);
        ring.show(period, seconds, seconds + "s", "đổi mã");
        if (remaining > 0) timer.postDelayed(tick, (remaining - 1) % 1000 + 1);
    }

    private void endSession() {
        if (closing || sessionId == null || !allowed()) return;
        stopPolling();
        closing = true;
        close.setEnabled(false);
        retry.setVisibility(View.GONE);
        hideSession();
        status.setText("Đang kết thúc điểm danh…");
        // Closing is an explicit user action. Let it complete even if the screen goes away.
        QrApi.close(this, sessionId, (data, error, attempts) -> {
            closing = false;
            if ("QR_CLOSED".equals(error) || error == null && data != null && data.optBoolean("closed")) {
                done("Đã kết thúc điểm danh.");
            } else if (allowed()) {
                close.setEnabled(true);
                status.setText("Chưa xác nhận được việc kết thúc. "
                        + QrApi.message(error == null ? "NETWORK" : error, attempts));
            }
        });
    }

    private void done(String message) {
        AppSystemNotifier.cancelOngoingQrSession(this);
        if (identity.sameIdentity())
            SyncWorkScheduler.triggerSyncIfServerMode(getApplicationContext());
        if (!allowed()) return;
        AppNotice.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    /** Draw whole modules, including ZXing's four-module quiet zone, without interpolation. */
    private static final class QrView extends View {
        private final Paint black = new Paint();
        private String code;
        private BitMatrix matrix;

        QrView(Context context) {
            super(context);
            setTag("attendance-qr");
            setContentDescription("Mã QR điểm danh");
            setBackgroundColor(Color.WHITE);
            if (android.os.Build.VERSION.SDK_INT >= 29) setForceDarkAllowed(false);
            black.setColor(Color.BLACK);
        }

        void setCode(String value) throws WriterException {
            if (value.equals(code)) return;
            matrix = new QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 1, 1);
            code = value;
            invalidate();
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(width, Math.min(width, FeatureUi.dp(getContext(), 480)));
        }

        @Override protected void onDraw(Canvas canvas) {
            if (matrix == null) return;
            int n = matrix.getWidth();
            int step = Math.min(getWidth(), getHeight()) / n;
            int left = (getWidth() - step * n) / 2;
            int top = (getHeight() - step * n) / 2;
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    if (!matrix.get(x, y)) continue;
                    int l = left + step * x, t = top + step * y;
                    canvas.drawRect(l, t, l + step, t + step, black);
                }
            }
        }
    }
}
