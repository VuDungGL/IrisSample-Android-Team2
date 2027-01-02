
package com.iritech.irissample;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.manager.SyncManager;
import com.iritech.irissample.sync.data.SQLiteSyncRepository;
import com.iritech.irissample.sync.api.SyncApiFactory;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;
import com.iritech.irissample.sync.worker.SyncWorker;

import android.widget.RadioButton;
import com.iritech.irissample.sync.worker.SyncWorkScheduler;

import androidx.appcompat.widget.SwitchCompat;
import androidx.work.WorkManager;
import androidx.lifecycle.LiveData;
import androidx.work.WorkInfo;

import androidx.lifecycle.ViewModelProvider;
import com.iritech.irissample.ServerSettingsModel.Action;

public class ServerSettingsActivity extends AppCompatActivity {

    private EditText editServerUrl;
    private TextView txtConnectionStatus;
    private AndroidSyncPrefs prefs;
    private boolean busy, manualPending;
    private int connectionCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_server_settings);
        FeatureUi.backArrow(this);

        prefs = new AndroidSyncPrefs(this);

        SwitchCompat switchAutoSync = findViewById(R.id.switchAutoSync);

        TextView txtAutoSyncStatus =
                findViewById(R.id.txtAutoSyncStatus);

        observeAutoSyncStatus(txtAutoSyncStatus);

        RadioButton radioStandalone =
                findViewById(R.id.radioStandalone);

        RadioButton radioServer =
                findViewById(R.id.radioServer);

        describe(radioStandalone, "Không cần mạng. Dữ liệu nằm trong điện thoại này.");
        describe(radioServer, "Nhiều máy dùng chung dữ liệu. Cần mạng và tài khoản máy chủ.");

        // Hiển thị chế độ đã lưu
        if (prefs.isServerMode()) {
            radioServer.setChecked(true);
        } else {
            radioStandalone.setChecked(true);
        }

        // Lưu chế độ khi người dùng chọn
        Runnable useThisDevice = () -> {
            findViewById(R.id.serverActionStatus).setVisibility(View.GONE);
            prefs.setServerMode(false);
            prefs.setAutoSyncEnabled(false);

            switchAutoSync.setChecked(false);

            SyncWorkScheduler.cancelAllSync(
                    getApplicationContext()
            );

            AppNotice.makeText(
                    this,
                    "Dữ liệu chỉ lưu trên máy này",
                    Toast.LENGTH_SHORT
            ).show();
            showSections();
        };
        radioStandalone.setOnClickListener(v -> {
            SQLiteSyncRepository repo = new SQLiteSyncRepository(this);
            int unsent = prefs.isServerMode() ? repo.getPendingCount() + repo.getFailedCount() : 0;
            if (unsent == 0) {
                useThisDevice.run();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle("Còn " + unsent + " thay đổi chưa gửi")
                    .setMessage("Các thay đổi này vẫn nằm trong máy nhưng máy chủ chưa nhận được. "
                            + "Chúng chỉ được gửi khi bạn chuyển lại máy chủ chung.")
                    .setPositiveButton("Vẫn chuyển", (dialog, which) -> useThisDevice.run())
                    .setNegativeButton("Hủy", (dialog, which) -> dialog.cancel())
                    .setOnCancelListener(dialog -> radioServer.setChecked(true))
                    .show();
        });

        ServerSettingsModel model = new ViewModelProvider(this).get(ServerSettingsModel.class);
        radioServer.setOnClickListener(v ->
                model.start(Action.SERVER, null, getPreferences(MODE_PRIVATE)));

        editServerUrl = findViewById(R.id.editServerUrl);
        txtConnectionStatus = findViewById(R.id.txtConnectionStatus);

        Button btnSaveServer = findViewById(R.id.btnSaveServer);
        Button btnTestConnection = findViewById(R.id.btnTestConnection);

        Button btnSyncNow = findViewById(R.id.btnSyncNow);
        TextView txtSyncStatus = findViewById(R.id.txtSyncStatus);

        String manualWorkId = getPreferences(MODE_PRIVATE).getString("manual_sync_id", null);
        if (manualWorkId != null) {
            try {
                observeSyncStatus(UUID.fromString(manualWorkId), btnSyncNow, txtSyncStatus);
            } catch (IllegalArgumentException ignored) {
                getPreferences(MODE_PRIVATE).edit().remove("manual_sync_id").apply();
            }
        }

        String savedUrl = prefs.getServerUrl();
        editServerUrl.setText(savedUrl);
        showSections();

        TextView actionStatus = findViewById(R.id.serverActionStatus);
        androidx.activity.OnBackPressedCallback waitForChange = new androidx.activity.OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() {
                AppNotice.makeText(ServerSettingsActivity.this,
                        "Vui lòng chờ thao tác hoàn tất.", Toast.LENGTH_SHORT).show();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, waitForChange);
        model.state.observe(this, state -> {
            if (state == null) return;
            busy = state.busy;
            waitForChange.setEnabled(busy);
            for (View control : new View[]{radioServer, radioStandalone, switchAutoSync,
                    editServerUrl, btnSaveServer, btnTestConnection}) control.setEnabled(!busy);
            btnSyncNow.setEnabled(!busy && !manualPending);
            actionStatus.setVisibility(busy || state.error != null ? View.VISIBLE : View.GONE);
            actionStatus.setText(busy ? state.action.progress : state.error);
            if (busy) {
                if (state.action == Action.SAVE) connectionCheck++;
                if (state.action == Action.SAVE) txtConnectionStatus.setText("");
                if (state.action == Action.SYNC) {
                    txtSyncStatus.setText("");
                    setManualSyncProgress(true, state.action.progress, txtSyncStatus);
                    actionStatus.setVisibility(View.GONE);
                }
                return;
            }
            if (prefs.isServerMode()) radioServer.setChecked(true);
            else radioStandalone.setChecked(true);
            switchAutoSync.setChecked(prefs.isAutoSyncEnabled());
            showSections();
            if (state.action == Action.SYNC) {
                if (state.work != null) observeSyncStatus(state.work, btnSyncNow, txtSyncStatus);
                else {
                    setManualSyncProgress(false, null, txtSyncStatus);
                    btnSyncNow.setText(R.string.sync_center_retry);
                }
            } else if (state.error == null) {
                if (state.action == Action.SAVE) editServerUrl.setText(prefs.getServerUrl());
                AppNotice.makeText(this, state.action == Action.SERVER
                        ? "Đã chuyển sang máy chủ chung" : "Đã lưu cấu hình máy chủ",
                        Toast.LENGTH_SHORT).show();
            } else if (state.action == Action.SAVE) {
                editServerUrl.setError(state.error);
            }
            model.state.setValue(null);
        });

        btnSaveServer.setOnClickListener(v -> {
            try {
                String url = validateUrl();
                SyncManager manager = SyncManager.getInstanceOrNull();
                if (!url.equals(prefs.getServerUrl()) && manager != null && manager.isSyncingNow()) {
                    editServerUrl.setError("Đang đồng bộ. Vui lòng thử lại sau khi hoàn tất.");
                    return;
                }
                model.start(Action.SAVE, url, getPreferences(MODE_PRIVATE));
            } catch (IllegalArgumentException e) {
                editServerUrl.setError(e.getMessage());
            }
        });

        btnTestConnection.setOnClickListener(v -> testConnection());


        btnSyncNow.setOnClickListener(v -> {
            if (!prefs.isServerMode()) {
                txtSyncStatus.setText("Vui lòng bật chế độ máy chủ");
                AppNotice.makeText(this,
                        "Chỉ đồng bộ khi sử dụng chế độ máy chủ",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String token = prefs.getAuthToken();

            if (token == null || token.trim().isEmpty()) {
                txtSyncStatus.setText("Chưa đăng nhập máy chủ");
                AppNotice.makeText(this,
                        "Cần đăng nhập máy chủ trước khi đồng bộ",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            model.start(Action.SYNC, null, getPreferences(MODE_PRIVATE));
        });

        switchAutoSync.setChecked(prefs.isAutoSyncEnabled());

        switchAutoSync.setOnCheckedChangeListener((buttonView, isChecked) -> {

            if (!isChecked) {
                WorkManager.getInstance(getApplicationContext())
                        .cancelUniqueWork(
                                SyncWorkScheduler.PERIODIC_WORK_NAME
                        );

                prefs.setAutoSyncEnabled(false);

                AppNotice.makeText(this,
                        "Đã tắt tự động đồng bộ",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (!prefs.isServerMode()) {
                switchAutoSync.setChecked(false);

                AppNotice.makeText(this,
                        "Vui lòng bật chế độ máy chủ",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String token = prefs.getAuthToken();

            if (token == null || token.trim().isEmpty()) {
                switchAutoSync.setChecked(false);

                AppNotice.makeText(this,
                        "Cần đăng nhập máy chủ trước khi bật đồng bộ tự động",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                SyncWorkScheduler.schedulePeriodicSync(
                        getApplicationContext()
                );

                prefs.setAutoSyncEnabled(true);

                AppNotice.makeText(this,
                        "Đã lên lịch tự động đồng bộ",
                        Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                switchAutoSync.setChecked(false);

                AppNotice.makeText(this,
                        "Không thể bật đồng bộ tự động. Vui lòng thử lại.",
                        Toast.LENGTH_LONG).show();
            }
        });

    }


    private void observeAutoSyncStatus(TextView txtAutoSyncStatus) {

        WorkManager.getInstance(getApplicationContext())
                .getWorkInfosForUniqueWorkLiveData(
                        SyncWorkScheduler.PERIODIC_WORK_NAME
                )
                .observe(this, workInfos -> {

                    if (workInfos == null || workInfos.isEmpty()) {
                        txtAutoSyncStatus.setText(
                                "Đang tắt"
                        );
                        return;
                    }

                    boolean hasActiveWork = false;
                    boolean isRunning = false;

                    for (WorkInfo info : workInfos) {
                        if (info.getState() == WorkInfo.State.RUNNING) {
                            isRunning = true;
                        }

                        if (info.getState() == WorkInfo.State.ENQUEUED
                                || info.getState() == WorkInfo.State.RUNNING) {
                            hasActiveWork = true;
                        }
                    }

                    if (isRunning) {
                        txtAutoSyncStatus.setText(
                                "Đang đồng bộ..."
                        );
                    } else if (hasActiveWork) {
                        txtAutoSyncStatus.setText(
                                "Đang bật"
                        );
                    } else {
                        txtAutoSyncStatus.setText(
                                "Đang tắt"
                        );
                    }
                });
    }


    private LiveData<WorkInfo> manualSyncWork;

    private void setManualSyncProgress(boolean visible, String message, TextView status) {
        View progress = findViewById(R.id.serverSyncProgress);
        TextView progressText = findViewById(R.id.txtServerSyncProgress);
        if (progress != null) {
            progress.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (progressText != null && message != null) {
            progressText.setText(message);
        }
        if (status != null) {
            status.setVisibility(visible ? View.GONE : View.VISIBLE);
        }
    }

    private void observeSyncStatus(UUID workId, Button button, TextView status) {
        if (manualSyncWork != null) manualSyncWork.removeObservers(this);
        manualPending = true;
        button.setEnabled(false);
        setManualSyncProgress(true, "Đang đồng bộ dữ liệu…", status);
        manualSyncWork = WorkManager.getInstance(this).getWorkInfoByIdLiveData(workId);
        manualSyncWork.observe(this, work -> {
            if (work == null) {
                manualPending = false;
                button.setEnabled(!busy);
                button.setText(R.string.sync_center_retry);
                setManualSyncProgress(false, null, status);
                status.setText("Không tìm thấy yêu cầu đồng bộ.");
                getPreferences(MODE_PRIVATE).edit().remove("manual_sync_id").apply();
                return;
            }
            manualPending = !work.getState().isFinished();
            button.setEnabled(!busy && !manualPending);
            button.setText(work.getState() == WorkInfo.State.FAILED || work.getState() == WorkInfo.State.CANCELLED
                    ? R.string.sync_center_retry : R.string.sync_center_now);
            switch (work.getState()) {
                case ENQUEUED:
                    setManualSyncProgress(true, getString(work.getRunAttemptCount() > 0
                            ? R.string.sync_center_backoff : R.string.sync_center_queued), status);
                    break;
                case BLOCKED:
                    setManualSyncProgress(true, "Đang chờ lượt đồng bộ trước đó…", status);
                    break;
                case RUNNING:
                    setManualSyncProgress(true, "Đang đồng bộ dữ liệu…", status);
                    break;
                case SUCCEEDED:
                case FAILED:
                    setManualSyncProgress(false, null, status);
                    String message = work.getOutputData().getString(SyncWorker.OUTPUT_MESSAGE);
                    status.setText(message != null ? message : work.getState() == WorkInfo.State.SUCCEEDED
                            ? "Đồng bộ thành công." : "Đồng bộ thất bại.");
                    break;
                case CANCELLED:
                    setManualSyncProgress(false, null, status);
                    status.setText("Yêu cầu đồng bộ đã bị hủy.");
                    break;
            }
        });
    }

    /** Chỉ bày phần đang dùng được: địa chỉ khi chọn máy chủ, đồng bộ khi đã đăng nhập máy chủ. */
    private void showSections() {
        boolean server = prefs.isServerMode();
        String token = prefs.getAuthToken();
        boolean signedIn = server && token != null && !token.trim().isEmpty();
        findViewById(R.id.sectionServer).setVisibility(server ? View.VISIBLE : View.GONE);
        findViewById(R.id.sectionSync).setVisibility(signedIn ? View.VISIBLE : View.GONE);
    }

    private void showConnection(String message, int color) {
        txtConnectionStatus.setText(message);
        txtConnectionStatus.setTextColor(ContextCompat.getColor(this, color));
    }

    private void describe(RadioButton choice, String hint) {
        SpannableStringBuilder text = new SpannableStringBuilder(choice.getText());
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), 0);
        int start = text.append("\n").length();
        text.append(hint);
        text.setSpan(new RelativeSizeSpan(0.875f), start, text.length(), 0);
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.colorTextSecondary)),
                start, text.length(), 0);
        choice.setText(text);
    }

    private String validateUrl() {
        String raw = editServerUrl.getText().toString().trim();

        if (raw.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ máy chủ");
        }

        return SyncApiFactory.normalizeAndValidateBaseUrl(raw);
    }

    private void testConnection() {
        final String baseUrl;

        try {
            baseUrl = validateUrl();
        } catch (IllegalArgumentException e) {
            editServerUrl.setError(e.getMessage());
            return;
        }

        int check = ++connectionCheck;
        showConnection("Đang kiểm tra...", R.color.colorTextSecondary);

        new Thread(() -> {
            HttpURLConnection connection = null;
            String result;
            boolean connected = false;

            try {
                URL url = new URL(baseUrl + "health");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int status = connection.getResponseCode();

                if (status >= 200 && status < 300) {
                    result = "Kết nối được máy chủ";
                    connected = true;
                } else {
                    result = "Máy chủ có trả lời nhưng báo lỗi (mã " + status + ").";
                }
            } catch (Exception e) {
                result = "Không kết nối được. Hãy kiểm tra địa chỉ và mạng.";
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            final String message = result;
            final int color = connected ? R.color.colorSuccess : R.color.colorDangerText;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed() && check == connectionCheck) {
                    showConnection(message, color);
                }
            });

        }).start();
    }
}
