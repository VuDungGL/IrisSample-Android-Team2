package com.iritech.irissample;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Drill down into the same snapshot as the counters, without loading other classes. */
final class LiveClassDialog {
    private LiveClassDialog() {}

    static String connection(Context context) {
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        NetworkCapabilities caps = cm == null ? null : cm.getNetworkCapabilities(cm.getActiveNetwork());
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ? "Có Internet" : "Ngoại tuyến";
    }

    static void show(Activity activity, CurrentClasses current, Runnable refresh) {
        long revision = AccessPolicy.sessionRevision();
        List<String> ids = new ArrayList<>(current.rosters.keySet());
        String[] labels = new String[ids.size()];
        for (int i = 0; i < labels.length; i++) {
            CurrentClasses.Roster r = current.rosters.get(ids.get(i));
            labels[i] = r.name + " · " + ids.get(i) + "\n" + r.scans.size() + "/" + r.names.size() + " đã điểm danh";
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity)
                .setTitle("Ca đang học · " + current.students.size() + " sinh viên đã điểm danh")
                .setNegativeButton("Đóng", null)
                .setNeutralButton("Làm mới", (d,w) -> refresh.run());
        if (ids.isEmpty()) dialog.setMessage("Hiện không có môn nào đang học theo lịch.");
        else dialog.setItems(labels, (d,index) -> {
            String id = ids.get(index);
            if (allowed(activity, revision, id)) roster(activity, revision, id, current.rosters.get(id));
        });
        dialog.show();
    }

    private static boolean allowed(Activity activity, long revision, String id) {
        return !activity.isFinishing() && !activity.isDestroyed() && revision == AccessPolicy.sessionRevision()
                && AccessPolicy.can(DatabaseHelper.getInstance(activity), AccessPolicy.Action.ATTENDANCE, id);
    }

    static List<String> details(CurrentClasses.Roster r) {
        List<String> present = new ArrayList<>(), missing = new ArrayList<>();
        AttendanceTimeUtils.TimeWindow window = AttendanceTimeUtils.parseTimeSlot(r.schedule);
        int late = 0;
        for (Map.Entry<String,String> item : r.names.entrySet()) {
            String who = item.getKey() + " · " + item.getValue();
            String time = r.scans.get(item.getKey());
            if (time == null) missing.add(who + "\nChưa điểm danh");
            else {
                boolean delayed = AttendanceTimeUtils.isLateRecordedCheckin(time, window);
                if (delayed) late++;
                present.add(who + "\n" + time + (delayed ? " · Đi muộn" : " · Có mặt"));
            }
        }
        missing.add(0, "Đúng giờ " + (present.size() - late) + " · Muộn " + late
                + " · Chưa điểm danh " + missing.size());
        missing.addAll(present);
        return missing;
    }

    private static void roster(Activity activity, long revision, String id, CurrentClasses.Roster r) {
        new AlertDialog.Builder(activity).setTitle(r.name)
                .setItems(details(r).toArray(new String[0]), null)
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Báo cáo", (d,w) -> {
                    if (allowed(activity, revision, id))
                        activity.startActivity(new Intent(activity, AttendanceManagementActivity.class)
                                .putExtra("subject_id", id).putExtra("USER_EMAIL", AccessPolicy.email()));
                }).show();
    }
}
