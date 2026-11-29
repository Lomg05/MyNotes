package com.example.mynotes.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.domain.model.NoteDraft;
import com.example.mynotes.domain.usecase.Tags;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;

import java.time.Clock;
import java.util.List;

public class NoteRepository {
    private final AppDatabase db;
    private final Clock clock;

    public NoteRepository(AppDatabase db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public LiveData<List<NoteEntity>> observeAll() {
        return db.noteDao().observeAll();
    }

    @Nullable
    public NoteEntity getById(long id) {
        return db.noteDao().getById(id);
    }

    /**
     * createNote (id = 0) / updateNote. Tiêu đề trim, không rỗng; môn học (nếu có) phải tồn tại.
     * Dữ liệu không hợp lệ hoặc lỗi → không ghi gì, draft của UI giữ nguyên.
     */
    public OperationResult<NoteEntity> save(NoteDraft draft) {
        final ValidationResult validation = Validators.validateTitle(draft.title);
        try {
            return db.runInTransaction(() -> {
                if (draft.subjectId != null && db.subjectDao().getById(draft.subjectId) == null) {
                    validation.add(ValidationResult.FIELD_SUBJECT, ValidationError.SUBJECT_NOT_FOUND);
                }
                if (!validation.isValid()) {
                    return OperationResult.<NoteEntity>invalid(validation);
                }
                long now = clock.millis();
                NoteEntity note;
                if (draft.id == 0) {
                    note = new NoteEntity();
                    note.createdAt = now;
                } else {
                    note = db.noteDao().getById(draft.id);
                    if (note == null) {
                        return OperationResult.<NoteEntity>invalid(ValidationResult.FIELD_GENERAL,
                                ValidationError.NOT_FOUND);
                    }
                }
                note.title = Validators.clean(draft.title);
                note.content = draft.content == null ? "" : draft.content;
                note.subjectId = draft.subjectId;
                note.tags = Tags.normalize(draft.tags);
                note.updatedAt = now;
                if (draft.id == 0) {
                    note.id = db.noteDao().insert(note);
                } else {
                    db.noteDao().update(note);
                }
                return OperationResult.success(note);
            });
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    public OperationResult<NoteEntity> setArchived(long id, boolean archived) {
        try {
            NoteEntity note = db.noteDao().getById(id);
            if (note == null) {
                return OperationResult.invalid(ValidationResult.FIELD_GENERAL, ValidationError.NOT_FOUND);
            }
            note.archivedAt = archived ? clock.millis() : null;
            db.noteDao().update(note);
            return OperationResult.success(note);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    public OperationResult<Void> delete(long id) {
        try {
            db.noteDao().deleteById(id);
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }
}
