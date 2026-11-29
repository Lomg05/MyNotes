package com.example.mynotes.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.domain.model.PlanDraft;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;

import java.time.Clock;
import java.util.List;

public class PlanRepository {
    private final AppDatabase db;
    private final Clock clock;

    public PlanRepository(AppDatabase db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public LiveData<List<PlanEntity>> observeAll() {
        return db.planDao().observeAll();
    }

    public LiveData<PlanEntity> observeById(long id) {
        return db.planDao().observeById(id);
    }

    @Nullable
    public PlanEntity getById(long id) {
        return db.planDao().getById(id);
    }

    public OperationResult<PlanEntity> save(PlanDraft draft) {
        ValidationResult validation = Validators.validatePlan(draft.name, draft.startDate, draft.endDate);
        if (!validation.isValid()) {
            return OperationResult.invalid(validation);
        }
        try {
            return db.runInTransaction(() -> {
                long now = clock.millis();
                PlanEntity plan;
                if (draft.id == 0) {
                    plan = new PlanEntity();
                    plan.createdAt = now;
                } else {
                    plan = db.planDao().getById(draft.id);
                    if (plan == null) {
                        return OperationResult.<PlanEntity>invalid(ValidationResult.FIELD_GENERAL,
                                ValidationError.NOT_FOUND);
                    }
                }
                plan.name = Validators.clean(draft.name);
                plan.goal = draft.goal == null ? "" : draft.goal.trim();
                plan.startDate = draft.startDate;
                plan.endDate = draft.endDate;
                plan.updatedAt = now;
                if (draft.id == 0) {
                    plan.id = db.planDao().insert(plan);
                } else {
                    db.planDao().update(plan);
                }
                return OperationResult.success(plan);
            });
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    /** Gắn nhiều task vào plan. Mỗi task chỉ thuộc tối đa một plan nên plan cũ (nếu có) bị thay. */
    public OperationResult<Void> addTasks(long planId, List<Long> taskIds) {
        try {
            if (db.planDao().getById(planId) == null) {
                return OperationResult.invalid(ValidationResult.FIELD_PLAN, ValidationError.PLAN_NOT_FOUND);
            }
            long now = clock.millis();
            db.runInTransaction(() -> {
                for (Long taskId : taskIds) {
                    db.taskDao().setPlan(taskId, planId, now);
                }
            });
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }

    /** Xóa plan: task không bị xóa mà được tách ra (planId = null). */
    public OperationResult<Void> delete(long id) {
        try {
            long now = clock.millis();
            db.runInTransaction(() -> {
                db.taskDao().detachPlan(id, now);
                db.planDao().deleteById(id);
            });
            return OperationResult.success(null);
        } catch (RuntimeException e) {
            return OperationResult.error(e);
        }
    }
}
