package com.example.mynotes.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.mynotes.data.local.entity.ReminderEntity;

/**
 * Đặt nhắc nhở bằng AlarmManager (thay vì WorkManager vì WorkManager không đảm bảo giờ cụ thể).
 * <ul>
 *   <li>Có quyền báo thức chính xác → setExactAndAllowWhileIdle (vẫn chạy ở Doze).</li>
 *   <li>Không có quyền (Android 12+ người dùng có thể tắt) → setAndAllowWhileIdle: hệ thống có thể trễ vài phút.</li>
 * </ul>
 * Báo thức bị xóa khi khởi động lại máy; BootReceiver sẽ đặt lại từ database.
 */
public class AlarmReminderScheduler implements ReminderScheduler {
    private final Context context;

    public AlarmReminderScheduler(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public Result schedule(ReminderEntity reminder, long triggerAtMillis) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            return Result.FAILED;
        }
        PendingIntent pendingIntent = pendingIntent(reminder, PendingIntent.FLAG_UPDATE_CURRENT);
        if (pendingIntent == null) {
            return Result.FAILED;
        }
        if (canExact(alarmManager)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                return Result.EXACT;
            } catch (SecurityException ignored) {
                // Quyền vừa bị thu hồi – dùng báo thức không chính xác.
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        return Result.INEXACT;
    }

    @Override
    public void cancel(ReminderEntity reminder) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        PendingIntent pendingIntent = pendingIntent(reminder, PendingIntent.FLAG_NO_CREATE);
        if (pendingIntent != null) {
            if (alarmManager != null) {
                alarmManager.cancel(pendingIntent);
            }
            pendingIntent.cancel();
        }
    }

    private static boolean canExact(AlarmManager alarmManager) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms();
    }

    private PendingIntent pendingIntent(ReminderEntity reminder, int flags) {
        Intent intent = new Intent(context, ReminderReceiver.class)
                .setAction(ReminderReceiver.ACTION_FIRE)
                .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id);
        return PendingIntent.getBroadcast(context, reminder.notificationId, intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }
}
