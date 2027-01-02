package com.iritech.irissample;

import android.app.Application;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.iritech.irissample.sync.api.SyncApiFactory;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.data.SQLiteSyncRepository;
import com.iritech.irissample.sync.manager.SyncManager;
import com.iritech.irissample.sync.worker.SyncWorkScheduler;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Giữ một thao tác khi xoay màn hình, không giữ Activity trong luồng nền. */
public final class ServerSettingsModel extends AndroidViewModel {
    enum Action {
        SERVER("Đang chuẩn bị dữ liệu trên máy…"),
        SAVE("Đang kiểm tra hàng đợi và lưu địa chỉ…"),
        SYNC("Đang chuẩn bị gửi lại dữ liệu…");

        final String progress;
        Action(String progress) { this.progress = progress; }
    }

    static final class State {
        final Action action;
        final boolean busy;
        final String error;
        final UUID work;
        State(Action action, boolean busy, String error, UUID work) {
            this.action = action;
            this.busy = busy;
            this.error = error;
            this.work = work;
        }
    }

    final MutableLiveData<State> state = new MutableLiveData<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final AndroidSyncPrefs prefs;

    public ServerSettingsModel(Application app) {
        super(app);
        prefs = new AndroidSyncPrefs(app);
    }

    void start(Action action, String url, SharedPreferences screen) {
        if (state.getValue() != null && state.getValue().busy) return;
        long generation = prefs.getSessionGeneration();
        String original = prefs.getServerUrl();
        boolean server = prefs.isServerMode();
        state.setValue(new State(action, true, null, null));
        worker.execute(() -> {
            UUID work = null;
            String error = null;
            try {
                // Cùng thứ tự khóa với chuyển tài khoản và đồng bộ nền.
                synchronized (SyncWorkScheduler.class) {
                    if (worker.isShutdown()) return;
                    if (generation != prefs.getSessionGeneration() || server != prefs.isServerMode()
                            || !original.equals(prefs.getServerUrl()) || prefs.isAccountTransitionPending()) {
                        error = "Phiên làm việc đã thay đổi. Hãy mở lại cấu hình.";
                    } else if (action == Action.SERVER) {
                        enableServer();
                        try {
                            SyncWorkScheduler.triggerSyncIfServerMode(getApplication());
                        } catch (RuntimeException unavailable) {
                            error = "Đã chuyển chế độ. Dữ liệu chưa gửi vẫn trên máy. Hãy thử đồng bộ lại.";
                        }
                    } else if (action == Action.SAVE) {
                        error = saveUrl(url);
                    } else if (server && !prefs.getAuthToken().trim().isEmpty()) {
                        new SQLiteSyncRepository(getApplication()).retryFailedChanges();
                        work = SyncWorkScheduler.triggerImmediateSync(getApplication());
                        screen.edit().putString("manual_sync_id", work.toString()).apply();
                    } else {
                        error = "Hãy đăng nhập máy chủ trước khi đồng bộ.";
                    }
                }
            } catch (RuntimeException failure) {
                error = "Chưa hoàn tất. Dữ liệu chưa gửi vẫn trên máy. Hãy thử lại.";
            }
            state.postValue(new State(action, false, error, work));
        });
    }

    private void enableServer() {
        synchronized (DatabaseWriteLock.class) {
            DatabaseHelper helper = DatabaseHelper.getInstance(getApplication());
            boolean firstImport = !prefs.isServerMode() && !prefs.isInitialImportDone();
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                // enqueueAllForSync đã loại dữ liệu mẫu trước khi thêm vào hàng đợi.
                if (firstImport) helper.enqueueAllForSync();
                else DemoData.remove(helper);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            if (firstImport) prefs.setInitialImportDone(true);
            prefs.setServerMode(true);
        }
    }

    private String saveUrl(String url) {
        String raw = prefs.hasConfiguredServer() ? prefs.getServerUrl() : "";
        String old = raw.trim().isEmpty() ? "" : SyncApiFactory.normalizeAndValidateBaseUrl(raw);
        if (!url.equals(old)) {
            SyncManager running = SyncManager.getInstanceOrNull();
            if (running != null && running.isSyncingNow()) {
                return "Đang đồng bộ. Vui lòng thử lại sau khi hoàn tất.";
            }
            synchronized (DatabaseWriteLock.class) {
                if (!old.isEmpty() && prefs.isInitialImportDone()) {
                    // Kiểm tra và xóa trong cùng giao dịch để không mất thay đổi vừa ghi.
                    DatabaseHelper helper = DatabaseHelper.getInstance(getApplication());
                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.beginTransaction();
                    try {
                        SQLiteSyncRepository repo = new SQLiteSyncRepository(getApplication());
                        if (repo.getPendingCount() > 0 || repo.getFailedCount() > 0) {
                            return "Còn dữ liệu chưa gửi lên máy chủ cũ. Hãy đồng bộ trước khi đổi máy chủ.";
                        }
                        helper.clearServerCache();
                        db.setTransactionSuccessful();
                    } finally {
                        db.endTransaction();
                    }
                    prefs.setLastSeq(0);
                    prefs.setLastSyncTime(0);
                    prefs.setScopeSignature(null);
                    prefs.setScopeInvalid(false);
                    prefs.setInitialImportDone(true);
                }
                SyncWorkScheduler.cancelAllSync(getApplication());
                prefs.setAutoSyncEnabled(false);
                prefs.clearAuthSession();
            }
        }
        prefs.setServerUrl(url);
        SyncApiFactory.clearCache();
        return null;
    }

    @Override protected void onCleared() {
        worker.shutdown();
    }
}
