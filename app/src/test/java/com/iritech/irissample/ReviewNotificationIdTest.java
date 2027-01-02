package com.iritech.irissample;

import android.content.Context;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static com.iritech.irissample.AppNotificationStore.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReviewNotificationIdTest {
    private static final String FIRST = recipientKey("ADMIN", "first", "https://example.invalid/");
    private static final String SECOND = recipientKey("ADMIN", "second", "https://example.invalid/");
    private static final String ID = "ev-1";
    private static final String PADDED = " \tev-1\n ";
    private Context context;

    @Before public void setUp() {
        context = RuntimeEnvironment.getApplication();
        clearStore();
    }

    @After public void clearStore() {
        context.getSharedPreferences("app_notifications_store", Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    private NotificationItem event(String id) {
        return new NotificationItem(id, TYPE_FACE_REQUEST, "Yêu cầu", "", null, 1L, false);
    }

    @Test public void paddedIdMarksOnlyMatchingEventOnce() {
        assertTrue(recordIfNew(context, FIRST, event(ID)));
        assertTrue(recordIfNew(context, FIRST, event("ev-2")));
        assertTrue(markRead(context, FIRST, PADDED));
        assertFalse(markRead(context, FIRST, ID));
        assertEquals(1, unreadCount(context, FIRST));
        assertTrue(markRead(context, FIRST, "ev-2"));
    }

    @Test public void nullAndBlankIdsLeaveStoreUnchanged() {
        assertTrue(recordIfNew(context, FIRST, event(ID)));
        for (String invalid : new String[] {null, "", " \t\n "}) {
            assertFalse(recordIfNew(context, FIRST, event(invalid)));
            assertFalse(markRead(context, FIRST, invalid));
        }
        assertEquals(1, listForRecipient(context, FIRST).size());
        assertEquals(1, unreadCount(context, FIRST));
    }

    @Test public void duplicateIdsPreserveReadStateInBothOrders() {
        checkDuplicate(FIRST, ID, PADDED);
        checkDuplicate(SECOND, PADDED, ID);
    }

    private void checkDuplicate(String recipient, String original, String duplicate) {
        assertTrue(recordIfNew(context, recipient, event(original)));
        assertEquals(ID, listForRecipient(context, recipient).get(0).eventId);
        assertFalse(recordIfNew(context, recipient, event(duplicate)));
        assertEquals(1, unreadCount(context, recipient));
        assertTrue(markRead(context, recipient, ID));

        // Gửi lại cùng sự kiện không làm mất trạng thái đã đọc.
        assertFalse(recordIfNew(context, recipient, event(duplicate)));
        List<NotificationItem> items = listForRecipient(context, recipient);
        assertEquals(1, items.size());
        assertTrue(items.get(0).read);
    }

    @Test public void sameIdHasIndependentReadStatePerRecipient() {
        assertTrue(recordIfNew(context, FIRST, event(PADDED)));
        assertTrue(recordIfNew(context, SECOND, event(ID)));
        assertTrue(markRead(context, FIRST, PADDED));
        assertEquals(0, unreadCount(context, FIRST));
        assertEquals(1, unreadCount(context, SECOND));
        assertTrue(markRead(context, SECOND, ID));
    }
}
