package com.example.mynotes.data.repository;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.dao.ReminderDao;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;
import com.example.mynotes.notification.ReminderScheduler;

import java.time.Clock;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Quản lý vòng đời nhắc nhở: đặt, hủy, đặt lại sau khi khởi động máy/khôi phục.
 * Mọi phương thức chạy đồng bộ – gọi từ luồng nền.
 */
public class ReminderRepository {
    /** Nhắc nhở bị lỡ khi máy tắt sẽ được hiện sau khoảng này. */
    static final long MISSED_REMINDER_DELAY_MS = 5_000L;

    private final AppDatabase db;
    private final ReminderDao dao;
    private final Clock clock;
    private final ReminderScheduler scheduler;
    private final BooleanSupplier canPostNotifications;
    private final BooleanSupplier remindersEnabled;

    public ReminderRepository(AppDatabase db, Clock clock, ReminderScheduler scheduler,
                              BooleanSupplier canPostNotifications, BooleanSupplier remindersEnabled) {
        this.db = db;
        this.dao = db.reminderDao();
        this.clock = clock;
        this.scheduler = scheduler;
        this.canPostNotifications = canPostNotifications;
        this.remindersEnabled = remindersEnabled;
    }

    public static int notificationIdFor(long reminderId) {
        return (int) (1000 + (reminderId % 1_000_000_000L));
    }

    public boolean targetExists(ReminderTargetType type, long targetId) {
        if (type == ReminderTargetType.TASK) {
            return db.taskDao().getById(targetId) != null;
        }
        return db.eventDao().getById(targetId) != null;
    }

    public ValidationResult validate(ReminderTargetType type, long targetId, @Nullable Long remindAt) {
        return Validators.validateReminder(targetExists(type, targetId), remindAt, clock.millis());
    }

    @Nullable
    public ReminderEntity getById(long id) {
        return dao.getById(id);
    }

    @Nullable
    public ReminderEntity latestForTarget(ReminderTargetType type, long targetId) {
        List<ReminderEntity> list = dao.getForTarget(type, targetId);
        return list.isEmpty() ? null : list.get(0);
    }

    /** Thời điểm của nhắc nhở hiện hành (đang chờ hoặc đã gửi), null nếu không có. */
    @Nullable
    public Long currentRemindAt(ReminderTargetType type, long targetId) {
        ReminderEntity latest = latestForTarget(type, targetId);
        if (latest != null && (latest.status == ReminderState.SCHEDULED || latest.status == ReminderState.SENT)) {
            return latest.remindAt;
        }
        return null;
    }

    /**
     * Thay nhắc nhở của target bằng nhắc nhở mới ở {@code remindAt} (null = bỏ nhắc).
     * Nếu thời điểm không đổi thì giữ nguyên.
     */
    public ReminderOutcome replaceForTarget(ReminderTargetType type, long targetId, @Nullable Long remindAt) {
        Long current = currentRemindAt(type, targetId);
        if (remindAt != null && remindAt.equals(current)) {
            return ReminderOutcome.UNCHANGED;
        }
        cancelForTarget(type, targetId);
        if (remindAt == null) {
            return ReminderOutcome.NONE;
        }
        if (!remindersEnabled.getAsBoolean()) {
            return ReminderOutcome.DISABLED;
        }
        if (!validate(type, targetId, remindAt).isValid()) {
            return ReminderOutcome.FAILED;
        }
        long now = clock.millis();
        ReminderEntity reminder = new ReminderEntity();
        reminder.targetType = type;
        reminder.targetId = targetId;
        reminder.remindAt = remindAt;
        reminder.status = ReminderState.SCHEDULED;
        reminder.createdAt = now;
        reminder.updatedAt = now;
        reminder.id = dao.insert(reminder);
        reminder.notificationId = notificationIdFor(reminder.id);
        dao.update(reminder);

        if (!canPostNotifications.getAsBoolean()) {
            dao.updateStatus(reminder.id, ReminderState.FAILED, now);
            return ReminderOutcome.NO_PERMISSION;
        }
        return schedule(reminder, remindAt);
    }

    /** Hủy các nhắc nhở đang chờ của target (giữ lịch sử với trạng thái CANCELLED). */
    public void cancelForTarget(ReminderTargetType type, long targetId) {
        long now = clock.millis();
        for (ReminderEntity reminder : dao.getForTarget(type, targetId)) {
            if (reminder.status == ReminderState.SCHEDULED) {
                scheduler.cancel(reminder);
                dao.updateStatus(reminder.id, ReminderState.CANCELLED, now);
            }
        }
    }

    /** Dùng khi xóa target: hủy báo thức và xóa bản ghi. */
    public void deleteForTarget(ReminderTargetType type, long targetId) {
        cancelForTarget(type, targetId);
        dao.deleteForTarget(type, targetId);
    }

    /** Khi task được mở lại (bỏ DONE): khôi phục nhắc nhở bị hủy nếu thời điểm vẫn ở tương lai. */
    public ReminderOutcome restoreForTarget(ReminderTargetType type, long targetId) {
        ReminderEntity latest = latestForTarget(type, targetId);
        if (latest != null && latest.status == ReminderState.CANCELLED && latest.remindAt > clock.millis()) {
            return replaceForTarget(type, targetId, latest.remindAt);
        }
        return ReminderOutcome.NONE;
    }

    public void markStatus(long reminderId, ReminderState status) {
        dao.updateStatus(reminderId, status, clock.millis());
    }

    /**
     * Đặt lại toàn bộ báo thức đang chờ (sau khi khởi động máy, cập nhật app, khôi phục backup).
     *
     * @param dropPast true: hủy nhắc nhở đã quá giờ; false: hiện ngay nhắc nhở bị lỡ.
     * @return số nhắc nhở đã đặt lại.
     */
    public int rescheduleAll(boolean dropPast) {
        long now = clock.millis();
        int count = 0;
        for (ReminderEntity reminder : dao.getByStatus(ReminderState.SCHEDULED)) {
            if (!isTargetActive(reminder)) {
                dao.updateStatus(reminder.id, ReminderState.CANCELLED, now);
                continue;
            }
            if (reminder.remindAt <= now) {
                if (dropPast) {
                    dao.updateStatus(reminder.id, ReminderState.CANCELLED, now);
                    continue;
                }
                schedule(reminder, now + MISSED_REMINDER_DELAY_MS);
            } else {
                schedule(reminder, reminder.remindAt);
            }
            count++;
        }
        return count;
    }

    private boolean isTargetActive(ReminderEntity reminder) {
        if (reminder.targetType == ReminderTargetType.TASK) {
            TaskEntity task = db.taskDao().getById(reminder.targetId);
            return task != null && task.status != TaskStatus.DONE;
        }
        return db.eventDao().getById(reminder.targetId) != null;
    }

    private ReminderOutcome schedule(ReminderEntity reminder, long triggerAt) {
        ReminderScheduler.Result result;
        try {
            result = scheduler.schedule(reminder, triggerAt);
        } catch (RuntimeException e) {
            result = ReminderScheduler.Result.FAILED;
        }
        if (result == ReminderScheduler.Result.FAILED) {
            dao.updateStatus(reminder.id, ReminderState.FAILED, clock.millis());
            return ReminderOutcome.FAILED;
        }
        return result == ReminderScheduler.Result.EXACT ? ReminderOutcome.EXACT : ReminderOutcome.INEXACT;
    }
}
