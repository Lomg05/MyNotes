package com.example.mynotes.data.repository;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.validation.ValidationResult;

import java.util.Collections;
import java.util.List;

/** Kết quả lưu Event; OVERLAP nghĩa là chưa lưu và cần người dùng xác nhận. */
public final class EventSaveResult {

    public enum Status { SAVED, INVALID, OVERLAP, ERROR }

    public final Status status;
    @Nullable public final EventEntity event;
    public final ValidationResult validation;
    public final List<EventEntity> overlaps;
    public final ReminderOutcome reminderOutcome;
    @Nullable public final Throwable error;

    private EventSaveResult(Status status, @Nullable EventEntity event, ValidationResult validation,
                            List<EventEntity> overlaps, ReminderOutcome reminderOutcome,
                            @Nullable Throwable error) {
        this.status = status;
        this.event = event;
        this.validation = validation;
        this.overlaps = overlaps;
        this.reminderOutcome = reminderOutcome;
        this.error = error;
    }

    public static EventSaveResult saved(EventEntity event, ReminderOutcome outcome) {
        return new EventSaveResult(Status.SAVED, event, ValidationResult.ok(), Collections.emptyList(), outcome, null);
    }

    public static EventSaveResult invalid(ValidationResult validation) {
        return new EventSaveResult(Status.INVALID, null, validation, Collections.emptyList(), ReminderOutcome.NONE, null);
    }

    public static EventSaveResult overlap(List<EventEntity> overlaps) {
        return new EventSaveResult(Status.OVERLAP, null, ValidationResult.ok(), overlaps, ReminderOutcome.NONE, null);
    }

    public static EventSaveResult error(Throwable error) {
        return new EventSaveResult(Status.ERROR, null, ValidationResult.ok(), Collections.emptyList(), ReminderOutcome.NONE, error);
    }
}
