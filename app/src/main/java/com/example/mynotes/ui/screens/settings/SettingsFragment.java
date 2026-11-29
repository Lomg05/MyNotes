package com.example.mynotes.ui.screens.settings;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.databinding.FragmentSettingsBinding;
import com.example.mynotes.domain.model.ThemeMode;
import com.example.mynotes.domain.model.WeekStart;
import com.example.mynotes.notification.NotificationAccess;
import com.example.mynotes.ui.common.NotificationPermissionHelper;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.ViewModelFactory;

/** Giao diện, ngày đầu tuần, nhắc nhở + trạng thái quyền, và lối vào Môn học / Sao lưu. */
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;
    private SettingsViewModel vm;
    private NotificationPermissionHelper permissionHelper;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionHelper = new NotificationPermissionHelper(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new SettingsViewModel(app)))
                .get(SettingsViewModel.class);

        switch (vm.themeMode()) {
            case LIGHT:
                binding.themeGroup.check(R.id.theme_light);
                break;
            case DARK:
                binding.themeGroup.check(R.id.theme_dark);
                break;
            case SYSTEM:
            default:
                binding.themeGroup.check(R.id.theme_system);
                break;
        }
        binding.themeGroup.setOnCheckedChangeListener((group, id) -> vm.setThemeMode(
                id == R.id.theme_light ? ThemeMode.LIGHT : id == R.id.theme_dark ? ThemeMode.DARK : ThemeMode.SYSTEM));

        binding.weekGroup.check(vm.weekStart() == WeekStart.SUNDAY ? R.id.week_sunday : R.id.week_monday);
        binding.weekGroup.setOnCheckedChangeListener((group, id) ->
                vm.setWeekStart(id == R.id.week_sunday ? WeekStart.SUNDAY : WeekStart.MONDAY));

        binding.remindersSwitch.setChecked(vm.remindersEnabled());
        binding.remindersSwitch.setOnCheckedChangeListener((button, checked) -> {
            vm.setRemindersEnabled(checked);
            if (checked) permissionHelper.ensure(this::renderPermissions, this::renderPermissions);
        });

        binding.permissionButton.setOnClickListener(v -> {
            if (NotificationAccess.needsRuntimePermission(requireContext())) {
                permissionHelper.ensure(this::renderPermissions, this::renderPermissions);
            } else {
                open(NotificationAccess.notificationSettingsIntent(requireContext()));
            }
        });
        binding.exactButton.setOnClickListener(v ->
                open(NotificationAccess.exactAlarmSettingsIntent(requireContext())));
        binding.subjectsButton.setOnClickListener(v -> Screens.open(this, R.id.subjectsFragment));
        binding.backupButton.setOnClickListener(v -> Screens.open(this, R.id.backupFragment));
        binding.versionText.setText(getString(R.string.settings_version, versionName()));
    }

    @Override
    public void onResume() {
        super.onResume();
        renderPermissions();
    }

    /** Trạng thái quyền có thể đổi khi người dùng quay lại từ Cài đặt hệ thống. */
    private void renderPermissions() {
        if (binding == null) return;
        boolean canPost = NotificationAccess.canPostNotifications(requireContext());
        binding.permissionStatus.setText(canPost ? R.string.settings_permission_granted
                : R.string.settings_permission_denied);
        binding.permissionButton.setVisibility(canPost ? View.GONE : View.VISIBLE);
        binding.permissionButton.setText(NotificationAccess.needsRuntimePermission(requireContext())
                ? R.string.settings_permission_request : R.string.settings_permission_open);

        boolean exactSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
        boolean exact = NotificationAccess.canScheduleExactAlarms(requireContext());
        binding.exactStatus.setVisibility(exactSupported ? View.VISIBLE : View.GONE);
        binding.exactStatus.setText(exact ? R.string.settings_exact_granted : R.string.settings_exact_denied);
        binding.exactButton.setVisibility(exactSupported && !exact ? View.VISIBLE : View.GONE);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            startActivity(NotificationAccess.appDetailsIntent(requireContext()));
        }
    }

    private String versionName() {
        try {
            PackageManager pm = requireContext().getPackageManager();
            PackageInfo info = pm.getPackageInfo(requireContext().getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
