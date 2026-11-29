package com.example.mynotes.notification;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.mynotes.AppContainer;

/**
 * Báo thức của AlarmManager mất khi khởi động lại máy hoặc cập nhật app; khi quyền báo thức
 * chính xác thay đổi cũng cần đặt lại. Receiver này đặt lại mọi nhắc nhở SCHEDULED từ database.
 */
public class RescheduleReceiver extends BroadcastReceiver {
    private static final String TAG = "RescheduleReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                && !AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action)) {
            return;
        }
        AppContainer app = AppContainer.from(context.getApplicationContext());
        PendingResult pending = goAsync();
        app.executors.io().execute(() -> {
            try {
                app.reminders.rescheduleAll(false);
            } catch (RuntimeException e) {
                Log.w(TAG, "Không thể đặt lại nhắc nhở: " + e.getClass().getSimpleName());
            } finally {
                pending.finish();
            }
        });
    }
}
