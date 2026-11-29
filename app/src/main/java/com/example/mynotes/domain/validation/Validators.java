package com.example.mynotes.domain.validation;

import androidx.annotation.Nullable;

/** Quy tắc kiểm tra dữ liệu đầu vào, không phụ thuộc Android. */
public final class Validators {

    private Validators() {
    }

    /** Trim; null thành chuỗi rỗng. */
    public static String clean(@Nullable String value) {
        return value == null ? "" : value.trim();
    }

    public static ValidationResult validateTitle(@Nullable String title) {
        ValidationResult result = new ValidationResult();
        if (clean(title).isEmpty()) {
            result.add(ValidationResult.FIELD_TITLE, ValidationError.TITLE_BLANK);
        }
        return result;
    }

    public static ValidationResult validateSubjectName(@Nullable String name) {
        ValidationResult result = new ValidationResult();
        if (clean(name).isEmpty()) {
            result.add(ValidationResult.FIELD_NAME, ValidationError.NAME_BLANK);
        }
        return result;
    }

    /** Event: tiêu đề bắt buộc và startAt &lt; endAt. */
    public static ValidationResult validateEvent(@Nullable String title, long startAt, long endAt) {
        ValidationResult result = validateTitle(title);
        if (endAt <= startAt) {
            result.add(ValidationResult.FIELD_END, ValidationError.END_NOT_AFTER_START);
        }
        return result;
    }

    /** Plan: tên bắt buộc; nếu có cả hai ngày thì ngày kết thúc không trước ngày bắt đầu. */
    public static ValidationResult validatePlan(@Nullable String name, @Nullable Long startEpochDay,
                                                @Nullable Long endEpochDay) {
        ValidationResult result = new ValidationResult();
        if (clean(name).isEmpty()) {
            result.add(ValidationResult.FIELD_NAME, ValidationError.NAME_BLANK);
        }
        if (startEpochDay != null && endEpochDay != null && endEpochDay < startEpochDay) {
            result.add(ValidationResult.FIELD_END, ValidationError.PLAN_END_BEFORE_START);
        }
        return result;
    }

    /** Reminder: target phải tồn tại, có thời điểm và thời điểm ở tương lai. */
    public static ValidationResult validateReminder(boolean targetExists, @Nullable Long remindAt, long now) {
        ValidationResult result = new ValidationResult();
        if (!targetExists) {
            result.add(ValidationResult.FIELD_REMINDER, ValidationError.REMINDER_TARGET_NOT_FOUND);
        } else if (remindAt == null) {
            result.add(ValidationResult.FIELD_REMINDER, ValidationError.REMINDER_NEEDS_TIME);
        } else if (remindAt <= now) {
            result.add(ValidationResult.FIELD_REMINDER, ValidationError.REMINDER_IN_PAST);
        }
        return result;
    }
}
