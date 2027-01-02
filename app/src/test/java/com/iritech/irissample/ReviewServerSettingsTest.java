package com.iritech.irissample;

import android.app.Application;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Looper;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.worker.SyncWorkScheduler;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 29, application = Application.class)
public class ReviewServerSettingsTest {
    private Application app;
    private AndroidSyncPrefs prefs;
    private ServerSettingsModel model;
    private SQLiteDatabase db;

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        DatabaseHelper.resetInstance();
        app.deleteDatabase("attendance.db");
        app.getSharedPreferences("attendance_sync_preferences", Context.MODE_PRIVATE).edit().clear().commit();
        prefs = new AndroidSyncPrefs(app);
        model = new ServerSettingsModel(app);
        db = DatabaseHelper.getInstance(app).getWritableDatabase();
        db.execSQL("DELETE FROM sync_outbox");
    }

    @After public void tearDown() {
        model.onCleared();
        DatabaseHelper.resetInstance();
        app.deleteDatabase("attendance.db");
    }

    private void start(ServerSettingsModel.Action action) {
        model.start(action, "https://new.example.invalid/", app.getSharedPreferences("test_screen", 0));
    }

    private ServerSettingsModel.State awaitResult() throws InterruptedException {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (model.state.getValue().busy && System.nanoTime() < until) {
            shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        assertFalse(model.state.getValue().busy);
        return model.state.getValue();
    }

    // Khóa của lượt đồng bộ chỉ được chặn luồng nền. Nhấn lần hai không được đổi thao tác.
    @Test public void importWaitsOffMainAndIgnoresDuplicateAction() throws Exception {
        synchronized (SyncWorkScheduler.class) {
            start(ServerSettingsModel.Action.SERVER);
            start(ServerSettingsModel.Action.SAVE);
            assertTrue(model.state.getValue().busy);
            assertEquals(ServerSettingsModel.Action.SERVER, model.state.getValue().action);
            assertFalse(prefs.isServerMode());
        }
        assertNull(awaitResult().error);
        assertTrue(prefs.isInitialImportDone());
        assertTrue(prefs.isServerMode());
        assertFalse(prefs.hasConfiguredServer());
    }

    // Không xóa hàng đợi của máy chủ cũ, kể cả khi bản ghi đã gửi lỗi.
    @Test public void pendingOrFailedRowsBlockUrlChange() throws Exception {
        prefs.setServerMode(true);
        prefs.setServerUrl("https://old.example.invalid/");
        prefs.setLastSeq(17);
        for (String status : new String[]{"PENDING", "FAILED"}) {
            db.execSQL("DELETE FROM sync_outbox");
            db.execSQL("INSERT INTO sync_outbox(uuid,table_name,operation,updated_at,status) "
                    + "VALUES('demo-id','students','UPDATE',1,?)", new Object[]{status});
            start(ServerSettingsModel.Action.SAVE);
            assertNotNull(awaitResult().error);
            assertEquals("https://old.example.invalid/", prefs.getServerUrl());
            assertEquals(17, prefs.getLastSeq());
            assertEquals(1, SyncCenterRepository.count(db, "SELECT count(*) FROM sync_outbox"));
        }
    }

    // Không áp dụng địa chỉ cũ cho phiên mới trong lúc chờ khóa đồng bộ.
    @Test public void staleSaveCannotChangeSession() throws Exception {
        prefs.setServerMode(true);
        prefs.setServerUrl("https://old.example.invalid/");
        synchronized (SyncWorkScheduler.class) {
            start(ServerSettingsModel.Action.SAVE);
            prefs.clearAuthSession();
        }
        assertNotNull(awaitResult().error);
        assertEquals("https://old.example.invalid/", prefs.getServerUrl());
    }

    // Thiếu bảng khi chuẩn bị dữ liệu phải giữ nguyên chế độ cục bộ.
    @Test public void failedPreparationDoesNotPublishServerMode() throws Exception {
        db.execSQL("ALTER TABLE sync_outbox RENAME TO unavailable_queue");
        start(ServerSettingsModel.Action.SERVER);
        assertNotNull(awaitResult().error);
        assertFalse(prefs.isInitialImportDone());
        assertFalse(prefs.isServerMode());
    }
}
