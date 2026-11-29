package com.example.mynotes.ui.common;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.example.mynotes.R;
import com.example.mynotes.notification.NotificationAccess;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Xin quyền thông báo khi người dùng bật nhắc nhở. Nếu bị từ chối: giải thích bằng tiếng Việt,
 * cho mở Cài đặt hoặc tiếp tục không nhắc. Phải khởi tạo trong onCreate của Fragment.
 */
public final class NotificationPermissionHelper {
    private final Fragment fragment;
    private final ActivityResultLauncher<String> launcher;
    private Runnable pendingGranted;
    private Runnable pendingDenied;

    public NotificationPermissionHelper(Fragment fragment) {
        this.fragment = fragment;
        this.launcher = fragment.registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                granted -> {
                    Runnable onGranted = pendingGranted;
                    Runnable onDenied = pendingDenied;
                    pendingGranted = null;
                    pendingDenied = null;
                    if (!fragment.isAdded()) {
                        return;
                    }
                    if (granted && NotificationAccess.canPostNotifications(fragment.requireContext())) {
                        if (onGranted != null) onGranted.run();
                    } else {
                        explainDenied(onDenied);
                    }
                });
    }

    public void ensure(Runnable onGranted, Runnable onDenied) {
        Context context = fragment.requireContext();
        if (NotificationAccess.canPostNotifications(context)) {
            onGranted.run();
            return;
        }
        if (NotificationAccess.needsRuntimePermission(context)) {
            pendingGranted = onGranted;
            pendingDenied = onDenied;
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            // Quyền đã cấp nhưng người dùng tắt thông báo của app trong Cài đặt hệ thống.
            explainDenied(onDenied);
        }
    }

    private void explainDenied(Runnable onDenied) {
        Context context = fragment.requireContext();
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.permission_notif_title)
                .setMessage(R.string.permission_notif_message)
                .setPositiveButton(R.string.permission_open_settings, (d, w) -> {
                    openSettings(context);
                    if (onDenied != null) onDenied.run();
                })
                .setNegativeButton(R.string.permission_continue_without, (d, w) -> {
                    if (onDenied != null) onDenied.run();
                })
                .setCancelable(false)
                .show();
    }

    private static void openSettings(Context context) {
        try {
            context.startActivity(NotificationAccess.notificationSettingsIntent(context));
        } catch (ActivityNotFoundException e) {
            context.startActivity(NotificationAccess.appDetailsIntent(context));
        }
    }
}
