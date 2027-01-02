package com.iritech.irissample;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Màn hình Báo cáo bất thường & Chống gian lận:
 * tổng hợp các lượt trượt Liveness/Anti-Spoof và vắng khi kiểm tra đột xuất.
 */
public final class AnomalyReportActivity extends AppCompatActivity {
    private static final int FILTER_ALL = 0;
    private static final int FILTER_LIVENESS = 1;
    private static final int FILTER_SPOTCHECK = 2;

    private String subjectId;
    private LinearLayout content;
    private int activeFilter = FILTER_ALL;

    static Intent intent(Context context, String subjectId) {
        return new Intent(context, AnomalyReportActivity.class)
                .putExtra("subject_id", subjectId)
                .putExtra("USER_EMAIL", AccessPolicy.email());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        subjectId = getIntent().getStringExtra("subject_id");
        if (!AccessPolicy.matchesIntentEmail(getIntent())
                || !AccessPolicy.require(this, DatabaseHelper.getInstance(this),
                AccessPolicy.Action.ATTENDANCE, subjectId)) {
            return;
        }
        if (savedInstanceState != null) {
            activeFilter = savedInstanceState.getInt("filter", FILTER_ALL);
        }
        content = FeatureUi.screen(this, "Báo cáo bất thường");
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("filter", activeFilter);
        super.onSaveInstanceState(outState);
    }

    private void render() {
        content.removeAllViews();
        AnomalyLogStore.Summary summary = AnomalyLogStore.loadForSubject(this, subjectId);

        String overview = "Tổng sự kiện: " + summary.entries.size()
                + " • Trượt Liveness/Giả mạo: " + summary.livenessCount
                + " • Vắng kiểm tra đột xuất: " + summary.spotCheckMissingCount;
        FeatureUi.text(content, overview);

        FilterChips chips = new FilterChips(this, null);
        chips.show(new String[]{"Tất cả", "Liveness / Giả mạo", "Kiểm tra đột xuất"}, activeFilter, index -> {
            activeFilter = index;
            render();
        });
        content.addView(chips);

        SimpleDateFormat fmt = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault());
        int shown = 0;
        for (AnomalyLogStore.Entry entry : summary.entries) {
            if (!matchesFilter(entry.type)) continue;
            shown++;
            TextView card = new TextView(this);
            SpannableStringBuilder sb = new SpannableStringBuilder();
            String header = entry.studentName + (entry.studentId.isEmpty() ? "" : " (" + entry.studentId + ")");
            sb.append(header);
            sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), 0);

            Integer repeat = summary.repeatByStudent.get(entry.studentId);
            if (repeat != null && repeat >= 2) {
                int start = sb.length();
                sb.append("  • Lặp ").append(String.valueOf(repeat)).append(" lần");
                sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.colorDangerText)),
                        start, sb.length(), 0);
            }

            sb.append("\n");
            int typeStart = sb.length();
            sb.append(AnomalyLogStore.labelForType(entry.type));
            int badgeColor = AnomalyLogStore.TYPE_SPOT_CHECK_MISSING.equals(entry.type)
                    ? R.color.colorWarning : R.color.colorError;
            sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, badgeColor)),
                    typeStart, sb.length(), 0);

            if (entry.detail != null && !entry.detail.trim().isEmpty()) {
                sb.append("\n").append(entry.detail.trim());
            }
            sb.append("\n").append(fmt.format(new Date(entry.occurredAt)));

            card.setText(sb);
            FeatureUi.body(card);
            FeatureUi.card(card);
            content.addView(card);
        }

        if (shown == 0) {
            FeatureUi.text(content, "Chưa ghi nhận bất thường nào trong bộ lọc này.");
        }
    }

    private boolean matchesFilter(String type) {
        if (activeFilter == FILTER_LIVENESS) {
            return AnomalyLogStore.TYPE_LIVENESS_FAIL.equals(type)
                    || AnomalyLogStore.TYPE_SPOOF_DETECTED.equals(type)
                    || AnomalyLogStore.TYPE_FACE_MISMATCH.equals(type);
        }
        if (activeFilter == FILTER_SPOTCHECK) {
            return AnomalyLogStore.TYPE_SPOT_CHECK_MISSING.equals(type);
        }
        return true;
    }
}
