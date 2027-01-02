package com.iritech.irissample;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

/**
 * In-app notification bell dialog: groups items into "Hôm nay" and "Trước đó",
 * supports marking individual items read or marking all read, and keeps read state
 * completely independent of live pending approval counts.
 */
final class NotificationBellDialog {
    interface OnOpenItem {
        void open(AppNotificationStore.NotificationItem item);
    }

    private NotificationBellDialog() {}

    static void show(Activity activity, String recipientKey, Runnable onBadgeChanged, OnOpenItem onOpen) {
        if (activity == null || activity.isFinishing() || recipientKey == null || recipientKey.isEmpty()) {
            return;
        }
        List<AppNotificationStore.NotificationItem> all =
                AppNotificationStore.listForRecipient(activity, recipientKey);
        int unread = AppNotificationStore.unreadCount(activity, recipientKey);
        ScrollView scroll = new ScrollView(activity);
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = FeatureUi.dp(activity, 16);
        container.setPadding(pad, FeatureUi.dp(activity, 8), pad, pad);
        scroll.addView(container);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(unread > 0 ? "Thông báo (" + unread + " chưa đọc)" : "Thông báo")
                .setView(scroll)
                .setNegativeButton("Đóng", null);

        if (unread > 0) {
            builder.setPositiveButton("Đọc tất cả", (d, w) -> {
                AppNotificationStore.markAllRead(activity, recipientKey);
                if (onBadgeChanged != null) onBadgeChanged.run();
            });
        }

        AlertDialog dialog = builder.create();

        FilterChips filter = new FilterChips(activity, null);
        container.addView(filter);
        LinearLayout rows = new LinearLayout(activity);
        rows.setOrientation(LinearLayout.VERTICAL);
        container.addView(rows);
        String[] labels = {"Tất cả", "Chưa đọc", "Đã đọc", "Yêu cầu duyệt", "Kết quả duyệt"};
        FilterChips.OnPick pick = new FilterChips.OnPick() {
            @Override public void onPick(int index) {
                filter.show(labels, index, this);
                rows.removeAllViews();
                long now = System.currentTimeMillis();
                for (boolean today : new boolean[]{true, false}) {
                    boolean header = false;
                    for (AppNotificationStore.NotificationItem item : all) {
                        if (!matches(item, index) || AppNotificationStore.isTodayVietnam(item.createdAtMs, now) != today)
                            continue;
                        if (!header) addSectionHeader(activity, rows, today ? "Hôm nay" : "Trước đó");
                        header = true;
                        addRow(activity, rows, item, recipientKey, dialog, onBadgeChanged, onOpen);
                    }
                }
                if (rows.getChildCount() == 0) FeatureUi.text(rows, all.isEmpty()
                        ? "Chưa có thông báo nào." : "Không có thông báo phù hợp.");
            }
        };
        pick.onPick(0);
        dialog.show();
    }

    static boolean matches(AppNotificationStore.NotificationItem item, int index) {
        switch (index) {
            case 1: return !item.read;
            case 2: return item.read;
            case 3: return AppNotificationStore.TYPE_FACE_REQUEST.equals(item.type);
            case 4: return AppNotificationStore.TYPE_FACE_STATUS.equals(item.type);
            default: return true;
        }
    }

    private static void addSectionHeader(Activity activity, LinearLayout parent, String label) {
        TextView header = new TextView(activity);
        header.setText(label);
        header.setTextSize(12f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextColor(ContextCompat.getColor(activity, R.color.home_muted));
        header.setPadding(0, FeatureUi.dp(activity, 10), 0, FeatureUi.dp(activity, 6));
        parent.addView(header);
    }

    private static void addRow(Activity activity, LinearLayout parent,
                               AppNotificationStore.NotificationItem item,
                               String recipientKey, AlertDialog dialog,
                               Runnable onBadgeChanged, OnOpenItem onOpen) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setMinimumHeight(FeatureUi.dp(activity, 48));
        row.setGravity(Gravity.CENTER_VERTICAL);
        int vPad = FeatureUi.dp(activity, 10);
        int hPad = FeatureUi.dp(activity, 8);
        row.setPadding(hPad, vPad, hPad, vPad);
        row.setClickable(true);
        row.setFocusable(true);

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(activity);
        title.setText(item.title);
        title.setTextSize(14f);
        title.setTypeface(item.read ? Typeface.DEFAULT : Typeface.DEFAULT_BOLD);
        title.setTextColor(ContextCompat.getColor(activity, R.color.home_ink));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        top.addView(title, titleParams);

        TextView badge = new TextView(activity);
        badge.setText(item.read ? "Đã đọc" : "● Mới");
        badge.setTextSize(11f);
        badge.setTypeface(item.read ? Typeface.DEFAULT : Typeface.DEFAULT_BOLD);
        badge.setTextColor(ContextCompat.getColor(activity,
                item.read ? R.color.home_muted : R.color.home_accent));
        top.addView(badge);

        row.addView(top);

        if (!item.body.isEmpty()) {
            TextView body = new TextView(activity);
            body.setText(item.body);
            body.setTextSize(13f);
            body.setTextColor(ContextCompat.getColor(activity, R.color.home_muted));
            body.setPadding(0, FeatureUi.dp(activity, 3), 0, 0);
            row.addView(body);
        }

        row.setOnClickListener(v -> {
            AppNotificationStore.markRead(activity, recipientKey, item.eventId);
            if (onBadgeChanged != null) onBadgeChanged.run();
            dialog.dismiss();
            if (onOpen != null) onOpen.open(item);
        });

        parent.addView(row);

        View divider = new View(activity);
        divider.setBackgroundColor(ContextCompat.getColor(activity, R.color.colorDivider));
        parent.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, FeatureUi.dp(activity, 1)));
    }
}
