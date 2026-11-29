package com.example.mynotes.ui.screens.tasks;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.core.UiEvent;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskDraft;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.BaseViewModel;
import com.example.mynotes.ui.common.EditorState;
import com.example.mynotes.ui.common.Labels;

import java.util.List;

public class TaskEditorViewModel extends BaseViewModel {

    private static final class Loaded {
        final TaskEntity task;
        final Long remindAt;

        Loaded(TaskEntity task, Long remindAt) {
            this.task = task;
            this.remindAt = remindAt;
        }
    }

    private final MutableLiveData<EditorState> state = new MutableLiveData<>(EditorState.LOADING);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<ValidationResult> errors = new MutableLiveData<>(ValidationResult.ok());
    private final MutableLiveData<TaskEntity> persisted = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<Boolean>> close = new MutableLiveData<>();
    private final LiveData<List<SubjectEntity>> subjects;
    private final LiveData<List<PlanEntity>> plans;

    private TaskDraft draft = new TaskDraft();
    private TaskDraft original = new TaskDraft();
    private ReminderOffset reminder = ReminderOffset.NONE;
    private ReminderOffset originalReminder = ReminderOffset.NONE;

    public TaskEditorViewModel(AppContainer app, long taskId, long presetPlanId) {
        super(app);
        subjects = app.subjects.observeAll();
        plans = app.plans.observeAll();
        if (taskId == 0) {
            if (presetPlanId > 0) draft.planId = presetPlanId;
            original = draft.copy();
            state.setValue(EditorState.READY);
        } else {
            runAsync(() -> {
                TaskEntity task = app.tasks.getById(taskId);
                Long remindAt = task == null ? null
                        : app.reminders.currentRemindAt(ReminderTargetType.TASK, taskId);
                return new Loaded(task, remindAt);
            }, loaded -> {
                if (loaded.task == null) {
                    state.setValue(EditorState.NOT_FOUND);
                    return;
                }
                draft = TaskDraft.from(loaded.task);
                original = draft.copy();
                reminder = loaded.task.status == TaskStatus.DONE ? ReminderOffset.NONE
                        : ReminderOffset.fromDifference(loaded.task.dueAt, loaded.remindAt);
                originalReminder = reminder;
                persisted.setValue(loaded.task);
                state.setValue(EditorState.READY);
            });
        }
    }

    public LiveData<EditorState> state() { return state; }
    public LiveData<Boolean> saving() { return saving; }
    public LiveData<ValidationResult> errors() { return errors; }
    public LiveData<TaskEntity> persisted() { return persisted; }
    public LiveData<UiEvent<Boolean>> close() { return close; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }
    public LiveData<List<PlanEntity>> plans() { return plans; }

    public TaskDraft draft() { return draft; }
    public ReminderOffset reminder() { return reminder; }
    public boolean isNew() { return draft.id == 0; }

    public boolean remindersEnabled() {
        return app.settings.isRemindersEnabled();
    }

    public boolean isDirty() {
        return state.getValue() == EditorState.READY && (!draft.equals(original) || reminder != originalReminder);
    }

    public void setTitle(String value) {
        draft.title = value;
        clearError(ValidationResult.FIELD_TITLE);
    }

    public void setDescription(String value) { draft.description = value; }
    public void setPriority(TaskPriority value) { draft.priority = value; }
    public void setStatus(TaskStatus value) { draft.status = value; }

    public void setSubject(@Nullable Long id) {
        draft.subjectId = id;
        clearError(ValidationResult.FIELD_SUBJECT);
    }

    public void setPlan(@Nullable Long id) {
        draft.planId = id;
        clearError(ValidationResult.FIELD_PLAN);
    }

    public void setDueAt(@Nullable Long dueAt) {
        draft.dueAt = dueAt;
        if (dueAt == null) reminder = ReminderOffset.NONE;
        clearError(ValidationResult.FIELD_REMINDER);
    }

    public void setReminder(ReminderOffset value) {
        reminder = value;
        clearError(ValidationResult.FIELD_REMINDER);
    }

    private void clearError(String field) {
        ValidationResult current = errors.getValue();
        if (current == null || current.get(field) == null) return;
        ValidationResult next = new ValidationResult();
        for (java.util.Map.Entry<String, ValidationError> e : current.asMap().entrySet()) {
            if (!e.getKey().equals(field)) next.add(e.getKey(), e.getValue());
        }
        errors.setValue(next);
    }

    public void save() {
        if (Boolean.TRUE.equals(saving.getValue()) || state.getValue() != EditorState.READY) return;
        saving.setValue(true);
        TaskDraft snapshot = draft.copy();
        ReminderOffset offset = reminder;
        runAsync(() -> app.tasks.save(snapshot, offset), this::onSaved);
    }

    private void onSaved(OperationResult<TaskEntity> result) {
        saving.setValue(false);
        if (result.isSuccess() && result.getValue() != null) {
            draft.id = result.getValue().id;
            original = draft.copy();
            originalReminder = reminder;
            persisted.setValue(result.getValue());
            String notice = Labels.reminderNotice(app.context, result.getReminderOutcome());
            String saved = str(R.string.task_saved);
            message(notice == null ? saved : str(R.string.saved_with_notice, saved, notice));
            close.setValue(new UiEvent<>(true));
        } else if (result.getStatus() == OperationResult.Status.INVALID) {
            errors.setValue(result.getValidation());
            message(result.getValidation().get(ValidationResult.FIELD_GENERAL) != null
                    ? str(R.string.error_not_found) : str(R.string.error_fix_fields));
        } else {
            message(str(R.string.error_save_failed));
        }
    }

    @Override
    protected void onFailure() {
        saving.setValue(false);
    }

    public void delete() {
        if (isNew()) return;
        long id = draft.id;
        runAsync(() -> app.tasks.delete(id), result -> {
            if (result.isSuccess()) {
                original = draft.copy();
                originalReminder = reminder;
                message(str(R.string.task_deleted));
                close.setValue(new UiEvent<>(true));
            } else {
                message(str(R.string.error_action_failed));
            }
        });
    }
}
