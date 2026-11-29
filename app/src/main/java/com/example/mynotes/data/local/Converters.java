package com.example.mynotes.data.local;

import androidx.room.TypeConverter;

import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

/**
 * Lưu enum theo tên (ổn định khi thêm giá trị mới, dễ đọc trong backup).
 * Đọc giá trị lạ (dữ liệu cũ/hỏng) trả về mặc định an toàn thay vì làm crash ứng dụng.
 */
public final class Converters {

    private Converters() {
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback) {
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    @TypeConverter
    public static String fromPriority(TaskPriority value) {
        return value == null ? null : value.name();
    }

    @TypeConverter
    public static TaskPriority toPriority(String value) {
        return parse(TaskPriority.class, value, TaskPriority.NORMAL);
    }

    @TypeConverter
    public static String fromStatus(TaskStatus value) {
        return value == null ? null : value.name();
    }

    @TypeConverter
    public static TaskStatus toStatus(String value) {
        return parse(TaskStatus.class, value, TaskStatus.TODO);
    }

    @TypeConverter
    public static String fromReminderState(ReminderState value) {
        return value == null ? null : value.name();
    }

    @TypeConverter
    public static ReminderState toReminderState(String value) {
        // Trạng thái lạ: coi như đã hủy để không đặt báo thức sai.
        return parse(ReminderState.class, value, ReminderState.CANCELLED);
    }

    @TypeConverter
    public static String fromTargetType(ReminderTargetType value) {
        return value == null ? null : value.name();
    }

    @TypeConverter
    public static ReminderTargetType toTargetType(String value) {
        return parse(ReminderTargetType.class, value, ReminderTargetType.TASK);
    }
}
