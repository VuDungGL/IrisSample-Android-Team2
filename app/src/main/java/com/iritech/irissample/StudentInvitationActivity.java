package com.iritech.irissample;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.iritech.irissample.sync.data.AndroidSyncPrefs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Read only the local roster. A live account lookup requires opening an individual record. */
public final class StudentInvitationActivity extends AppCompatActivity {
    private static final int PAGE = 20;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ExistingStudentEnrollmentRepository session;
    private InvitationHistory history;
    private LinearLayout rows;
    private EditText query;
    private Button previous, next;
    private TextView status;
    private String term = "";
    private int first, request;

    static Intent intent(Context context) {
        return new Intent(context, StudentInvitationActivity.class)
                .putExtra("identity", ExistingStudentEnrollmentRepository.identity(context));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        Bundle identity = getIntent().getBundleExtra("identity");
        if (identity == null) { finish(); return; }
        session = new ExistingStudentEnrollmentRepository(this, null, identity);
        if (!allowed()) return;
        history = new InvitationHistory(this);
        LinearLayout content = FeatureUi.screen(this, "Tài khoản sinh viên");
        FeatureUi.text(content, "Kết quả gần nhất ghi nhận trên máy này. Chọn sinh viên để kiểm tra "
                + "tài khoản trên máy chủ hoặc gửi thư hướng dẫn. Xác nhận gửi không đảm bảo thư đã đến hộp thư.");
        query = new EditText(this);
        FeatureUi.input(query);
        query.setSingleLine(true);
        query.setHint("Tìm theo mã hoặc tên sinh viên");
        query.setSaveEnabled(false);
        content.addView(query);
        FeatureUi.button(content, "Tìm kiếm").setOnClickListener(v -> {
            term = query.getText().toString().trim();
            first = 0;
            refresh();
        });
        status = FeatureUi.text(content, "");
        previous = FeatureUi.button(content, "Trang trước");
        previous.setOnClickListener(v -> { first = Math.max(0, first - PAGE); refresh(); });
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        content.addView(rows);
        next = FeatureUi.button(content, "Trang tiếp");
        next.setOnClickListener(v -> { first += PAGE; refresh(); });
    }

    private boolean allowed() {
        if (isFinishing() || isDestroyed()) return false;
        if (session != null && session.sameIdentity() && new AndroidSyncPrefs(this).isServerMode()
                && "SUPER_ADMIN".equals(DatabaseHelper.getInstance(this).getAdminRole(AccessPolicy.email())))
            return true;
        if (rows != null) rows.removeAllViews();
        finish();
        return false;
    }

    @Override protected void onResume() {
        super.onResume();
        if (rows != null) refresh();
    }

    private void refresh() {
        if (!allowed()) return;
        int current = ++request;
        int offset = first;
        String filter = term;
        rows.removeAllViews();
        status.setText("Đang tải danh sách…");
        previous.setVisibility(View.GONE);
        next.setVisibility(View.GONE);
        worker.execute(() -> {
            List<String[]> page = new ArrayList<>();
            try (Cursor c = DatabaseHelper.getInstance(getApplicationContext()).getReadableDatabase().rawQuery(
                    "SELECT student_id,full_name FROM students WHERE deleted_at IS NULL AND "
                            + "(instr(lower(student_id),lower(?))>0 OR instr(lower(full_name),lower(?))>0) "
                            + "ORDER BY student_id LIMIT ? OFFSET ?",
                    new String[]{filter, filter, String.valueOf(PAGE + 1), String.valueOf(offset)})) {
                while (c.moveToNext()) {
                    String id = c.getString(0);
                    page.add(new String[]{id, c.getString(1), history.accountLabel(id), history.mailLabel(id)});
                }
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (current == request && allowed()) status.setText("Không tải được danh sách. Hãy tìm lại.");
                });
                return;
            }
            runOnUiThread(() -> {
                if (current != request || !allowed()) return;
                previous.setVisibility(offset > 0 ? View.VISIBLE : View.GONE);
                next.setVisibility(page.size() > PAGE ? View.VISIBLE : View.GONE);
                status.setText(page.isEmpty() ? "Không có sinh viên phù hợp."
                        : "Sinh viên " + (offset + 1) + " – " + (offset + Math.min(page.size(), PAGE)));
                for (int i = 0; i < Math.min(page.size(), PAGE); i++) {
                    String[] item = page.get(i);
                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(LinearLayout.VERTICAL);
                    FeatureUi.card(card);
                    FeatureUi.label(FeatureUi.text(card, item[0] + " · " + item[1]));
                    FeatureUi.text(card, item[2]);
                    FeatureUi.text(card, item[3]);
                    FeatureUi.button(card, "Kiểm tra tài khoản").setOnClickListener(v -> {
                        if (allowed()) startActivity(StudentAccountActivity.intent(this, item[0]));
                    });
                    rows.addView(card);
                }
                ((View) rows.getParent()).scrollTo(0, 0);
            });
        });
    }

    @Override protected void onDestroy() {
        request++;
        worker.shutdownNow();
        super.onDestroy();
    }
}
