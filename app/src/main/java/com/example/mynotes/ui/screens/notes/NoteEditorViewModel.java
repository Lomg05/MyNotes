package com.example.mynotes.ui.screens.notes;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.core.UiEvent;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.domain.model.NoteDraft;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.BaseViewModel;
import com.example.mynotes.ui.common.EditorState;

import java.util.List;

/** Soạn ghi chú. Draft nằm trong ViewModel nên không mất khi xoay màn hình hoặc khi lưu lỗi. */
public class NoteEditorViewModel extends BaseViewModel {
    private final MutableLiveData<EditorState> state = new MutableLiveData<>(EditorState.LOADING);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<ValidationResult> errors = new MutableLiveData<>(ValidationResult.ok());
    private final MutableLiveData<NoteEntity> persisted = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<Boolean>> close = new MutableLiveData<>();
    private final LiveData<List<SubjectEntity>> subjects;

    private NoteDraft draft = new NoteDraft();
    private NoteDraft original = new NoteDraft();

    public NoteEditorViewModel(AppContainer app, long noteId) {
        super(app);
        subjects = app.subjects.observeAll();
        if (noteId == 0) {
            state.setValue(EditorState.READY);
        } else {
            runAsync(() -> app.notes.getById(noteId), note -> {
                if (note == null) {
                    state.setValue(EditorState.NOT_FOUND);
                    return;
                }
                draft = NoteDraft.from(note);
                original = draft.copy();
                persisted.setValue(note);
                state.setValue(EditorState.READY);
            });
        }
    }

    public LiveData<EditorState> state() { return state; }
    public LiveData<Boolean> saving() { return saving; }
    public LiveData<ValidationResult> errors() { return errors; }
    public LiveData<NoteEntity> persisted() { return persisted; }
    public LiveData<UiEvent<Boolean>> close() { return close; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }

    public NoteDraft draft() {
        return draft;
    }

    public boolean isNew() {
        return draft.id == 0;
    }

    public boolean isDirty() {
        return state.getValue() == EditorState.READY && !draft.equals(original);
    }

    public void setTitle(String value) {
        draft.title = value;
        clearError(ValidationResult.FIELD_TITLE);
    }

    public void setContent(String value) { draft.content = value; }
    public void setTags(String value) { draft.tags = value; }

    public void setSubject(@Nullable Long subjectId) {
        draft.subjectId = subjectId;
        clearError(ValidationResult.FIELD_SUBJECT);
    }

    private void clearError(String field) {
        ValidationResult current = errors.getValue();
        if (current != null && current.get(field) != null) {
            ValidationResult next = new ValidationResult();
            for (java.util.Map.Entry<String, ValidationError> e : current.asMap().entrySet()) {
                if (!e.getKey().equals(field)) next.add(e.getKey(), e.getValue());
            }
            errors.setValue(next);
        }
    }

    public void save() {
        if (Boolean.TRUE.equals(saving.getValue()) || state.getValue() != EditorState.READY) return;
        saving.setValue(true);
        NoteDraft snapshot = draft.copy();
        runAsync(() -> app.notes.save(snapshot), this::onSaved);
    }

    private void onSaved(OperationResult<NoteEntity> result) {
        saving.setValue(false);
        if (result.isSuccess() && result.getValue() != null) {
            draft.id = result.getValue().id;
            original = draft.copy();
            persisted.setValue(result.getValue());
            errors.setValue(ValidationResult.ok());
            message(str(R.string.note_saved));
            close.setValue(new UiEvent<>(true));
        } else if (result.getStatus() == OperationResult.Status.INVALID) {
            errors.setValue(result.getValidation());
            ValidationError general = result.getValidation().get(ValidationResult.FIELD_GENERAL);
            message(general != null ? str(R.string.error_not_found) : str(R.string.error_fix_fields));
        } else {
            message(str(R.string.error_save_failed));
        }
    }

    @Override
    protected void onFailure() {
        saving.setValue(false);
    }

    public void toggleArchive() {
        NoteEntity note = persisted.getValue();
        if (note == null) return;
        if (isDirty()) {
            message(str(R.string.note_save_before_archive));
            return;
        }
        boolean archive = !note.isArchived();
        runAsync(() -> app.notes.setArchived(note.id, archive), result -> {
            if (result.isSuccess()) {
                persisted.setValue(result.getValue());
                message(str(archive ? R.string.note_archived : R.string.note_unarchived));
                if (archive) close.setValue(new UiEvent<>(true));
            } else {
                message(str(R.string.error_action_failed));
            }
        });
    }

    public void delete() {
        if (isNew()) return;
        long id = draft.id;
        runAsync(() -> app.notes.delete(id), result -> {
            if (result.isSuccess()) {
                original = draft.copy();
                message(str(R.string.note_deleted));
                close.setValue(new UiEvent<>(true));
            } else {
                message(str(R.string.error_action_failed));
            }
        });
    }
}
