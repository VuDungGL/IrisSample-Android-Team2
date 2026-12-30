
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

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;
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

import java.util.List;

public class ServerSettingsActivity extends AppCompatActivity {

    private EditText editServerUrl;
    private TextView txtConnectionStatus;
    private AndroidSyncPrefs prefs;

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

        describe(radioStandalone, prefs.isOfflineServer()
                ? "Đang dùng dữ liệu máy chủ ngoại tuyến. Nhấn lại để mở dữ liệu riêng trên máy."
                : "Dùng dữ liệu đã tải khi mất mạng. Đăng nhập lại máy chủ để đồng bộ.");
        describe(radioServer, "Nhiều máy dùng chung dữ liệu. Cần mạng và tài khoản máy chủ.");

        // Hiển thị chế độ đã lưu
        if (prefs.isServerMode()) {
            radioServer.setChecked(true);
        } else {
            radioStandalone.setChecked(true);
        }

        // Lưu chế độ khi người dùng chọn
        ModeChange change = new androidx.lifecycle.ViewModelProvider(this).get(ModeChange.class);
        radioStandalone.setOnClickListener(v -> {
            if (prefs.isOfflineServer()) {
                new android.app.AlertDialog.Builder(this).setTitle("Mở dữ liệu riêng trên máy?")
                        .setMessage("Thay đổi ngoại tuyến vẫn được giữ để đồng bộ khi đăng nhập lại máy chủ.")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Mở", (dialog, which) -> change.start(this, false)).show();
            } else change.start(this, false);
        });
        radioServer.setOnClickListener(v -> change.start(this, true));
        change.state.observe(this, stage -> {
            if (stage == ModeChange.Stage.BUSY) {
                progress = new android.app.AlertDialog.Builder(this)
                        .setTitle("Đang chuyển chế độ…")
                        .setView(new android.widget.ProgressBar(this))
                        .setCancelable(false).show();
                return;
            }
            dismissProgress();
            if (stage == ModeChange.Stage.FAILED) {
                (prefs.isServerMode() ? radioServer : radioStandalone).setChecked(true);
                AppNotice.makeText(this, "Chưa thể chuyển chế độ. Vui lòng thử lại.", Toast.LENGTH_LONG).show();
                return;
            }
            showSections();
            returnToLogin();
        });

        editServerUrl = findViewById(R.id.editServerUrl);
        txtConnectionStatus = findViewById(R.id.txtConnectionStatus);

        Button btnSaveServer = findViewById(R.id.btnSaveServer);
        Button btnTestConnection = findViewById(R.id.btnTestConnection);

        Button btnSyncNow = findViewById(R.id.btnSyncNow);
        TextView txtSyncStatus = findViewById(R.id.txtSyncStatus);
        Button btnMigrateLocalData = findViewById(R.id.btnMigrateLocalData);
        TextView txtMigrateLocalStatus = findViewById(R.id.txtMigrateLocalStatus);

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

