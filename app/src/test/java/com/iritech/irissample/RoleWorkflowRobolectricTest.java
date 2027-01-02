package com.iritech.irissample;

import com.google.gson.JsonObject;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RoleWorkflowRobolectricTest {
    @Test public void notificationOpensMatchingPageWithoutSelectingAnyone() throws Exception {
        FaceReviewActivity.Review review = new FaceReviewActivity.Review();
        review.items = new JSONArray();
        for (int i = 0; i < 10; i++) review.items.put(new JSONObject().put("request_id", "r" + i));
        review.focus = "r9";
        review.focusRequest();
        assertEquals(8, review.start);
        assertTrue(review.selected.isEmpty());
        review.focus = "removed";
        review.focusRequest();
        assertNull(review.focus);
    }

    @Test public void unreadRequestBelongsToOnlyMatchingFilters() {
        AppNotificationStore.NotificationItem item = new AppNotificationStore.NotificationItem(
                "e", AppNotificationStore.TYPE_FACE_REQUEST, "", "", "A", 1L, false);
        assertTrue(NotificationBellDialog.matches(item, 0));
        assertTrue(NotificationBellDialog.matches(item, 1));
        assertFalse(NotificationBellDialog.matches(item, 2));
        assertTrue(NotificationBellDialog.matches(item, 3));
        assertFalse(NotificationBellDialog.matches(item, 4));
    }

    @Test public void successfulHttpAloneCannotConfirmMail() {
        JsonObject body = new JsonObject();
        body.addProperty("sent", "true");
        assertEquals(InvitationHistory.Mail.UNCONFIRMED, InvitationHistory.receipt(retrofit2.Response.success(body)));
        body.addProperty("sent", true);
        assertEquals(InvitationHistory.Mail.SENT, InvitationHistory.receipt(retrofit2.Response.success(body)));
        body.addProperty("sent", false);
        assertEquals(InvitationHistory.Mail.FAILED, InvitationHistory.receipt(retrofit2.Response.success(body)));
    }
}
