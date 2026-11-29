package com.example.mynotes;

import android.content.Context;

import com.example.mynotes.backup.BackupRepository;
import com.example.mynotes.core.AppExecutors;
import com.example.mynotes.core.DeviceClock;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.repository.EventRepository;
import com.example.mynotes.data.repository.NoteRepository;
import com.example.mynotes.data.repository.PlanRepository;
import com.example.mynotes.data.repository.ReminderRepository;
import com.example.mynotes.data.repository.SubjectRepository;
import com.example.mynotes.data.repository.TaskRepository;
import com.example.mynotes.notification.AlarmReminderScheduler;
import com.example.mynotes.notification.NotificationAccess;
import com.example.mynotes.notification.ReminderScheduler;
import com.example.mynotes.settings.SettingsRepository;

import java.time.Clock;

/** Dependency injection thủ công: tạo một lần trong Application và dùng chung. */
public final class AppContainer {
    public final Context context;
    public final Clock clock;
    public final AppExecutors executors;
    public final AppDatabase database;
    public final SettingsRepository settings;
    public final ReminderScheduler reminderScheduler;
    public final ReminderRepository reminders;
    public final SubjectRepository subjects;
    public final NoteRepository notes;
    public final TaskRepository tasks;
    public final EventRepository events;
    public final PlanRepository plans;
    public final BackupRepository backup;

    public AppContainer(Context context) {
        this.context = context.getApplicationContext();
        this.clock = new DeviceClock();
        this.executors = new AppExecutors();
        this.database = AppDatabase.create(this.context);
        this.settings = new SettingsRepository(
                this.context.getSharedPreferences("settings", Context.MODE_PRIVATE));
        this.reminderScheduler = new AlarmReminderScheduler(this.context);
        this.reminders = new ReminderRepository(database, clock, reminderScheduler,
                () -> NotificationAccess.canPostNotifications(this.context),
                settings::isRemindersEnabled);
        this.subjects = new SubjectRepository(database, clock);
        this.notes = new NoteRepository(database, clock);
        this.tasks = new TaskRepository(database, clock, reminders);
        this.events = new EventRepository(database, clock, reminders);
        this.plans = new PlanRepository(database, clock);
        this.backup = new BackupRepository(database, clock, reminders, reminderScheduler);
    }

    public static AppContainer from(Context context) {
        return ((MyNotesApplication) context.getApplicationContext()).getContainer();
    }
}
