package com.example.mynotes.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.MenuProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.mynotes.R;
import com.example.mynotes.databinding.ActivityMainBinding;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.navigation.TopLevelDestinations;
import com.google.android.material.snackbar.Snackbar;

/**
 * Activity duy nhất: toolbar + NavHostFragment + bottom navigation 5 mục.
 * Cài đặt mở từ toolbar. Nhận intent từ thông báo để mở đúng Task/Event.
 */
public class MainActivity extends AppCompatActivity implements MessageHost {
    public static final String ACTION_OPEN_TARGET = "com.example.mynotes.action.OPEN_TARGET";
    public static final String EXTRA_TARGET_TYPE = "com.example.mynotes.extra.TARGET_TYPE";
    public static final String EXTRA_TARGET_ID = "com.example.mynotes.extra.TARGET_ID";

    private ActivityMainBinding binding;
    private NavController navController;
    private AppBarConfiguration appBarConfiguration;

    public static Intent openTargetIntent(Context context, ReminderTargetType type, long targetId) {
        return new Intent(context, MainActivity.class)
                .setAction(ACTION_OPEN_TARGET)
                .putExtra(EXTRA_TARGET_TYPE, type.name())
                .putExtra(EXTRA_TARGET_ID, targetId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();

        setSupportActionBar(binding.toolbar);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) {
            throw new IllegalStateException("Thiếu NavHostFragment trong activity_main.xml");
        }
        navController = navHostFragment.getNavController();

        appBarConfiguration = new AppBarConfiguration.Builder(TopLevelDestinations.ids()).build();
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.bottomNav, navController);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean topLevel = TopLevelDestinations.isTopLevel(destination.getId());
            binding.bottomNav.setVisibility(topLevel ? View.VISIBLE : View.GONE);
            ViewCompat.requestApplyInsets(binding.getRoot());
            invalidateMenu();
        });

        addMenuProvider(new MainMenuProvider(), this);

        if (savedInstanceState == null) {
            handleOpenTarget(getIntent());
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenTarget(intent);
    }

    /** Mở Task/Event khi người dùng chạm vào thông báo nhắc nhở. */
    private void handleOpenTarget(@Nullable Intent intent) {
        if (intent == null || !ACTION_OPEN_TARGET.equals(intent.getAction())) {
            return;
        }
        String type = intent.getStringExtra(EXTRA_TARGET_TYPE);
        long id = intent.getLongExtra(EXTRA_TARGET_ID, 0L);
        intent.setAction(null);
        if (type == null || id <= 0) {
            return;
        }
        Bundle args = new Bundle();
        if (ReminderTargetType.TASK.name().equals(type)) {
            args.putLong(Screens.ARG_TASK_ID, id);
            navController.navigate(R.id.taskEditorFragment, args);
        } else if (ReminderTargetType.EVENT.name().equals(type)) {
            args.putLong(Screens.ARG_EVENT_ID, id);
            navController.navigate(R.id.eventEditorFragment, args);
        }
    }

    /**
     * Edge-to-edge: chừa chỗ cho status bar/notch ở toolbar, hai cạnh màn hình, và bàn phím
     * (adjustResize không còn tự co cửa sổ khi vẽ tràn viền).
     */
    private void applyWindowInsets() {
        int barTypes = WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout();
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBar, (v, insets) -> {
            Insets bars = insets.getInsets(barTypes);
            v.setPadding(bars.left, bars.top, bars.right, 0);
            return insets;
        });
        ViewCompat.setOnApplyWindowInsetsListener(binding.navHostFragment, (v, insets) -> {
            Insets bars = insets.getInsets(barTypes);
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom;
            if (binding.bottomNav.getVisibility() == View.VISIBLE) {
                // Bottom navigation đã chừa chỗ cho thanh điều hướng hệ thống.
                bottom = Math.max(0, ime.bottom - binding.bottomNav.getHeight());
            } else {
                bottom = Math.max(ime.bottom, bars.bottom);
            }
            v.setPadding(bars.left, 0, bars.right, bottom);
            return insets;
        });
    }

    /** Chuyển tab bottom navigation (giữ back stack riêng của từng tab). */
    public void selectTab(@IdRes int destinationId) {
        binding.bottomNav.setSelectedItemId(destinationId);
    }

    @Override
    public void showMessage(CharSequence text, @Nullable CharSequence actionText, @Nullable Runnable action) {
        Snackbar snackbar = Snackbar.make(binding.navHostFragment, text,
                action != null ? Snackbar.LENGTH_LONG : Snackbar.LENGTH_SHORT);
        if (binding.bottomNav.getVisibility() == View.VISIBLE) {
            snackbar.setAnchorView(binding.bottomNav);
        }
        if (action != null && actionText != null) {
            snackbar.setAction(actionText, v -> action.run());
        }
        snackbar.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        // Đi qua OnBackPressedDispatcher để màn hình soạn thảo có thể hỏi "Bỏ thay đổi?".
        if (navController.getPreviousBackStackEntry() != null) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return NavigationUI.navigateUp(navController, appBarConfiguration) || super.onSupportNavigateUp();
    }

    private final class MainMenuProvider implements MenuProvider {
        @Override
        public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
            menuInflater.inflate(R.menu.menu_main, menu);
        }

        @Override
        public void onPrepareMenu(@NonNull Menu menu) {
            MenuItem settings = menu.findItem(R.id.action_settings);
            NavDestination current = navController.getCurrentDestination();
            settings.setVisible(current != null && TopLevelDestinations.isTopLevel(current.getId()));
        }

        @Override
        public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
            if (menuItem.getItemId() == R.id.action_settings) {
                navController.navigate(R.id.action_global_settings);
                return true;
            }
            return false;
        }
    }
}
