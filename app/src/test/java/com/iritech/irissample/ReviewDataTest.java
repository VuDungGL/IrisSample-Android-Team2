package com.iritech.irissample;

import static org.junit.Assert.*;
import android.content.Context;
import android.os.Environment;
import com.google.gson.JsonObject;
import com.iritech.irissample.sync.data.AndroidSyncPrefs;
import com.iritech.irissample.sync.model.SyncResult;
import java.io.File;
import org.json.JSONArray;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class ReviewDataTest {
    private Context app;
    private AndroidSyncPrefs prefs;

    @Before public void setup() {
        app = RuntimeEnvironment.getApplication();
        prefs = new AndroidSyncPrefs(app);
        prefs.setServerUrl("https://fixture.invalid/");
        prefs.setServerAccountId("QA");
        prefs.setScopeSignature("one");
        prefs.setServerMode(true);
    }

    private AppNotificationStore.NotificationItem item(String id) {
        return new AppNotificationStore.NotificationItem(id, "FACE_STATUS", "QA", null, null, 100L, false);
    }

    // 22. recordIfNew và fromJson loại ID rỗng để tránh báo lưu thành công nhưng mở lại không thấy.
    @Test public void blankEventMustNotBeAcceptedThenDisappear() {
        assertFalse(AppNotificationStore.recordIfNew(app, "qa", item("   ")));
        assertEquals(0, AppNotificationStore.unreadCount(app, "qa"));
    }

    // 22. Theo hợp đồng recordIfNew, gửi lại đúng sự kiện không được làm tăng số chưa đọc.
    @Test public void replayOfSamePaddedIdMustNotDuplicate() {
        assertTrue(AppNotificationStore.recordIfNew(app, "qa", item(" E1 ")));
        assertFalse(AppNotificationStore.recordIfNew(app, "qa", item(" E1 ")));
        assertEquals(1, AppNotificationStore.unreadCount(app, "qa"));
    }

    // 22. recordIfNew kiểm tra null và MAX_ITEMS giới hạn 50 cho từng người nhận, tránh mất tin mới.
    @Test public void notificationRetentionIsPerRecipient() {
        assertFalse(AppNotificationStore.recordIfNew(app, "a", null));
        assertFalse(AppNotificationStore.recordIfNew(app, "a", item(null)));
        assertTrue(AppNotificationStore.recordIfNew(app, "b", item("0")));
        for (int i=0; i<51; i++) assertTrue(AppNotificationStore.recordIfNew(app, "a", item(""+i)));
        assertEquals(50, AppNotificationStore.unreadCount(app, "a"));
        assertFalse(AppNotificationStore.markRead(app, "a", "0"));
        assertEquals(50, AppNotificationStore.markAllRead(app, "a"));
        assertEquals(1, AppNotificationStore.unreadCount(app, "b"));
    }

    // 23. Theo setServerMode và isInitialImportDone, dấu nhập lần đầu phải bền qua vòng Local–Server.
    @Test public void initialImportMarkerSurvivesRoundTrip() {
        prefs.setServerMode(false);
        assertFalse(prefs.isInitialImportDone());
        prefs.setInitialImportDone(true);
        prefs.setServerMode(true);
        prefs.setServerMode(false);
        AndroidSyncPrefs reopened = new AndroidSyncPrefs(app);
        assertFalse(reopened.isServerMode());
        assertTrue(reopened.isInitialImportDone());
        assertEquals("QA", reopened.getServerAccountId());
    }

    // 23. SyncCenterHistory.key ẩn lịch sử khi đổi tài khoản hoặc dùng Local, tránh lộ kết quả.
    @Test public void noHistoryKeyDuringTransitionOrOffline() {
        assertNotNull(SyncCenterHistory.key(app));
        prefs.setAccountTransitionPending(true);
        assertNull(SyncCenterHistory.key(app));
        prefs.setAccountTransitionPending(false);
        prefs.setServerMode(false);
        assertNull(SyncCenterHistory.key(app));
        prefs.setServerMode(true);
        prefs.setServerAccountId(null);
        assertNull(SyncCenterHistory.key(app));
    }

    // 24. finish so khóa phạm vi trước khi ghi để kết quả cũ không lẫn vào phiên khác.
    @Test public void staleHistoryResultDoesNotCrossScopes() {
        String old = SyncCenterHistory.key(app);
        SyncCenterHistory.Ticket t = SyncCenterHistory.begin(app);
        prefs.setScopeSignature("two");
        assertNotEquals(old, SyncCenterHistory.key(app));
        SyncCenterHistory.finish(app, t, SyncResult.success(1,2,0));
        assertEquals(0, SyncCenterHistory.read(app, old).length());
        assertEquals(0, SyncCenterHistory.read(app, SyncCenterHistory.key(app)).length());
    }

    // 24. finish giữ lượt mới và tối đa 29 lượt trước, bỏ kết quả null để lịch sử chính xác.
    @Test public void historyKeepsThirtyMostRecentResults() throws Exception {
        for(int n=0;n<=30;n++) SyncCenterHistory.finish(app,SyncCenterHistory.begin(app),SyncResult.success(n,0,0));
        SyncCenterHistory.finish(app,SyncCenterHistory.begin(app),null);
        JSONArray rows = SyncCenterHistory.read(app,SyncCenterHistory.key(app));
        assertEquals(30,rows.length());
        assertEquals(30,rows.getJSONObject(0).getInt("pushed"));
        assertEquals(1,rows.getJSONObject(29).getInt("pushed"));
    }

    // 24. Theo chú thích lớp SyncCenterHistory, lỗi mạng không được lưu nguyên thông điệp.
    @Test public void historyStoresErrorTypeWithoutMessage() throws Exception {
        SyncCenterHistory.finish(app,SyncCenterHistory.begin(app),
                SyncResult.error(SyncResult.ErrorType.NETWORK_ERROR,"fixture-detail"));
        JSONArray rows=SyncCenterHistory.read(app,SyncCenterHistory.key(app));
        assertEquals("NETWORK_ERROR",rows.getJSONObject(0).getString("type"));
        assertFalse(rows.toString().contains("fixture-detail"));
    }

    // 25. SyncVersionStore.fields dùng danh sách cho phép và deepCopy để tách snapshot khỏi dữ liệu nguồn.
    @Test public void profileSnapshotPreservesExplicitNullAndOmitsUntrackedFields() {
        JsonObject payload = new JsonObject();
        payload.addProperty("email",(String)null);
        payload.addProperty("full_name","Test");
        payload.addProperty("untracked","extra");
        JsonObject snapshot=SyncVersionStore.fields(payload);
        payload.addProperty("full_name","Changed");
        assertEquals(2,snapshot.size());
        assertTrue(snapshot.get("email").isJsonNull());
        assertEquals("Test",snapshot.get("full_name").getAsString());
        assertFalse(snapshot.has("phone"));
    }

    // 26. isOwnedBackup phải kiểm tra thư mục thực và định dạng trước khi cho thao tác với tệp.
    @Test public void backupOwnershipRejectsLookalikes() throws Exception {
        BackupRestoreHelper helper = new BackupRestoreHelper(app);
        File folder=new File(app.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),"IrisSample");
        assertTrue(folder.mkdirs() || folder.isDirectory());
        File good=File.createTempFile("backup_",".enc",folder);
        assertTrue(helper.isOwnedBackup(good));
        assertFalse(helper.isOwnedBackup(null));
        assertFalse(helper.isOwnedBackup(new File(folder,"./"+good.getName())));
        assertFalse(helper.isOwnedBackup(File.createTempFile("backup_",".enc",app.getCacheDir())));
        assertFalse(helper.isOwnedBackup(File.createTempFile("backup_",".txt",folder)));
    }
}
