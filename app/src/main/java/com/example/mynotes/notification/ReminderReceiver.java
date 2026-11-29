package com.example.mynotes.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.mynotes.AppContainer;

/** Nhận báo thức từ AlarmManager. Không ghi log nội dung ghi chú/công việc. */
public class ReminderReceiver extends BroadcastReceiver {
    public static final String ACTION_FIRE = "com.example.mynotes.action.REMINDER_FIRE";
    public static final String EXTRA_REMINDER_ID = "com.example.mynotes.extra.REMINDER_ID";
    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION_FIRE.equals(intent.getAction())) {
            return;
        }
        long reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, 0L);
        if (reminderId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        AppContainer app = AppContainer.from(appContext);
        PendingResult pending = goAsync();
        app.executors.io().execute(() -> {
            try {
                ReminderDelivery.deliver(appContext, app, reminderId);
            } catch (RuntimeException e) {
                Log.w(TAG, "Không thể gửi nhắc nhở: " + e.getClass().getSimpleName());
            } finally {
                pending.finish();
            }
        });
    }
}
