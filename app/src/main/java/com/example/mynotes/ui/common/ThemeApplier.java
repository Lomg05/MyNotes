package com.example.mynotes.ui.common;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.mynotes.domain.model.ThemeMode;

public final class ThemeApplier {

    private ThemeApplier() {
    }

    public static void apply(ThemeMode mode) {
        int nightMode;
        switch (mode) {
            case LIGHT:
                nightMode = AppCompatDelegate.MODE_NIGHT_NO;
                break;
            case DARK:
                nightMode = AppCompatDelegate.MODE_NIGHT_YES;
                break;
            case SYSTEM:
            default:
                nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
                break;
        }
        if (AppCompatDelegate.getDefaultNightMode() != nightMode) {
            AppCompatDelegate.setDefaultNightMode(nightMode);
        }
    }
}
