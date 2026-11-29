package com.example.mynotes.ui.common;

import android.content.Context;

import com.example.mynotes.R;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.validation.ValidationError;

import java.util.Arrays;
import java.util.List;

/** Nhãn tiếng Việt cho enum và mã lỗi. */
public final class Labels {

    private Labels() {
    }

    public static List<String> priorities(Context c) {
        return Arrays.asList(c.getResources().getStringArray(R.array.task_priorities));
    }

    public static String priority(Context c, TaskPriority p) {
        return priorities(c).get(p.ordinal());
    }

    public static List<String> statuses(Context c) {
        return Arrays.asList(c.getResources().getStringArray(R.array.task_statuses));
    }

    public static String status(Context c, TaskStatus s) {
        return statuses(c).get(s.ordinal());
    }

    public static List<String> reminderOffsets(Context c) {
        return Arrays.asList(c.getResources().getStringArray(R.array.reminder_offsets));
    }

    public static String error(Context c, ValidationError error) {
        switch (error) {
            case TITLE_BLANK:
                return c.getString(R.string.error_title_blank);
            case NAME_BLANK:
                return c.getString(R.string.error_name_blank);
            case NAME_DUPLICATE:
                return c.getString(R.string.error_name_duplicate);
            case SUBJECT_NOT_FOUND:
                return c.getString(R.string.error_subject_not_found);
            case PLAN_NOT_FOUND:
                return c.getString(R.string.error_plan_not_found);
            case END_NOT_AFTER_START:
                return c.getString(R.string.error_end_not_after_start);
            case PLAN_END_BEFORE_START:
                return c.getString(R.string.error_plan_end_before_start);
            case REMINDER_TARGET_NOT_FOUND:
                return c.getString(R.string.error_reminder_target);
            case REMINDER_NEEDS_TIME:
                return c.getString(R.string.error_reminder_needs_time);
            case REMINDER_IN_PAST:
                return c.getString(R.string.error_reminder_in_past);
            case NOT_FOUND:
            default:
                return c.getString(R.string.error_not_found);
        }
    }

    /** Ghi chú thêm sau khi lưu, hoặc null nếu không cần báo. */
    public static String reminderNotice(Context c, ReminderOutcome outcome) {
        switch (outcome) {
            case EXACT:
                return c.getString(R.string.reminder_set_exact);
            case INEXACT:
                return c.getString(R.string.reminder_set_inexact);
            case NO_PERMISSION:
                return c.getString(R.string.reminder_no_permission);
            case DISABLED:
                return c.getString(R.string.reminder_disabled);
            case FAILED:
                return c.getString(R.string.reminder_failed);
            case NONE:
            case UNCHANGED:
            default:
                return null;
        }
    }
}
