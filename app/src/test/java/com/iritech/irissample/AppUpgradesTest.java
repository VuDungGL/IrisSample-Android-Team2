package com.iritech.irissample;

import android.content.Context;

import org.robolectric.RuntimeEnvironment;

import com.iritech.irissample.face.R50ModelDownloader;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppUpgradesTest {

    @Test
    public void studentSelfCache_savesLoadsAndClearsPerStudent() {
        Context context = RuntimeEnvironment.getApplication();
        StudentSelfCache.clear(context, "SV001");

        StudentSelfApi.Course course = new StudentSelfApi.Course();
        course.subject_id = "SUB1";
        course.subject_name = "Lập trình Android";
        StudentSelfApi.CoursePage page = new StudentSelfApi.CoursePage();
        page.items = Collections.singletonList(course);
        page.total = 1;

        StudentSelfCache.saveCourses(context, "SV001", page);
        StudentSelfApi.CoursePage loaded = StudentSelfCache.loadCourses(context, "SV001");
        assertNotNull(loaded);
        assertEquals(1, loaded.items.size());
        assertEquals("SUB1", loaded.items.get(0).subject_id);
        assertFalse(StudentSelfCache.savedAtLabel(context, "SV001").isEmpty());
        assertNull(StudentSelfCache.loadCourses(context, "SV999"));

        StudentSelfCache.clear(context, "SV001");
        assertNull(StudentSelfCache.loadCourses(context, "SV001"));
    }

    @Test
    public void anomalyLogStore_recordsCountsAndRepeatsByStudent() {
        Context context = RuntimeEnvironment.getApplication();
        AnomalyLogStore.record(context, "SUB_TEST", "SV100",
                AnomalyLogStore.TYPE_LIVENESS_FAIL, "Flash không đạt");
        AnomalyLogStore.record(context, "SUB_TEST", "SV100",
                AnomalyLogStore.TYPE_SPOOF_DETECTED, "Phát hiện ảnh màn hình");

        AnomalyLogStore.Summary summary = AnomalyLogStore.loadForSubject(context, "SUB_TEST");
        assertTrue(summary.entries.size() >= 2);
        assertTrue(summary.livenessCount >= 2);
        Integer repeats = summary.repeatByStudent.get("SV100");
        assertNotNull(repeats);
        assertTrue(repeats >= 2);
    }

    @Test
    public void r50ModelDownloader_configuresSourceAndChecksDownloadedState() {
        Context context = RuntimeEnvironment.getApplication();
        R50ModelDownloader.configureSource(context, "https://example.com/w600k_r50.onnx", "ABCDEF");
        assertEquals("https://example.com/w600k_r50.onnx", R50ModelDownloader.getConfiguredUrl(context));
        assertEquals("abcdef", R50ModelDownloader.getConfiguredSha256(context));
        assertFalse(R50ModelDownloader.isDownloaded(context));
    }

    @Test
    public void appSystemNotifier_createsChannelAndDeduplicatesNotificationEvents() {
        Context context = RuntimeEnvironment.getApplication();
        AppSystemNotifier.ensureChannel(context);
        String key = AppNotificationStore.recipientKey("ADMIN", "teacher@test.local", "https://api.test");
        AppNotificationStore.NotificationItem item = new AppNotificationStore.NotificationItem(
                "evt_sys_1", AppNotificationStore.TYPE_FACE_REQUEST,
                "Yêu cầu duyệt khuôn mặt", "Lập trình Android · SV001", "SUB1",
                System.currentTimeMillis(), false);
        assertTrue(AppNotificationStore.recordIfNew(context, key, item));
        assertFalse(AppNotificationStore.recordIfNew(context, key, item));
        assertEquals(1, AppNotificationStore.unreadCount(context, key));
    }
}
