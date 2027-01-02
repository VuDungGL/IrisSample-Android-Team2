package com.iritech.irissample;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.iritech.irissample.model.AttendanceRecord;

import java.util.List;

/**
 * Hỗ trợ vuốt trái/phải trong danh sách điểm danh theo ngày để chuyển nhanh
 * giữa "Vắng mặt" và "Vắng có phép" kèm Snackbar Hoàn tác (Undo).
 */
final class AttendanceSwipeHelper {
    private static final String QUICK_EXCUSE_REASON = "Xin phép nhanh (vuốt)";

    interface Host {
        boolean isSwipeEnabled();
        String getSubjectId();
        String getActiveDateDdMmYyyy();
        List<AttendanceRecord> getDisplayedRecords();
        void onSwipeChanged();
        View getSnackbarAnchor();
    }

    private AttendanceSwipeHelper() {}

    static ItemTouchHelper attach(Context context, RecyclerView recyclerView, Host host) {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

            {
                textPaint.setColor(0xFFFFFFFF);
                textPaint.setTextSize(FeatureUi.dp(context, 13));
                textPaint.setFakeBoldText(true);
            }

            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public int getSwipeDirs(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                if (!host.isSwipeEnabled()) return 0;
                int pos = vh.getAdapterPosition();
                List<AttendanceRecord> list = host.getDisplayedRecords();
                if (pos < 0 || pos >= list.size()) return 0;
                AttendanceRecord rec = list.get(pos);
                if (rec.isSemesterAggregate()) return 0;
                String status = rec.getStatus();
                if (AttendanceRecord.STATUS_ABSENT.equals(status)
                        || AttendanceRecord.STATUS_EXCUSED.equals(status)) {
                    return super.getSwipeDirs(rv, vh);
                }
                return 0;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                List<AttendanceRecord> list = host.getDisplayedRecords();
                if (pos < 0 || pos >= list.size()) return;
                AttendanceRecord record = list.get(pos);
                String subjectId = host.getSubjectId();
                String date = host.getActiveDateDdMmYyyy();
                if (subjectId == null || date == null) {
                    host.onSwipeChanged();
                    return;
                }

                boolean wasExcused = AttendanceRecord.STATUS_EXCUSED.equals(record.getStatus());
                try {
                    if (wasExcused) {
                        AttendanceAdjustments.unexcuse(context, subjectId, record.getStudentId(), date);
                    } else {
                        AttendanceAdjustments.excuse(context, subjectId, record.getStudentId(), date, QUICK_EXCUSE_REASON);
                    }
                } catch (RuntimeException e) {
                    AppNotice.makeText(context, e.getMessage() != null ? e.getMessage() : "Không thể cập nhật trạng thái", Toast.LENGTH_SHORT).show();
                    host.onSwipeChanged();
                    return;
                }

                host.onSwipeChanged();
                String msg = wasExcused
                        ? "Đã chuyển " + record.getFullName() + " về Vắng mặt"
                        : "Đã đánh dấu " + record.getFullName() + " là Vắng có phép";
                Snackbar.make(host.getSnackbarAnchor(), msg, Snackbar.LENGTH_LONG)
                        .setAction("Hoàn tác", v -> {
                            try {
                                if (wasExcused) {
                                    AttendanceAdjustments.excuse(context, subjectId, record.getStudentId(), date, QUICK_EXCUSE_REASON);
                                } else {
                                    AttendanceAdjustments.unexcuse(context, subjectId, record.getStudentId(), date);
                                }
                            } catch (RuntimeException ignored) { }
                            host.onSwipeChanged();
                        })
                        .show();
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                    @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && Math.abs(dX) > 4f) {
                    View item = vh.itemView;
                    int pos = vh.getAdapterPosition();
                    boolean isExcused = false;
                    List<AttendanceRecord> list = host.getDisplayedRecords();
                    if (pos >= 0 && pos < list.size()) {
                        isExcused = AttendanceRecord.STATUS_EXCUSED.equals(list.get(pos).getStatus());
                    }
                    bgPaint.setColor(ContextCompat.getColor(context,
                            isExcused ? R.color.colorError : R.color.colorInfo));
                    RectF rect = dX > 0
                            ? new RectF(item.getLeft(), item.getTop(), item.getLeft() + dX, item.getBottom())
                            : new RectF(item.getRight() + dX, item.getTop(), item.getRight(), item.getBottom());
                    c.drawRoundRect(rect, 12f, 12f, bgPaint);

                    String label = isExcused ? "Bỏ có phép" : "Vắng có phép";
                    float textY = item.getTop() + (item.getHeight() - textPaint.descent() - textPaint.ascent()) / 2f;
                    float pad = FeatureUi.dp(context, 16);
                    if (dX > 0) {
                        textPaint.setTextAlign(Paint.Align.LEFT);
                        c.drawText(label, item.getLeft() + pad, textY, textPaint);
                    } else {
                        textPaint.setTextAlign(Paint.Align.RIGHT);
                        c.drawText(label, item.getRight() - pad, textY, textPaint);
                    }
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        };

        ItemTouchHelper helper = new ItemTouchHelper(callback);
        helper.attachToRecyclerView(recyclerView);
        return helper;
    }
}
