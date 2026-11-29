package com.example.mynotes.domain.model;

import androidx.annotation.Nullable;

/**
 * Khoảng thời gian nhắc trước hạn chót (Task) hoặc giờ bắt đầu (Event).
 * Thứ tự khớp với R.array.reminder_offsets.
 */
public enum ReminderOffset {
    NONE(-1),
    AT_TIME(0),
    MINUTES_5(5),
    MINUTES_15(15),
    MINUTES_30(30),
    HOURS_1(60),
    DAYS_1(24 * 60);

    private static final long MINUTE_MS = 60_000L;

    public final long minutes;

    ReminderOffset(long minutes) {
        this.minutes = minutes;
    }

    public boolean isEnabled() {
        return this != NONE;
    }

    /** Thời điểm nhắc, hoặc null nếu không nhắc / không có mốc thời gian. */
    @Nullable
    public Long remindAt(@Nullable Long targetTime) {
        if (this == NONE || targetTime == null) {
            return null;
        }
        return targetTime - minutes * MINUTE_MS;
    }

    /** Suy ra offset từ mốc thời gian và thời điểm nhắc đã lưu. */
    public static ReminderOffset fromDifference(@Nullable Long targetTime, @Nullable Long remindAt) {
        if (targetTime == null || remindAt == null) {
            return NONE;
        }
        long diff = targetTime - remindAt;
        for (ReminderOffset offset : values()) {
            if (offset != NONE && offset.minutes * MINUTE_MS == diff) {
                return offset;
            }
        }
        return NONE;
    }
}
