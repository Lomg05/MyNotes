package com.example.mynotes.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.domain.model.EventDraft;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;

import java.time.Clock;
import java.util.List;

public class EventRepository {
    private final AppDatabase db;
    private final Clock clock;
    private final ReminderRepository reminders;

    public EventRepository(AppDatabase db, Clock clock, ReminderRepository reminders) {
        this.db = db;
        this.clock = clock;
        this.reminders = reminders;
    }

    public LiveData<List<EventEntity>> observeAll() {
        return db.eventDao().observeAll();
    }

    @Nullable
    public EventEntity getById(long id) {
        return db.eventDao().getById(id);
    }

    public List<EventEntity> findOverlaps(long startAt, long endAt, long excludeId) {
        return db.eventDao().findOverlapping(startAt, endAt, excludeId);
    }

    /**
     * createEvent / updateEvent. startAt &lt; endAt bắt buộc. Nếu trùng giờ với sự kiện khác và
     * {@code allowOverlap} = false → trả OVERLAP (chưa lưu) để người dùng sửa hoặc xác nhận.
     */
    public EventSaveResult save(EventDraft draft, ReminderOffset reminderOffset, boolean allowOverlap) {
        final ValidationResult validation = Validators.validateEvent(draft.title, draft.startAt, draft.endAt);
        final long now = clock.millis();
        final Long remindAt = reminderOffset.remindAt(draft.startAt);
        final EventEntity saved;
        try {
            if (draft.subjectId != null && db.subjectDao().getById(draft.subjectId) == null) {
                validation.add(ValidationResult.FIELD_SUBJECT, ValidationError.SUBJECT_NOT_FOUND);
            }
            if (remindAt != null && remindAt <= now) {
                Long current = draft.id == 0 ? null
                        : reminders.currentRemindAt(ReminderTargetType.EVENT, draft.id);
                if (!remindAt.equals(current)) {
                    validation.add(ValidationResult.FIELD_REMINDER, ValidationError.REMINDER_IN_PAST);
                }
            }
            if (!validation.isValid()) {
                return EventSaveResult.invalid(validation);
            }
            if (!allowOverlap) {
                List<EventEntity> overlaps = findOverlaps(draft.startAt, draft.endAt, draft.id);
                if (!overlaps.isEmpty()) {
                    return EventSaveResult.overlap(overlaps);
                }
            }
            saved = db.runInTransaction(() -> {
                EventEntity event;
                if (draft.id == 0) {
                    event = new EventEntity();
                    event.createdAt = now;
                } else {
                    event = db.eventDao().getById(draft.id);
                    if (event == null) {
                        return null;
                    }
                }
                event.title = Validators.clean(draft.title);
                event.startAt = draft.startAt;
                event.endAt = draft.endAt;
                event.subjectId = draft.subjectId;
                String location = Validators.clean(draft.location);
                event.location = location.isEmpty() ? null : location;
                event.description = draft.description == null ? "" : draft.description.trim();
                event.color = draft.color;
                event.updatedAt = now;
                if (draft.id == 0) {
                    event.id = db.eventDao().insert(event);
                } else {
                    db.eventDao().update(event);
                }
                return event;
            });
        } catch (RuntimeException e) {
            return EventSaveResult.error(e);
        }
        if (saved == null) {
            return EventSaveResult.invalid(ValidationResult.of(ValidationResult.FIELD_GENERAL, ValidationError.NOT_FOUND));
        }
        ReminderOutcome outcome;
        try {
            outcome = reminders.replaceForTarget(ReminderTargetType.EVENT, saved.id, remindAt);
        } catch (RuntimeException e) {
            outcome = ReminderOutcome.FAILED;
        }
        return EventSaveResult.saved(saved, outcome);
    }

    public OperationResult<Void> delete(long id) {
        try {
            reminders.cancelForTarget(ReminderTargetType.EVENT, id);
            db.runInTransaction(() -> {
                db.reminderDao().deleteForTarget(ReminderTargetType.EVENT, id);
                db.eventDao().deleteById(id);
            });
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }
}
