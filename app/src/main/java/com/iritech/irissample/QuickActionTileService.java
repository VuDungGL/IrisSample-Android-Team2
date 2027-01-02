package com.iritech.irissample;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import androidx.annotation.RequiresApi;

/**
 * Ô bấm nhanh trên bảng Quick Settings (vuốt từ cạnh trên màn hình), tự đổi nhãn và hành động theo vai trò:
 * - Sinh viên: "Quét QR" -> mở thẳng camera quét mã QR điểm danh.
 * - Giảng viên: "Lớp hiện tại" -> mở thẳng ca dạy hiện tại / sắp tới.
 * - Super Admin: "Quản trị" -> mở thẳng Trung tâm đồng bộ & quản trị.
 */
@RequiresApi(api = Build.VERSION_CODES.N)
public final class QuickActionTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        Tile tile = getQsTile();
        if (tile == null) return;

        StudentSession student = StudentSession.current(this);
        if (student != null) {
            tile.setLabel("Quét QR");
            setSubtitleIfSupported(tile, "Điểm danh nhanh");
            tile.setState(Tile.STATE_ACTIVE);
            tile.updateTile();
            return;
        }

        String email = SmartScheduleReminders.email(this);
        if (email != null && !email.trim().isEmpty()) {
            String role = DatabaseHelper.getInstance(this).getAdminRole(email);
            if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
                tile.setLabel("Quản trị");
                setSubtitleIfSupported(tile, "Đồng bộ & hệ thống");
            } else {
                tile.setLabel("Lớp hiện tại");
                setSubtitleIfSupported(tile, "Mở ca đang dạy");
            }
            tile.setState(Tile.STATE_ACTIVE);
            tile.updateTile();
            return;
        }

        tile.setLabel(getString(R.string.app_name));
        setSubtitleIfSupported(tile, "Mở để đăng nhập");
        tile.setState(Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        Intent target = buildTargetIntent();
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (Build.VERSION.SDK_INT >= 34) {
            PendingIntent pending = PendingIntent.getActivity(
                    this, 9050, target,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            startActivityAndCollapse(pending);
        } else {
            //noinspection deprecation
            startActivityAndCollapse(target);
        }
    }

    private Intent buildTargetIntent() {
        StudentSession student = StudentSession.current(this);
        if (student != null) {
            return new Intent(this, StudentSelfActivity.class).putExtra("open_qr_scan", true);
        }
        String email = SmartScheduleReminders.email(this);
        if (email != null && !email.trim().isEmpty()) {
            String role = DatabaseHelper.getInstance(this).getAdminRole(email);
            if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
                return new Intent(this, LoginActivity.class);
            }
            return new Intent(this, LoginActivity.class).setAction(AppShortcuts.NEXT_CLASS);
        }
        return new Intent(this, LoginActivity.class);
    }

    private static void setSubtitleIfSupported(Tile tile, String subtitle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.setSubtitle(subtitle);
        }
    }
}
