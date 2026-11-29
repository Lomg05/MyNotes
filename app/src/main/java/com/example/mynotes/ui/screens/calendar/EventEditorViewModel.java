package com.example.mynotes.ui.screens.calendar;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.UiEvent;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.repository.EventSaveResult;
import com.example.mynotes.domain.model.EventDraft;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.BaseViewModel;
import com.example.mynotes.ui.common.ColorSwatches;
import com.example.mynotes.ui.common.EditorState;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Labels;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

public class EventEditorViewModel extends BaseViewModel {
    private static final long HOUR_MS = 3_600_000L;

    private static final class Loaded {
        final EventEntity event;
        final Long remindAt;

        Loaded(EventEntity event, Long remindAt) {
            this.event = event;
            this.remindAt = remindAt;
        }
    }

    private final MutableLiveData<EditorState> state = new MutableLiveData<>(EditorState.LOADING);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<ValidationResult> errors = new MutableLiveData<>(ValidationResult.ok());
    private final MutableLiveData<EventEntity> persisted = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<Boolean>> close = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<List<EventEntity>>> overlaps = new MutableLiveData<>();
    private final LiveData<List<SubjectEntity>> subjects;

    private EventDraft draft = new EventDraft();
    private EventDraft original = new EventDraft();
    private ReminderOffset reminder = ReminderOffset.NONE;
    private ReminderOffset originalReminder = ReminderOffset.NONE;

    public EventEditorViewModel(AppContainer app, long eventId, long presetStartAt) {
        super(app);
        subjects = app.subjects.observeAll();
        if (eventId == 0) {
            long start = presetStartAt > 0 ? presetStartAt : nextHour();
            draft.startAt = start;
            draft.endAt = start + HOUR_MS;
            draft.color = ColorSwatches.DEFAULT;
            original = draft.copy();
            state.setValue(EditorState.READY);
        } else {
            runAsync(() -> {
                EventEntity event = app.events.getById(eventId);
                Long remindAt = event == null ? null
                        : app.reminders.currentRemindAt(ReminderTargetType.EVENT, eventId);
                return new Loaded(event, remindAt);
            }, loaded -> {
                if (loaded.event == null) {
                    state.setValue(EditorState.NOT_FOUND);
                    return;
                }
                draft = EventDraft.from(loaded.event);
                original = draft.copy();
                reminder = ReminderOffset.fromDifference(loaded.event.startAt, loaded.remindAt);
                originalReminder = reminder;
                persisted.setValue(loaded.event);
                state.setValue(EditorState.READY);
            });
        }
    }

    private long nextHour() {
        return LocalDateTime.now(app.clock).truncatedTo(ChronoUnit.HOURS).plusHours(1)
                .atZone(zone()).toInstant().toEpochMilli();
    }

    public ZoneId zone() {
        return app.clock.getZone();
    }

    public LiveData<EditorState> state() { return state; }
    public LiveData<Boolean> saving() { return saving; }
    public LiveData<ValidationResult> errors() { return errors; }
    public LiveData<EventEntity> persisted() { return persisted; }
    public LiveData<UiEvent<Boolean>> close() { return close; }
    public LiveData<UiEvent<List<EventEntity>>> overlaps() { return overlaps; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }

    public EventDraft draft() { return draft; }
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

    public void setLocation(String value) { draft.location = value; }
    public void setDescription(String value) { draft.description = value; }
    public void setColor(int value) { draft.color = value; }

    public void setSubject(@Nullable Long id) {
        draft.subjectId = id;
        clearError(ValidationResult.FIELD_SUBJECT);
    }

    public void setReminder(ReminderOffset value) {
        reminder = value;
        clearError(ValidationResult.FIELD_REMINDER);
    }

    public LocalDateTime start() {
        return Formatters.toLocal(draft.startAt, zone());
    }

    public LocalDateTime end() {
        return Formatters.toLocal(draft.endAt, zone());
    }

    /** Đổi giờ bắt đầu và giữ nguyên thời lượng sự kiện. */
    public void setStart(LocalDate date, LocalTime time) {
        long duration = draft.endAt - draft.startAt;
        if (duration <= 0) duration = HOUR_MS;
        draft.startAt = toMillis(date, time);
        draft.endAt = draft.startAt + duration;
        clearError(ValidationResult.FIELD_END);
        clearError(ValidationResult.FIELD_REMINDER);
    }

    public void setEnd(LocalDate date, LocalTime time) {
        draft.endAt = toMillis(date, time);
        clearError(ValidationResult.FIELD_END);
    }

    private long toMillis(LocalDate date, LocalTime time) {
        return date.atTime(time).atZone(zone()).toInstant().toEpochMilli();
    }

    private void clearError(String field) {
        ValidationResult current = errors.getValue();
        if (current == null || current.get(field) == null) return;
        ValidationResult next = new ValidationResult();
        for (Map.Entry<String, ValidationError> e : current.asMap().entrySet()) {
            if (!e.getKey().equals(field)) next.add(e.getKey(), e.getValue());
        }
        errors.setValue(next);
    }

    /** @param allowOverlap true sau khi người dùng xác nhận "Vẫn lưu" trong cảnh báo trùng lịch. */
    public void save(boolean allowOverlap) {
        if (Boolean.TRUE.equals(saving.getValue()) || state.getValue() != EditorState.READY) return;
        saving.setValue(true);
        EventDraft snapshot = draft.copy();
        ReminderOffset offset = reminder;
        runAsync(() -> app.events.save(snapshot, offset, allowOverlap), this::onSaved);
    }

    private void onSaved(EventSaveResult result) {
        saving.setValue(false);
        switch (result.status) {
            case SAVED:
                if (result.event != null) {
                    draft.id = result.event.id;
                    persisted.setValue(result.event);
                }
                original = draft.copy();
                originalReminder = reminder;
                errors.setValue(ValidationResult.ok());
                String notice = Labels.reminderNotice(app.context, result.reminderOutcome);
                String saved = str(R.string.event_saved);
                message(notice == null ? saved : str(R.string.saved_with_notice, saved, notice));
                close.setValue(new UiEvent<>(true));
                break;
            case OVERLAP:
                overlaps.setValue(new UiEvent<>(result.overlaps));
                break;
            case INVALID:
                errors.setValue(result.validation);
                message(result.validation.get(ValidationResult.FIELD_GENERAL) != null
                        ? str(R.string.error_not_found) : str(R.string.error_fix_fields));
                break;
            case ERROR:
            default:
                message(str(R.string.error_save_failed));
                break;
        }
    }

    @Override
    protected void onFailure() {
        saving.setValue(false);
    }

    public void delete() {
        if (isNew()) return;
        long id = draft.id;
        runAsync(() -> app.events.delete(id), result -> {
            if (result.isSuccess()) {
                original = draft.copy();
                originalReminder = reminder;
                message(str(R.string.event_deleted));
                close.setValue(new UiEvent<>(true));
            } else {
                message(str(R.string.error_action_failed));
            }
        });
    }
}
