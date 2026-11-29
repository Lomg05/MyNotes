package com.example.mynotes.data.repository;

import androidx.lifecycle.LiveData;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;

import java.time.Clock;
import java.util.List;
import java.util.Locale;

public class SubjectRepository {
    private final AppDatabase db;
    private final Clock clock;

    public SubjectRepository(AppDatabase db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public LiveData<List<SubjectEntity>> observeAll() {
        return db.subjectDao().observeAll();
    }

    public List<SubjectEntity> getAll() {
        return db.subjectDao().getAll();
    }

    /** Tạo (id = 0) hoặc sửa môn học. Tên trim, không rỗng, không trùng (không phân biệt hoa/thường). */
    public OperationResult<SubjectEntity> save(long id, String rawName, int color) {
        ValidationResult validation = Validators.validateSubjectName(rawName);
        if (!validation.isValid()) {
            return OperationResult.invalid(validation);
        }
        String name = Validators.clean(rawName);
        try {
            return db.runInTransaction(() -> {
                if (isDuplicate(name, id)) {
                    return OperationResult.<SubjectEntity>invalid(ValidationResult.FIELD_NAME,
                            ValidationError.NAME_DUPLICATE);
                }
                SubjectEntity subject;
                if (id == 0) {
                    subject = new SubjectEntity();
                    subject.createdAt = clock.millis();
                } else {
                    subject = db.subjectDao().getById(id);
                    if (subject == null) {
                        return OperationResult.<SubjectEntity>invalid(ValidationResult.FIELD_GENERAL,
                                ValidationError.NOT_FOUND);
                    }
                }
                subject.name = name;
                subject.color = color;
                if (id == 0) {
                    subject.id = db.subjectDao().insert(subject);
                } else {
                    db.subjectDao().update(subject);
                }
                return OperationResult.success(subject);
            });
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    /** Lưu trữ chỉ ẩn môn học khỏi danh sách chọn; liên kết với Note/Task/Event giữ nguyên. */
    public OperationResult<Void> setArchived(long id, boolean archived) {
        try {
            SubjectEntity subject = db.subjectDao().getById(id);
            if (subject == null) {
                return OperationResult.invalid(ValidationResult.FIELD_GENERAL, ValidationError.NOT_FOUND);
            }
            subject.archived = archived;
            db.subjectDao().update(subject);
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    /** Xóa môn học: Note/Task/Event liên quan được giữ lại và bỏ liên kết (subjectId = null). */
    public OperationResult<Void> delete(long id) {
        try {
            db.runInTransaction(() -> {
                db.noteDao().detachSubject(id);
                db.taskDao().detachSubject(id);
                db.eventDao().detachSubject(id);
                db.subjectDao().deleteById(id);
            });
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    private boolean isDuplicate(String name, long excludeId) {
        String key = name.toLowerCase(Locale.ROOT);
        for (SubjectEntity s : db.subjectDao().getAll()) {
            if (s.id != excludeId && s.name.trim().toLowerCase(Locale.ROOT).equals(key)) {
                return true;
            }
        }
        return false;
    }
}
