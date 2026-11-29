package com.example.mynotes.settings;

import android.content.SharedPreferences;

import com.example.mynotes.domain.model.ThemeMode;
import com.example.mynotes.domain.model.WeekStart;

/** Cài đặt người dùng lưu trong SharedPreferences (không chứa dữ liệu cá nhân). */
public class SettingsRepository {
    static final String KEY_THEME = "theme_mode";
    static final String KEY_WEEK_START = "week_start";
    static final String KEY_REMINDERS_ENABLED = "reminders_enabled";

    private final SharedPreferences prefs;

    public SettingsRepository(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public ThemeMode getThemeMode() {
        return parse(ThemeMode.class, prefs.getString(KEY_THEME, null), ThemeMode.SYSTEM);
    }

    public void setThemeMode(ThemeMode mode) {
        prefs.edit().putString(KEY_THEME, mode.name()).apply();
    }

    public WeekStart getWeekStart() {
        return parse(WeekStart.class, prefs.getString(KEY_WEEK_START, null), WeekStart.MONDAY);
    }

    public void setWeekStart(WeekStart weekStart) {
        prefs.edit().putString(KEY_WEEK_START, weekStart.name()).apply();
    }

    public boolean isRemindersEnabled() {
        return prefs.getBoolean(KEY_REMINDERS_ENABLED, true);
    }

    public void setRemindersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_REMINDERS_ENABLED, enabled).apply();
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
