package com.iritech.irissample;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.res.Configuration;
import android.text.Layout;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.EditText;
import android.widget.TextView;
import com.google.android.material.textfield.TextInputLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Máy màn hẹp 320dp, chữ hệ thống phóng to: thông tin chính không được bị cắt bằng dấu ba chấm. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 29, application = android.app.Application.class)
public class SmallScreenTextRobolectricTest {
    private View show(int layout, float scale, Fill fill) {
        Context app = RuntimeEnvironment.getApplication();
        Configuration config = new Configuration(app.getResources().getConfiguration());
        config.fontScale = scale;
        Context context = new ContextThemeWrapper(app.createConfigurationContext(config), R.style.AppTheme_StudentDetail);
        View view = LayoutInflater.from(context).inflate(layout, null);
        fill.fill(view);
        // Danh sách có lề 12dp mỗi bên.
        int width = Math.round((layout == R.layout.item_subject ? 296 : 320) * context.getResources().getDisplayMetrics().density);
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(width * 5, View.MeasureSpec.AT_MOST));
        view.layout(0, 0, width, view.getMeasuredHeight());
        return view;
    }

    private interface Fill { void fill(View view); }

    private static void assertWhole(TextView text) {
        Layout lines = text.getLayout();
        assertNotNull(lines);
        for (int i = 0; i < lines.getLineCount(); i++)
            assertEquals("bị rút gọn: " + text.getText(), 0, lines.getEllipsisCount(i));
        assertTrue("bị cắt: " + text.getText(), text.getHeight() >= lines.getHeight()
                + text.getCompoundPaddingTop() + text.getCompoundPaddingBottom());
    }

    @Test public void classStatusIsReadableOnTheCourseCard() {
        View card = show(R.layout.item_subject, 1.3f, view -> {
            view.findViewById(R.id.layoutTimeSlot).setVisibility(View.VISIBLE);
            view.<TextView>findViewById(R.id.txtTimeSlot).setText("Thứ 7 - 17:53 đến 19:53 • Đang đến giờ học");
        });
        assertWhole(card.findViewById(R.id.txtTimeSlot));
    }

    @Test public void lecturerEmailIsReadable() {
        View row = show(R.layout.item_admin, 1.3f, view ->
                view.<TextView>findViewById(R.id.textViewEmail).setText("giangvien.demo@hkdn.edu.vn.example"));
        assertWhole(row.findViewById(R.id.textViewEmail));
    }

    @Test public void attendanceWarningTitleIsReadable() {
        androidx.appcompat.widget.Toolbar bar = show(R.layout.activity_attendance_warning, 1.3f, view -> {
            androidx.appcompat.widget.Toolbar toolbar = view.findViewById(R.id.toolbar);
            toolbar.setNavigationIcon(R.drawable.ic_modern_back_dark);
            toolbar.inflateMenu(R.menu.menu_subject_options);
        }).findViewById(R.id.toolbar);
        for (int i = 0; i < bar.getChildCount(); i++)
            if (bar.getChildAt(i) instanceof TextView) { assertWhole((TextView) bar.getChildAt(i)); return; }
        fail("thiếu tiêu đề");
    }

    @Test public void birthDateHintFitsItsField() {
        EditText[] field = new EditText[1];
        show(R.layout.activity_add_student, 1f, view -> field[0] = findHint(view, "15/08/2004"));
        assertNotNull(field[0]);
        float needed = field[0].getPaint().measureText(field[0].getHint().toString());
        assertTrue("gợi ý bị cắt", needed <= field[0].getWidth()
                - field[0].getCompoundPaddingLeft() - field[0].getCompoundPaddingRight());
    }

    @Test public void lecturerCodeUsesTheSameFieldAsItsNeighbours() {
        View form = show(R.layout.activity_register_admin, 1f, view -> { });
        TextInputLayout code = field(form.findViewById(R.id.editTextAdminCode));
        assertNotNull("ô mã giảng viên lệch kiểu với các ô khác", code);
        assertEquals("Mã giảng viên *", String.valueOf(code.getHint()));
        assertNotNull(field(form.findViewById(R.id.editTextFullName)));
    }

    private static TextInputLayout field(View input) {
        for (ViewParent parent = input.getParent(); parent != null; parent = parent.getParent())
            if (parent instanceof TextInputLayout) return (TextInputLayout) parent;
        return null;
    }

    private static EditText findHint(View view, String part) {
        if (view instanceof EditText) {
            CharSequence hint = ((EditText) view).getHint();
            if (hint != null && hint.toString().contains(part)) return (EditText) view;
        }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            EditText found = findHint(((ViewGroup) view).getChildAt(i), part);
            if (found != null) return found;
        }
        return null;
    }
}