        btnSaveServer.setOnClickListener(v -> {
            try {
                String url = validateUrl();
                String oldRawUrl = prefs.getServerUrl();
                String oldUrl = oldRawUrl == null || oldRawUrl.trim().isEmpty()
                        ? "" : SyncApiFactory.normalizeAndValidateBaseUrl(oldRawUrl);

                boolean invalidate = !url.equals(oldUrl) && AccessPolicy.email() != null;
                if (!url.equals(oldUrl)) {
                    com.iritech.irissample.sync.manager.SyncManager running =
                            com.iritech.irissample.sync.manager.SyncManager.getInstanceOrNull();
                    if (running != null && running.isSyncingNow()) {
                        editServerUrl.setError("Đang đồng bộ. Vui lòng thử lại sau khi hoàn tất.");
                        return;
                    }
                    if (oldRawUrl != null && !oldRawUrl.trim().isEmpty()
                            && prefs.isInitialImportDone()) {
                        SQLiteSyncRepository repo = new SQLiteSyncRepository(this);
                        if (repo.getPendingCount() > 0 || repo.getFailedCount() > 0) {
                            editServerUrl.setError("Còn dữ liệu chưa gửi lên máy chủ cũ. Hãy đồng bộ trước khi đổi máy chủ.");
                            return;
                        }
                    }
                    SyncWorkScheduler.cancelAllSync(getApplicationContext());
                    if (oldRawUrl != null && !oldRawUrl.trim().isEmpty()
                            && prefs.isInitialImportDone()) {
                        DatabaseHelper.getInstance(this).clearServerCache();
                        prefs.setLastSeq(0);
                        prefs.setLastSyncTime(0);
                        prefs.setScopeSignature(null);
                        prefs.setScopeInvalid(false);
                        prefs.setInitialImportDone(true);
                    }
                    prefs.setAutoSyncEnabled(false);
                    switchAutoSync.setChecked(false);
                    prefs.clearAuthSession();
                }

                prefs.setServerUrl(url);
                SyncApiFactory.clearCache();
                showSections();

                if (invalidate) {
                    AccessPolicy.clearSession(this);
                    returnToLogin();
                    return;
                }
                AppNotice.makeText(this,
                        "Đã lưu cấu hình máy chủ",
                        Toast.LENGTH_SHORT).show();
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

            txtSyncStatus.setText("Đang gửi yêu cầu đồng bộ...");

            try {
                new SQLiteSyncRepository(this).retryFailedChanges();
                UUID workId = SyncWorkScheduler.triggerImmediateSync(getApplicationContext());
                getPreferences(MODE_PRIVATE).edit().putString("manual_sync_id", workId.toString()).apply();
                observeSyncStatus(workId, btnSyncNow, txtSyncStatus);

            } catch (Exception e) {
                txtSyncStatus.setText(
                        "Không thể yêu cầu đồng bộ. Vui lòng thử lại."
                );
            }
        });


        btnMigrateLocalData.setOnClickListener(v -> {
            LocalToServerMigrator.Summary pending = LocalToServerMigrator.countLocalRecords(this);
            if (pending.total() == 0) {
                txtMigrateLocalStatus.setText("Không có dữ liệu Local Mode cần đồng bộ.");
                btnMigrateLocalData.setVisibility(View.GONE);
                return;
            }
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Đẩy dữ liệu từ Local Mode?")
                    .setMessage("Sẽ gộp " + pending.describe()
                            + " vào tài khoản máy chủ hiện tại và đồng bộ lên máy chủ. Dữ liệu trùng mã sẽ được bỏ qua.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Đồng bộ ngay", (d, w) -> {
                        btnMigrateLocalData.setEnabled(false);
                        showSyncProgress(true);
                        txtMigrateLocalStatus.setVisibility(View.VISIBLE);
                        txtMigrateLocalStatus.setText("Đang đồng bộ dữ liệu…");
                        android.content.Context app = getApplicationContext();
                        new Thread(() -> {
                            try {
                                LocalToServerMigrator.Summary migrated = LocalToServerMigrator.migrateToServer(app);
                                runOnUiThread(() -> {
                                    if (isFinishing() || isDestroyed()) return;
                                    btnMigrateLocalData.setEnabled(true);
                                    if (migrated.total() == 0) {
                                        txtMigrateLocalStatus.setText("Tất cả dữ liệu Local Mode đã tồn tại trên tài khoản này.");
                                        return;
                                    }
                                    txtMigrateLocalStatus.setText("Đã đưa vào hàng đợi: " + migrated.describe());
                                    UUID workId = SyncWorkScheduler.triggerImmediateSync(app);
                                    getPreferences(MODE_PRIVATE).edit().putString("manual_sync_id", workId.toString()).apply();
                                    observeSyncStatus(workId, btnSyncNow, txtSyncStatus);
                                });
                            } catch (RuntimeException failure) {
                                runOnUiThread(() -> {
                                    if (isFinishing() || isDestroyed()) return;
                                    showSyncProgress(false);
                                    btnMigrateLocalData.setEnabled(true);
                                    String msg = failure.getMessage() != null ? failure.getMessage()
                                            : "Không thể chuyển dữ liệu Local Mode.";
                                    txtMigrateLocalStatus.setText(msg);
                                    AppNotice.makeText(this, msg, Toast.LENGTH_LONG).show();
                                });
                            }
                        }, "migrate-local-to-server").start();
                    })
                    .show();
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

    private void showSyncProgress(boolean syncing) {
        View progressRow = findViewById(R.id.serverSyncProgress);
        View syncButton = findViewById(R.id.btnSyncNow);
        if (progressRow != null) progressRow.setVisibility(syncing ? View.VISIBLE : View.GONE);
        if (syncButton != null) syncButton.setVisibility(syncing ? View.GONE : View.VISIBLE);
    }

    private void observeSyncStatus(UUID workId, Button button, TextView status) {
        if (manualSyncWork != null) manualSyncWork.removeObservers(this);
        button.setEnabled(false);
        showSyncProgress(true);
        status.setText("");
        manualSyncWork = WorkManager.getInstance(this).getWorkInfoByIdLiveData(workId);
        manualSyncWork.observe(this, work -> {
            if (work == null) {
                button.setEnabled(true);
                showSyncProgress(false);
                status.setText("Không tìm thấy yêu cầu đồng bộ.");
                getPreferences(MODE_PRIVATE).edit().remove("manual_sync_id").apply();
                return;
            }
            boolean finished = work.getState().isFinished();
            button.setEnabled(finished);
            showSyncProgress(!finished);
            switch (work.getState()) {
                case ENQUEUED:
                    status.setText(work.getRunAttemptCount() > 0
                            ? "Đang chờ lượt đồng bộ tiếp theo..." : "");
                    break;
                case BLOCKED:
                    status.setText("Đang chờ lượt đồng bộ trước đó...");
                    break;
                case RUNNING:
                    status.setText("");
                    break;
                case SUCCEEDED:
                case FAILED:
                    String message = work.getOutputData().getString(SyncWorker.OUTPUT_MESSAGE);
                    status.setText(message != null ? message : work.getState() == WorkInfo.State.SUCCEEDED
                            ? "Đồng bộ thành công." : "Đồng bộ thất bại.");
                    showSections();
                    break;
                case CANCELLED:
                    status.setText("Yêu cầu đồng bộ đã bị hủy.");
                    break;
            }
        });
    }

    private android.app.AlertDialog progress;

    private void dismissProgress() {
        if (progress != null) progress.dismiss();
        progress = null;
    }

    @Override protected void onDestroy() {
        dismissProgress();
        super.onDestroy();
    }

    private void returnToLogin() {
        AppNotice.makeText(this, prefs.isServerMode()
                ? "Đăng nhập lại tài khoản máy chủ để đồng bộ thay đổi ngoại tuyến."
                : prefs.isOfflineServer() ? "Đăng nhập bằng tài khoản đã tải dữ liệu để dùng ngoại tuyến."
                : "Đã chuyển về dữ liệu cục bộ. Vui lòng đăng nhập lại.", Toast.LENGTH_LONG).show();
        startActivity(new android.content.Intent(this, LoginActivity.class)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                        | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    public static class ModeChange extends androidx.lifecycle.ViewModel {
        enum Stage { BUSY, DONE, FAILED }
        final androidx.lifecycle.MutableLiveData<Stage> state = new androidx.lifecycle.MutableLiveData<>();

        void start(ServerSettingsActivity screen, boolean server) {
            if (state.getValue() == Stage.BUSY || (server == screen.prefs.isServerMode() && !screen.prefs.isOfflineServer())) return;
            android.content.Context app = screen.getApplicationContext();
            state.setValue(Stage.BUSY);
            new Thread(() -> {
                try {
                    switchMode(app, server);
                    state.postValue(Stage.DONE);
                } catch (RuntimeException failure) {
                    state.postValue(Stage.FAILED);
                }
            }, "switch-storage-mode").start();
        }
    }

    static void switchMode(android.content.Context app, boolean server) {
        SyncWorkScheduler.cancelAllSync(app);
        // Wait off the UI thread for the current sync/login to leave its critical section.
        synchronized (SyncWorkScheduler.class) {
            AndroidSyncPrefs prefs = new AndroidSyncPrefs(app);
            if (prefs.isServerMode() == server && !prefs.isOfflineServer()) return;
            boolean useCache = !server && prefs.isServerMode() && StudentSession.current(app) == null
                    && !prefs.isScopeInvalid() && !prefs.isAccountTransitionPending();
            AccessPolicy.clearSession(app);
            StudentSession.clear();
            AppNotificationStore.cancelSystemNotifications(app);
            NextClassWidget.signedOut(app);
            app.getSharedPreferences("user_prefs", MODE_PRIVATE).edit().clear().apply();
            synchronized (DatabaseWriteLock.class) {
                com.iritech.irissample.database.face.FaceDatabase.closeInstance();
                com.iritech.irissample.sync.manager.SyncManager.releaseForModeChange();
                SyncApiFactory.clearCache();
                ImageCache.clear();
                String owner = useCache ? prefs.getServerAccountId() : null;
                if (owner != null && !owner.isEmpty()) {
                    try (android.database.Cursor row = DatabaseHelper.getInstance(app).getReadableDatabase()
                            .rawQuery("SELECT 1 FROM admin a JOIN sync_meta m ON a.admin_id=m.meta_value "
                                    + "WHERE m.meta_key='server_account_id' AND a.admin_id=?", new String[]{owner})) {
                        if (!row.moveToFirst()) owner = null;
                    }
                } else owner = null;
                prefs.switchStorageMode(server, owner);
            }
        }
    }

    /** Chỉ bày phần đang dùng được: địa chỉ khi chọn máy chủ, đồng bộ khi đã đăng nhập máy chủ. */
    private void showSections() {
        boolean server = prefs.isServerMode();
        String token = prefs.getAuthToken();
        boolean signedIn = server && token != null && !token.trim().isEmpty();
        findViewById(R.id.sectionServer).setVisibility(server ? View.VISIBLE : View.GONE);
        findViewById(R.id.sectionSync).setVisibility(signedIn ? View.VISIBLE : View.GONE);

        View btnMigrate = findViewById(R.id.btnMigrateLocalData);
        TextView txtMigrate = findViewById(R.id.txtMigrateLocalStatus);
        if (btnMigrate != null && txtMigrate != null) {
            String email = AccessPolicy.email();
            String role = signedIn && email != null ? DatabaseHelper.getInstance(this).getAdminRole(email) : null;
            boolean canMigrate = signedIn && ("SUPER_ADMIN".equals(role) || "ADMIN".equals(role));
            LocalToServerMigrator.Summary summary = canMigrate
                    ? LocalToServerMigrator.countLocalRecords(this) : LocalToServerMigrator.Summary.empty();
            if (summary.total() > 0) {
                btnMigrate.setVisibility(View.VISIBLE);
                txtMigrate.setVisibility(View.VISIBLE);
                txtMigrate.setText("Có dữ liệu ở Local Mode: " + summary.describe());
            } else {
                btnMigrate.setVisibility(View.GONE);
                txtMigrate.setVisibility(View.GONE);
            }
        }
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
            runOnUiThread(() -> showConnection(message, color));

        }).start();
    }
}
