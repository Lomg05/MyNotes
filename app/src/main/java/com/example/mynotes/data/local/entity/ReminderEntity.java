package com.example.mynotes.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;

import java.util.Objects;

/**
 * Nhắc nhở cho đúng một Task hoặc Event. Không dùng FK vì target đa hình;
 * repository đảm bảo target tồn tại và dọn reminder khi target bị xóa.
 */
@Entity(tableName = "reminders",
        indices = {@Index({"targetType", "targetId"}), @Index("status")})
public class ReminderEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public ReminderTargetType targetType = ReminderTargetType.TASK;

    public long targetId;

    public long remindAt;

    @NonNull
    public ReminderState status = ReminderState.SCHEDULED;

    /** ID dùng cho Notification và request code của PendingIntent. */
    public int notificationId;

    public long createdAt;

    public long updatedAt;

    public ReminderEntity copy() {
        ReminderEntity c = new ReminderEntity();
        c.id = id;
        c.targetType = targetType;
        c.targetId = targetId;
        c.remindAt = remindAt;
        c.status = status;
        c.notificationId = notificationId;
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReminderEntity)) return false;
        ReminderEntity that = (ReminderEntity) o;
        return id == that.id && targetId == that.targetId && remindAt == that.remindAt
                && notificationId == that.notificationId && createdAt == that.createdAt
                && updatedAt == that.updatedAt && targetType == that.targetType && status == that.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, targetType, targetId, remindAt, status, notificationId, createdAt, updatedAt);
    }
}
