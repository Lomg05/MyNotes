package com.example.mynotes.domain.validation;

/** Mã lỗi nghiệp vụ; UI ánh xạ sang thông báo tiếng Việt (ui.common.ErrorMessages). */
public enum ValidationError {
    TITLE_BLANK,
    NAME_BLANK,
    NAME_DUPLICATE,
    SUBJECT_NOT_FOUND,
    PLAN_NOT_FOUND,
    END_NOT_AFTER_START,
    PLAN_END_BEFORE_START,
    REMINDER_TARGET_NOT_FOUND,
    REMINDER_NEEDS_TIME,
    REMINDER_IN_PAST,
    NOT_FOUND
}
