package com.example.mynotes.data;

import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.notification.ReminderScheduler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ghi lại báo thức đã đặt/hủy thay vì gọi AlarmManager. */
public class FakeReminderScheduler implements ReminderScheduler {
    public final Map<Long, Long> scheduled = new LinkedHashMap<>();
    public final List<Long> cancelled = new ArrayList<>();
    public Result nextResult = Result.EXACT;

    @Override
    public Result schedule(ReminderEntity reminder, long triggerAtMillis) {
        if (nextResult != Result.FAILED) {
            scheduled.put(reminder.id, triggerAtMillis);
        }
        return nextResult;
    }

    @Override
    public void cancel(ReminderEntity reminder) {
        scheduled.remove(reminder.id);
        cancelled.add(reminder.id);
    }
}
