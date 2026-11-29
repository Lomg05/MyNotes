package com.example.mynotes.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskDraft;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;

import java.time.Clock;
import java.util.List;

public class TaskRepository {
    private final AppDatabase db;
    private final Clock clock;
    private final ReminderRepository reminders;

    public TaskRepository(AppDatabase db, Clock clock, ReminderRepository reminders) {
        this.db = db;
        this.clock = clock;
        this.reminders = reminders;
    }

    public LiveData<List<TaskEntity>> observeAll() {
        return db.taskDao().observeAll();
    }

    public LiveData<List<TaskEntity>> observeByPlan(long planId) {
        return db.taskDao().observeByPlan(planId);
    }

    @Nullable
    public TaskEntity getById(long id) {
        return db.taskDao().getById(id);
    }

    public List<TaskEntity> getUnassigned() {
        return db.taskDao().getUnassigned();
    }

    /**
     * createTask / updateTask kèm nhắc nhở. Hạn chót trong quá khứ được phép (task sẽ hiện quá hạn).
     * Nhắc nhở chỉ được đặt khi có hạn chót và thời điểm nhắc ở tương lai.
     */
    public OperationResult<TaskEntity> save(TaskDraft draft, ReminderOffset reminderOffset) {
        final ValidationResult validation = Validators.validateTitle(draft.title);
        final long now = clock.millis();
        final Long remindAt = reminderOffset.remindAt(draft.dueAt);
        if (reminderOffset.isEnabled() && draft.dueAt == null) {
            validation.add(ValidationResult.FIELD_REMINDER, ValidationError.REMINDER_NEEDS_TIME);
        }
        final OperationResult<TaskEntity> saved;
        try {
            saved = db.runInTransaction(() -> {
                if (draft.subjectId != null && db.subjectDao().getById(draft.subjectId) == null) {
                    validation.add(ValidationResult.FIELD_SUBJECT, ValidationError.SUBJECT_NOT_FOUND);
                }
                if (draft.planId != null && db.planDao().getById(draft.planId) == null) {
                    validation.add(ValidationResult.FIELD_PLAN, ValidationError.PLAN_NOT_FOUND);
                }
                if (remindAt != null && remindAt <= now && draft.status != TaskStatus.DONE) {
                    Long current = draft.id == 0 ? null
                            : reminders.currentRemindAt(ReminderTargetType.TASK, draft.id);
                    if (!remindAt.equals(current)) {
                        validation.add(ValidationResult.FIELD_REMINDER, ValidationError.REMINDER_IN_PAST);
                    }
                }
                if (!validation.isValid()) {
                    return OperationResult.<TaskEntity>invalid(validation);
                }
                TaskEntity task;
                if (draft.id == 0) {
                    task = new TaskEntity();
                    task.createdAt = now;
                } else {
                    task = db.taskDao().getById(draft.id);
                    if (task == null) {
                        return OperationResult.<TaskEntity>invalid(ValidationResult.FIELD_GENERAL,
                                ValidationError.NOT_FOUND);
                    }
                }
                task.title = Validators.clean(draft.title);
                task.description = draft.description == null ? "" : draft.description.trim();
                task.dueAt = draft.dueAt;
                task.priority = draft.priority;
                task.status = draft.status;
                task.subjectId = draft.subjectId;
                task.planId = draft.planId;
                task.updatedAt = now;
                if (draft.id == 0) {
                    task.id = db.taskDao().insert(task);
                } else {
                    db.taskDao().update(task);
                }
                return OperationResult.success(task);
            });
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
        if (!saved.isSuccess() || saved.getValue() == null) {
            return saved;
        }
        TaskEntity task = saved.getValue();
        ReminderOutcome outcome;
        try {
            if (task.status == TaskStatus.DONE) {
                reminders.cancelForTarget(ReminderTargetType.TASK, task.id);
                outcome = ReminderOutcome.NONE;
            } else {
                outcome = reminders.replaceForTarget(ReminderTargetType.TASK, task.id, remindAt);
            }
        } catch (RuntimeException e) {
            outcome = ReminderOutcome.FAILED;
        }
        return OperationResult.success(task, outcome);
    }

    /**
     * setTaskStatus. Trả về trạng thái trước đó (để hoàn tác). DONE → hủy nhắc nhở;
     * mở lại task → khôi phục nhắc nhở nếu còn ở tương lai. Tiến độ Plan tự cập nhật vì là dữ liệu dẫn xuất.
     */
    public OperationResult<TaskStatus> setStatus(long id, TaskStatus status) {
        TaskStatus previous;
        try {
            TaskEntity task = db.taskDao().getById(id);
            if (task == null) {
                return OperationResult.invalid(ValidationResult.FIELD_GENERAL, ValidationError.NOT_FOUND);
            }
            previous = task.status;
            if (previous == status) {
                return OperationResult.success(previous);
            }
            db.taskDao().updateStatus(id, status, clock.millis());
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
        try {
            if (status == TaskStatus.DONE) {
                reminders.cancelForTarget(ReminderTargetType.TASK, id);
            } else if (previous == TaskStatus.DONE) {
                reminders.restoreForTarget(ReminderTargetType.TASK, id);
            }
        } catch (RuntimeException ignored) {
            // Trạng thái task đã lưu; lỗi nhắc nhở không làm hỏng thao tác chính.
        }
        return OperationResult.success(previous);
    }

    /** Gắn task vào plan (planId) hoặc gỡ khỏi plan (null). */
    public OperationResult<Void> setPlan(long taskId, @Nullable Long planId) {
        try {
            if (planId != null && db.planDao().getById(planId) == null) {
                return OperationResult.invalid(ValidationResult.FIELD_PLAN, ValidationError.PLAN_NOT_FOUND);
            }
            if (db.taskDao().setPlan(taskId, planId, clock.millis()) == 0) {
                return OperationResult.invalid(ValidationResult.FIELD_GENERAL, ValidationError.NOT_FOUND);
            }
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    /** Xóa task: hủy báo thức, xóa reminder và task trong một transaction. */
    public OperationResult<Void> delete(long id) {
        try {
            reminders.cancelForTarget(ReminderTargetType.TASK, id);
            db.runInTransaction(() -> {
                db.reminderDao().deleteForTarget(ReminderTargetType.TASK, id);
                db.taskDao().deleteById(id);
            });
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
        return OperationResult.success(null);
    }
}
