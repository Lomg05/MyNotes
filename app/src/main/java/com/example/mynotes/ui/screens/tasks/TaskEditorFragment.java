package com.example.mynotes.ui.screens.tasks;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.databinding.FragmentTaskEditorBinding;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.DateTimePickers;
import com.example.mynotes.ui.common.Dialogs;
import com.example.mynotes.ui.common.EditorState;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Forms;
import com.example.mynotes.ui.common.Labels;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.NotificationPermissionHelper;
import com.example.mynotes.ui.common.Pickers;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.UnsavedChangesGuard;
import com.example.mynotes.ui.common.ViewModelFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class TaskEditorFragment extends Fragment {
    private static final LocalTime DEFAULT_DUE_TIME = LocalTime.of(23, 59);

    private FragmentTaskEditorBinding binding;
    private TaskEditorViewModel vm;
    private AppContainer app;
    private NotificationPermissionHelper permissionHelper;
    private boolean populated;
    private List<SubjectEntity> subjects = new ArrayList<>();
    private List<PlanEntity> plans = new ArrayList<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionHelper = new NotificationPermissionHelper(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTaskEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = AppContainer.from(requireContext());
        long taskId = Screens.argLong(this, Screens.ARG_TASK_ID);
        long planId = Screens.argLong(this, Screens.ARG_PLAN_ID);
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new TaskEditorViewModel(app, taskId, planId)))
                .get(TaskEditorViewModel.class);
        Screens.setTitle(this, taskId == 0 ? R.string.title_task_new : R.string.title_task_edit);
        UnsavedChangesGuard.install(this, vm::isDirty);
        DateTimePickers.dismissStale(this);

        Forms.onTextChanged(binding.titleInput, vm::setTitle);
        Forms.onTextChanged(binding.descriptionInput, vm::setDescription);
        binding.dueInput.setOnClickListener(v -> pickDue());
        binding.dueLayout.setEndIconOnClickListener(v -> {
            vm.setDueAt(null);
            renderDue();
            bindReminder();
        });
        binding.saveButton.setOnClickListener(v -> vm.save());

        vm.state().observe(getViewLifecycleOwner(), this::renderState);
        vm.subjects().observe(getViewLifecycleOwner(), list -> {
            subjects = list == null ? new ArrayList<>() : list;
            Pickers.bindSubjects(binding.subjectInput, subjects, vm.draft().subjectId, vm::setSubject);
        });
        vm.plans().observe(getViewLifecycleOwner(), list -> {
            plans = list == null ? new ArrayList<>() : list;
            Pickers.bindPlans(binding.planInput, plans, vm.draft().planId, vm::setPlan);
        });
        vm.errors().observe(getViewLifecycleOwner(), errors -> {
            Forms.setError(binding.titleLayout, errors.get(ValidationResult.FIELD_TITLE));
            Forms.setError(binding.subjectLayout, errors.get(ValidationResult.FIELD_SUBJECT));
            Forms.setError(binding.planLayout, errors.get(ValidationResult.FIELD_PLAN));
            Forms.setError(binding.reminderLayout, errors.get(ValidationResult.FIELD_REMINDER));
        });
        vm.saving().observe(getViewLifecycleOwner(), saving -> {
            binding.saveButton.setEnabled(!saving);
            binding.saveButton.setText(saving ? R.string.action_saving : R.string.action_save);
        });
        vm.persisted().observe(getViewLifecycleOwner(), this::renderPersisted);
        vm.messages().observe(getViewLifecycleOwner(), e -> MessageHost.show(this, e.consume()));
        vm.close().observe(getViewLifecycleOwner(), e -> {
            if (e.consume() != null) Screens.nav(this).popBackStack();
        });

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_delete, menu);
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                menu.findItem(R.id.action_delete).setVisible(vm.persisted().getValue() != null);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() == R.id.action_delete) {
                    Dialogs.confirm(requireContext(), R.string.task_delete_title,
                            getString(R.string.task_delete_message, vm.draft().title),
                            R.string.action_delete, vm::delete);
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void renderState(EditorState state) {
        binding.progress.setVisibility(state == EditorState.LOADING ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(state == EditorState.READY ? View.VISIBLE : View.INVISIBLE);
        if (state == EditorState.NOT_FOUND) {
            EmptyStates.show(binding.notFound, R.drawable.ic_task_24, R.string.task_not_found_title,
                    R.string.task_not_found_message, R.string.action_back, () -> Screens.nav(this).popBackStack());
        } else {
            EmptyStates.hide(binding.notFound);
        }
        if (state == EditorState.READY && !populated) {
            populated = true;
            Forms.setText(binding.titleInput, vm.draft().title);
            Forms.setText(binding.descriptionInput, vm.draft().description);
            Forms.dropdown(binding.priorityInput, Labels.priorities(requireContext()),
                    vm.draft().priority.ordinal(), i -> vm.setPriority(TaskPriority.values()[i]));
            Forms.dropdown(binding.statusInput, Labels.statuses(requireContext()),
                    vm.draft().status.ordinal(), i -> vm.setStatus(TaskStatus.values()[i]));
            Pickers.bindSubjects(binding.subjectInput, subjects, vm.draft().subjectId, vm::setSubject);
            Pickers.bindPlans(binding.planInput, plans, vm.draft().planId, vm::setPlan);
            renderDue();
            bindReminder();
            if (vm.isNew()) binding.titleInput.requestFocus();
        }
    }

    private void renderDue() {
        Long due = vm.draft().dueAt;
        Forms.setText(binding.dueInput, due == null ? "" : Formatters.dateTime(due, zone()));
        binding.dueLayout.setEndIconVisible(due != null);
    }

    /** Nhắc nhở chỉ bật khi có hạn chót và người dùng chưa tắt nhắc nhở trong Cài đặt. */
    private void bindReminder() {
        boolean hasDue = vm.draft().dueAt != null;
        boolean enabled = hasDue && vm.remindersEnabled();
        binding.reminderLayout.setEnabled(enabled);
        binding.reminderLayout.setHelperText(!vm.remindersEnabled()
                ? getString(R.string.field_reminder_disabled)
                : hasDue ? null : getString(R.string.field_reminder_needs_due));
        Forms.dropdown(binding.reminderInput, Labels.reminderOffsets(requireContext()),
                vm.reminder().ordinal(), i -> onReminderPicked(ReminderOffset.values()[i]));
    }

    private void onReminderPicked(ReminderOffset offset) {
        if (!offset.isEnabled()) {
            vm.setReminder(offset);
            return;
        }
        permissionHelper.ensure(() -> vm.setReminder(offset), () -> {
            vm.setReminder(ReminderOffset.NONE);
            if (binding != null) bindReminder();
        });
    }

    private void pickDue() {
        ZoneId zone = zone();
        Long due = vm.draft().dueAt;
        LocalDateTime current = due == null ? null : Formatters.toLocal(due, zone);
        LocalDate initialDate = current == null ? LocalDate.now(app.clock) : current.toLocalDate();
        LocalTime initialTime = current == null ? DEFAULT_DUE_TIME : current.toLocalTime();
        DateTimePickers.pickDate(this, getString(R.string.picker_due_date), initialDate, date ->
                DateTimePickers.pickTime(this, getString(R.string.picker_due_time), initialTime, time -> {
                    vm.setDueAt(date.atTime(time).atZone(zone).toInstant().toEpochMilli());
                    if (binding != null) {
                        renderDue();
                        bindReminder();
                    }
                }));
    }

    private void renderPersisted(@Nullable TaskEntity task) {
        requireActivity().invalidateMenu();
        if (task == null) {
            binding.metaText.setVisibility(View.GONE);
            return;
        }
        binding.metaText.setVisibility(View.VISIBLE);
        binding.metaText.setText(getString(R.string.task_meta,
                Formatters.dateTime(task.createdAt, zone()), Formatters.dateTime(task.updatedAt, zone())));
    }

    private ZoneId zone() {
        return app.clock.getZone();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        populated = false;
        binding = null;
    }
}
