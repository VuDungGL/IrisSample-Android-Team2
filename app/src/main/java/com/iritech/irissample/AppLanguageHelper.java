package com.iritech.irissample;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * Hỗ trợ đổi ngôn ngữ ứng dụng Tiếng Việt / English ngay trong app
 * thông qua AppCompatDelegate.setApplicationLocales (tương thích Android 6 - 16).
 */
final class AppLanguageHelper {
    static final String LANG_VI = "vi";
    static final String LANG_EN = "en-GB";

    private AppLanguageHelper() {}

    static String currentTag() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        String tags = locales.toLanguageTags();
        if (tags != null && tags.toLowerCase(java.util.Locale.ROOT).startsWith(LANG_EN)) {
            return LANG_EN;
        }
        return LANG_VI;
    }

    static String currentLabel() {
        return LANG_EN.equals(currentTag()) ? "English" : "Tiếng Việt";
    }

    static void apply(String languageTag) {
        String normalized = LANG_EN.equalsIgnoreCase(languageTag) ? LANG_EN : LANG_VI;
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized));
    }

    static void showPicker(Context context) {
        if (context == null) return;
        int checked = LANG_EN.equals(currentTag()) ? 1 : 0;
        new AlertDialog.Builder(context)
                .setTitle("Ngôn ngữ / Language")
                .setSingleChoiceItems(new String[]{"Tiếng Việt", "English"}, checked, (dialog, which) -> {
                    dialog.dismiss();
                    apply(which == 1 ? LANG_EN : LANG_VI);
                })
                .setNegativeButton("Đóng", null)
                .show();
    }
}
