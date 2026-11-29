package com.example.mynotes.domain.validation;

import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tập lỗi theo field; giữ lỗi đầu tiên của mỗi field. */
public final class ValidationResult {
    public static final String FIELD_TITLE = "title";
    public static final String FIELD_NAME = "name";
    public static final String FIELD_SUBJECT = "subject";
    public static final String FIELD_PLAN = "plan";
    public static final String FIELD_START = "start";
    public static final String FIELD_END = "end";
    public static final String FIELD_REMINDER = "reminder";
    public static final String FIELD_GENERAL = "general";

    private final Map<String, ValidationError> errors = new LinkedHashMap<>();

    public static ValidationResult ok() {
        return new ValidationResult();
    }

    public static ValidationResult of(String field, ValidationError error) {
        return new ValidationResult().add(field, error);
    }

    public ValidationResult add(String field, ValidationError error) {
        if (!errors.containsKey(field)) {
            errors.put(field, error);
        }
        return this;
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    @Nullable
    public ValidationError get(String field) {
        return errors.get(field);
    }

    public Map<String, ValidationError> asMap() {
        return Collections.unmodifiableMap(errors);
    }

    @Override
    public String toString() {
        return "ValidationResult" + errors;
    }
}
