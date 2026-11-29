package com.example.mynotes;

import android.app.Application;

import com.example.mynotes.notification.NotificationHelper;
import com.example.mynotes.ui.common.ThemeApplier;

public class MyNotesApplication extends Application {
    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
        ThemeApplier.apply(container.settings.getThemeMode());
        NotificationHelper.createChannels(this);
    }

    public AppContainer getContainer() {
        return container;
    }
}
