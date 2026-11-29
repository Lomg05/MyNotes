package com.example.mynotes.ui.screens.calendar;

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
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.FragmentEventEditorBinding;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.ColorSwatches;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class EventEditorFragment extends Fragment {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private FragmentEventEditorBinding binding;
    private EventEditorViewModel vm;
    private NotificationPermissionHelper permissionHelper;
    private boolean populated;
    private List<SubjectEntity> subjects = new ArrayList<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionHelper = new NotificationPermissionHelper(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEventEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        long eventId = Screens.argLong(this, Screens.ARG_EVENT_ID);
        long startAt = Screens.argLong(this, Screens.ARG_START_AT);
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new EventEditorViewModel(app, eventId, startAt)))
                .get(EventEditorViewModel.class);
        Screens.setTitle(this, eventId == 0 ? R.string.title_event_new : R.string.title_event_edit);
        UnsavedChangesGuard.install(this, vm::isDirty);
        DateTimePickers.dismissStale(this);

        Forms.onTextChanged(binding.titleInput, vm::setTitle);
        Forms.onTextChanged(binding.locationInput, vm::setLocation);
        Forms.onTextChanged(binding.descriptionInput, vm::setDescription);
        binding.startDateInput.setOnClickListener(v -> DateTimePickers.pickDate(this,
                getString(R.string.picker_start_date), vm.start().toLocalDate(), date -> {
                    vm.setStart(date, vm.start().toLocalTime());
                    renderTimes();
                }));
        binding.startTimeInput.setOnClickListener(v -> DateTimePickers.pickTime(this,
                getString(R.string.picker_start_time), vm.start().toLocalTime(), time -> {
                    vm.setStart(vm.start().toLocalDate(), time);
                    renderTimes();
                }));
        binding.endDateInput.setOnClickListener(v -> DateTimePickers.pickDate(this,
                getString(R.string.picker_end_date), vm.end().toLocalDate(), date -> {
                    vm.setEnd(date, vm.end().toLocalTime());
                    renderTimes();
                }));
        binding.endTimeInput.setOnClickListener(v -> DateTimePickers.pickTime(this,
                getString(R.string.picker_end_time), vm.end().toLocalTime(), time -> {
                    vm.setEnd(vm.end().toLocalDate(), time);
                    renderTimes();
                }));
        binding.saveButton.setOnClickListener(v -> vm.save(false));

        vm.state().observe(getViewLifecycleOwner(), this::renderState);
        vm.subjects().observe(getViewLifecycleOwner(), list -> {
            subjects = list == null ? new ArrayList<>() : list;
            Pickers.bindSubjects(binding.subjectInput, subjects, vm.draft().subjectId, vm::setSubject);
        });
        vm.errors().observe(getViewLifecycleOwner(), errors -> {
            Forms.setError(binding.titleLayout, errors.get(ValidationResult.FIELD_TITLE));
            Forms.setError(binding.subjectLayout, errors.get(ValidationResult.FIELD_SUBJECT));
            Forms.setError(binding.reminderLayout, errors.get(ValidationResult.FIELD_REMINDER));
            ValidationError timeError = errors.get(ValidationResult.FIELD_END);
            binding.timeError.setVisibility(timeError == null ? View.GONE : View.VISIBLE);
            binding.timeError.setText(timeError == null ? null : Labels.error(requireContext(), timeError));
            binding.endDateLayout.setError(timeError == null ? null : " ");
            binding.endTimeLayout.setError(timeError == null ? null : " ");
        });
        vm.saving().observe(getViewLifecycleOwner(), saving -> {
            binding.saveButton.setEnabled(!saving);
            binding.saveButton.setText(saving ? R.string.action_saving : R.string.action_save);
        });
        vm.persisted().observe(getViewLifecycleOwner(), e -> requireActivity().invalidateMenu());
        vm.overlaps().observe(getViewLifecycleOwner(), e -> {
            List<EventEntity> list = e.consume();
            if (list != null) showOverlapWarning(list);
        });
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
                    Dialogs.confirm(requireContext(), R.string.event_delete_title,
                            getString(R.string.event_delete_message, vm.draft().title),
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
            EmptyStates.show(binding.notFound, R.drawable.ic_calendar_24, R.string.event_not_found_title,
                    R.string.event_not_found_message, R.string.action_back, () -> Screens.nav(this).popBackStack());
        } else {
            EmptyStates.hide(binding.notFound);
        }
        if (state == EditorState.READY && !populated) {
            populated = true;
            Forms.setText(binding.titleInput, vm.draft().title);
            Forms.setText(binding.locationInput, vm.draft().location);
            Forms.setText(binding.descriptionInput, vm.draft().description);
            Pickers.bindSubjects(binding.subjectInput, subjects, vm.draft().subjectId, vm::setSubject);
            ColorSwatches.bind(binding.colorContainer, vm.draft().color, vm::setColor);
            renderTimes();
            bindReminder();
            if (vm.isNew()) binding.titleInput.requestFocus();
        }
    }

    private void renderTimes() {
        if (binding == null) return;
        LocalDateTime start = vm.start();
        LocalDateTime end = vm.end();
        Forms.setText(binding.startDateInput, Formatters.date(start.toLocalDate()));
        Forms.setText(binding.startTimeInput, TIME.format(start));
        Forms.setText(binding.endDateInput, Formatters.date(end.toLocalDate()));
        Forms.setText(binding.endTimeInput, TIME.format(end));
    }

    private void bindReminder() {
        boolean enabled = vm.remindersEnabled();
        binding.reminderLayout.setEnabled(enabled);
        binding.reminderLayout.setHelperText(enabled ? null : getString(R.string.field_reminder_disabled));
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

    /** Trùng lịch: không chặn im lặng – cho người dùng sửa lại hoặc xác nhận lưu. */
    private void showOverlapWarning(List<EventEntity> overlaps) {
        StringBuilder list = new StringBuilder();
        for (EventEntity e : overlaps) {
            if (list.length() > 0) list.append('\n');
            list.append("• ").append(e.title).append(" (")
                    .append(Formatters.eventRange(e, vm.zone())).append(')');
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.event_overlap_title)
                .setMessage(getString(R.string.event_overlap_message, list))
                .setPositiveButton(R.string.event_overlap_save, (d, w) -> vm.save(true))
                .setNegativeButton(R.string.event_overlap_edit, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        populated = false;
        binding = null;
    }
}
