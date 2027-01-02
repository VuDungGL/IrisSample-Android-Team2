package com.iritech.irissample;

import android.content.Context;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Biểu đồ cột xếp chồng theo từng buổi học (Có mặt / Có phép / Vắng mặt),
 * tách riêng khỏi AttendanceManagementActivity để dễ bảo trì.
 */
final class AttendanceTrendChartHelper {
    private static final int MAX_VISIBLE_BARS = 8;

    private AttendanceTrendChartHelper() {}

    static void render(Context context, View cardContainer, BarChart chart, AttendanceSummary summary) {
        if (cardContainer == null || chart == null) return;
        if (summary == null || summary.sessionDays == null || summary.sessionDays.isEmpty()) {
            cardContainer.setVisibility(View.GONE);
            return;
        }

        List<String> sessionDays = summary.sessionDays;
        List<BarEntry> entries = new ArrayList<>(sessionDays.size());
        List<String> labels = new ArrayList<>(sessionDays.size());

        for (int i = 0; i < sessionDays.size(); i++) {
            String dayLabel = sessionDays.get(i);
            String slotKey = slotKeyForLabel(dayLabel);
            int present = 0;
            int excused = 0;
            int absent = 0;
            for (AttendanceSummary.Row row : summary.rows) {
                if (!row.eligible(dayLabel)) continue;
                if (row.firstTimes.containsKey(slotKey) || row.firstTimes.containsKey(dayLabel)) {
                    present++;
                } else if (row.excusedDays.containsKey(dayLabel)) {
                    excused++;
                } else {
                    absent++;
                }
            }
            entries.add(new BarEntry(i, new float[]{present, excused, absent}));
            labels.add(shortLabel(dayLabel));
        }

        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setStackLabels(new String[]{"Có mặt", "Có phép", "Vắng"});
        dataSet.setColors(
                ContextCompat.getColor(context, R.color.colorSuccess),
                ContextCompat.getColor(context, R.color.colorInfo),
                ContextCompat.getColor(context, R.color.colorError)
        );
        dataSet.setValueTextColor(ContextCompat.getColor(context, R.color.colorTextPrimary));
        dataSet.setValueTextSize(10f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarStackedLabel(float value, BarEntry stackedEntry) {
                return value >= 1f ? String.format(Locale.getDefault(), "%.0f", value) : "";
            }
        });

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.55f);

        int textSecondary = ContextCompat.getColor(context, R.color.colorTextSecondary);
        chart.setData(data);
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setDrawBarShadow(false);
        chart.setDrawValueAboveBar(false);
        chart.setPinchZoom(false);
        chart.setScaleYEnabled(false);
        chart.setFitBars(true);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textSecondary);
        xAxis.setTextSize(10f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setGranularity(1f);
        leftAxis.setTextColor(textSecondary);
        leftAxis.setDrawGridLines(true);
        chart.getAxisRight().setEnabled(false);

        Legend legend = chart.getLegend();
        legend.setTextColor(textSecondary);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);

        if (sessionDays.size() > MAX_VISIBLE_BARS) {
            chart.setVisibleXRangeMaximum(MAX_VISIBLE_BARS);
            chart.moveViewToX(sessionDays.size() - MAX_VISIBLE_BARS);
        }

        cardContainer.setVisibility(View.VISIBLE);
        chart.invalidate();
    }

    private static String slotKeyForLabel(String dayLabel) {
        if (dayLabel == null || dayLabel.length() < 10) return dayLabel == null ? "" : dayLabel;
        String key = DatabaseHelper.dateKey(dayLabel.substring(0, 10));
        return dayLabel.length() > 10 ? key + dayLabel.substring(10) : key;
    }

    private static String shortLabel(String dayLabel) {
        if (dayLabel == null) return "";
        if (dayLabel.length() >= 5) return dayLabel.substring(0, 5);
        return dayLabel;
    }
}
