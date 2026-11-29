package com.example.mynotes.notification;

import android.content.Context;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.ui.common.Formatters;

import java.time.ZoneId;

/** Xử lý khi báo thức đến giờ: kiểm tra lại target rồi hiện thông báo. Chạy trên luồng nền. */
public final class ReminderDelivery {

    private ReminderDelivery() {
    }

    public static void deliver(Context context, AppContainer app, long reminderId) {
        ReminderEntity reminder = app.reminders.getById(reminderId);
        if (reminder == null || reminder.status != ReminderState.SCHEDULED) {
            return;
        }
        if (!app.settings.isRemindersEnabled()) {
            app.reminders.markStatus(reminder.id, ReminderState.CANCELLED);
            return;
        }
        ZoneId zone = app.clock.getZone();
        String title;
        String text;
        if (reminder.targetType == ReminderTargetType.TASK) {
            TaskEntity task = app.database.taskDao().getById(reminder.targetId);
            if (task == null || task.status == TaskStatus.DONE) {
                app.reminders.markStatus(reminder.id, ReminderState.CANCELLED);
                return;
            }
            title = context.getString(R.string.notif_task_title, task.title);
            text = task.dueAt == null
                    ? context.getString(R.string.notif_task_no_due)
                    : context.getString(R.string.notif_task_due, Formatters.dateTime(task.dueAt, zone));
        } else {
            EventEntity event = app.database.eventDao().getById(reminder.targetId);
            if (event == null) {
                app.reminders.markStatus(reminder.id, ReminderState.CANCELLED);
                return;
            }
            title = context.getString(R.string.notif_event_title, event.title);
            String time = Formatters.eventRange(event, zone);
            text = event.location == null
                    ? context.getString(R.string.notif_event_time, time)
                    : context.getString(R.string.notif_event_time_location, time, event.location);
        }
        boolean shown = NotificationHelper.show(context, reminder, title, text);
        app.reminders.markStatus(reminder.id, shown ? ReminderState.SENT : ReminderState.FAILED);
    }
}
