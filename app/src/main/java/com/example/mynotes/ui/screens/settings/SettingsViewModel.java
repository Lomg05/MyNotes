package com.example.mynotes.ui.screens.settings;

import com.example.mynotes.AppContainer;
import com.example.mynotes.domain.model.ThemeMode;
import com.example.mynotes.domain.model.WeekStart;
import com.example.mynotes.ui.common.BaseViewModel;
import com.example.mynotes.ui.common.ThemeApplier;

public class SettingsViewModel extends BaseViewModel {

    public SettingsViewModel(AppContainer app) {
        super(app);
    }

    public ThemeMode themeMode() {
        return app.settings.getThemeMode();
    }

    public void setThemeMode(ThemeMode mode) {
        if (mode == app.settings.getThemeMode()) return;
        app.settings.setThemeMode(mode);
        ThemeApplier.apply(mode);
    }

    public WeekStart weekStart() {
        return app.settings.getWeekStart();
    }

    public void setWeekStart(WeekStart weekStart) {
        app.settings.setWeekStart(weekStart);
    }

    public boolean remindersEnabled() {
        return app.settings.isRemindersEnabled();
    }

    public void setRemindersEnabled(boolean enabled) {
        app.settings.setRemindersEnabled(enabled);
    }
}
