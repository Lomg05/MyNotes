package com.example.mynotes.notification;

import com.example.mynotes.data.local.entity.ReminderEntity;

/** Lớp trừu tượng trên AlarmManager để repository có thể test với bản giả. */
public interface ReminderScheduler {

    enum Result {
        /** Báo thức chính xác (setExactAndAllowWhileIdle). */
        EXACT,
        /** Báo thức có thể bị hệ thống trì hoãn (không có quyền báo thức chính xác). */
        INEXACT,
        FAILED
    }

    Result schedule(ReminderEntity reminder, long triggerAtMillis);

    void cancel(ReminderEntity reminder);
}
