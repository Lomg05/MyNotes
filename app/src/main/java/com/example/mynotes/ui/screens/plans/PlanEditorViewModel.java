package com.example.mynotes.ui.screens.plans;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.core.UiEvent;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.domain.model.PlanDraft;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.BaseViewModel;
import com.example.mynotes.ui.common.EditorState;

public class PlanEditorViewModel extends BaseViewModel {
    private final MutableLiveData<EditorState> state = new MutableLiveData<>(EditorState.LOADING);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<ValidationResult> errors = new MutableLiveData<>(ValidationResult.ok());
    private final MutableLiveData<UiEvent<PlanEntity>> saved = new MutableLiveData<>();

    private PlanDraft draft = new PlanDraft();
    private PlanDraft original = new PlanDraft();

    public PlanEditorViewModel(AppContainer app, long planId) {
        super(app);
        if (planId == 0) {
            state.setValue(EditorState.READY);
        } else {
            runAsync(() -> app.plans.getById(planId), plan -> {
                if (plan == null) {
                    state.setValue(EditorState.NOT_FOUND);
                    return;
                }
                draft = PlanDraft.from(plan);
                original = draft.copy();
                state.setValue(EditorState.READY);
            });
        }
    }

    public LiveData<EditorState> state() { return state; }
    public LiveData<Boolean> saving() { return saving; }
    public LiveData<ValidationResult> errors() { return errors; }
    public LiveData<UiEvent<PlanEntity>> saved() { return saved; }

    public PlanDraft draft() { return draft; }
    public boolean isNew() { return draft.id == 0; }

    public boolean isDirty() {
        return state.getValue() == EditorState.READY && !draft.equals(original);
    }

    public void setName(String value) {
        draft.name = value;
        ValidationResult e = errors.getValue();
        if (e != null && e.get(ValidationResult.FIELD_NAME) != null) {
            ValidationResult next = new ValidationResult();
            if (e.get(ValidationResult.FIELD_END) != null) {
                next.add(ValidationResult.FIELD_END, e.get(ValidationResult.FIELD_END));
            }
            errors.setValue(next);
        }
    }

    public void setGoal(String value) { draft.goal = value; }

    public void setStartDate(@Nullable Long epochDay) {
        draft.startDate = epochDay;
        clearDateError();
    }

    public void setEndDate(@Nullable Long epochDay) {
        draft.endDate = epochDay;
        clearDateError();
    }

    private void clearDateError() {
        ValidationResult e = errors.getValue();
        if (e != null && e.get(ValidationResult.FIELD_END) != null) {
            ValidationResult next = new ValidationResult();
            if (e.get(ValidationResult.FIELD_NAME) != null) {
                next.add(ValidationResult.FIELD_NAME, e.get(ValidationResult.FIELD_NAME));
            }
            errors.setValue(next);
        }
    }

    public void save() {
        if (Boolean.TRUE.equals(saving.getValue()) || state.getValue() != EditorState.READY) return;
        saving.setValue(true);
        PlanDraft snapshot = draft.copy();
        runAsync(() -> app.plans.save(snapshot), this::onSaved);
    }

    private void onSaved(OperationResult<PlanEntity> result) {
        saving.setValue(false);
        if (result.isSuccess() && result.getValue() != null) {
            draft.id = result.getValue().id;
            original = draft.copy();
            errors.setValue(ValidationResult.ok());
            message(str(R.string.plan_saved));
            saved.setValue(new UiEvent<>(result.getValue()));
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
}
