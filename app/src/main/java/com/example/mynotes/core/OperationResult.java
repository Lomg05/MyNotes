package com.example.mynotes.core;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;

/**
 * Kết quả của một thao tác ghi: thành công, dữ liệu không hợp lệ, hoặc lỗi hệ thống.
 * Khi không thành công, không có thay đổi nào được ghi vào database.
 */
public final class OperationResult<T> {

    public enum Status { SUCCESS, INVALID, ERROR }

    private final Status status;
    @Nullable private final T value;
    @NonNull private final ValidationResult validation;
    @Nullable private final Throwable error;
    @NonNull private final ReminderOutcome reminderOutcome;

    private OperationResult(Status status, @Nullable T value, @NonNull ValidationResult validation,
                            @Nullable Throwable error, @NonNull ReminderOutcome reminderOutcome) {
        this.status = status;
        this.value = value;
        this.validation = validation;
        this.error = error;
        this.reminderOutcome = reminderOutcome;
    }

    public static <T> OperationResult<T> success(@Nullable T value) {
        return new OperationResult<>(Status.SUCCESS, value, ValidationResult.ok(), null, ReminderOutcome.NONE);
    }

    public static <T> OperationResult<T> success(@Nullable T value, @NonNull ReminderOutcome outcome) {
        return new OperationResult<>(Status.SUCCESS, value, ValidationResult.ok(), null, outcome);
    }

    public static <T> OperationResult<T> invalid(@NonNull ValidationResult validation) {
        return new OperationResult<>(Status.INVALID, null, validation, null, ReminderOutcome.NONE);
    }

    public static <T> OperationResult<T> invalid(String field, ValidationError error) {
        return invalid(ValidationResult.of(field, error));
    }

    public static <T> OperationResult<T> error(@NonNull Throwable error) {
        return new OperationResult<>(Status.ERROR, null, ValidationResult.ok(), error, ReminderOutcome.NONE);
    }

    public Status getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    @Nullable
    public T getValue() {
        return value;
    }

    @NonNull
    public ValidationResult getValidation() {
        return validation;
    }

    @Nullable
    public Throwable getError() {
        return error;
    }

    @NonNull
    public ReminderOutcome getReminderOutcome() {
        return reminderOutcome;
    }
}
