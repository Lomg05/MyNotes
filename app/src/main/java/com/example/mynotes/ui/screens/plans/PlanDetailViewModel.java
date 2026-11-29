package com.example.mynotes.ui.screens.plans;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.UiEvent;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.PlanProgress;
import com.example.mynotes.domain.usecase.PlanProgressCalculator;
import com.example.mynotes.domain.usecase.TaskRules;
import com.example.mynotes.domain.model.TaskSort;
import com.example.mynotes.ui.common.BaseViewModel;
import com.example.mynotes.ui.screens.tasks.TaskStatusActions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class PlanDetailViewModel extends BaseViewModel {
    private final long planId;
    private final LiveData<PlanEntity> plan;
    private final LiveData<List<TaskEntity>> tasks;
    private final MediatorLiveData<List<TaskEntity>> sortedTasks = new MediatorLiveData<>();
    private final MediatorLiveData<PlanProgress> progress = new MediatorLiveData<>();
    private final LiveData<List<SubjectEntity>> subjects;
    private final MutableLiveData<UiEvent<Boolean>> close = new MutableLiveData<>();
    private final TaskStatusActions statusActions;

    public PlanDetailViewModel(AppContainer app, long planId) {
        super(app);
        this.planId = planId;
        plan = app.plans.observeById(planId);
        tasks = app.tasks.observeByPlan(planId);
        subjects = app.subjects.observeAll();
        statusActions = new TaskStatusActions(app);
        sortedTasks.addSource(tasks, list -> {
            List<TaskEntity> copy = new ArrayList<>(list == null ? Collections.emptyList() : list);
            copy.sort(TaskRules.comparator(TaskSort.DEADLINE));
            sortedTasks.setValue(copy);
        });
        progress.addSource(tasks, list -> progress.setValue(
                PlanProgressCalculator.of(list == null ? Collections.emptyList() : list)));
    }

    public LiveData<PlanEntity> plan() { return plan; }
    public LiveData<List<TaskEntity>> tasks() { return sortedTasks; }
    public LiveData<PlanProgress> progress() { return progress; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }
    public LiveData<UiEvent<Boolean>> close() { return close; }
    public TaskStatusActions statusActions() { return statusActions; }

    /** Task độc lập (chưa thuộc plan nào) để thêm vào kế hoạch. */
    public void loadUnassigned(Consumer<List<TaskEntity>> onLoaded) {
        runAsync(app.tasks::getUnassigned, onLoaded);
    }

    public void addTasks(List<Long> taskIds) {
        if (taskIds.isEmpty()) return;
        runAsync(() -> app.plans.addTasks(planId, taskIds), result -> message(result.isSuccess()
                ? str(R.string.plan_tasks_added, taskIds.size())
                : str(R.string.error_action_failed)));
    }

    /** Gỡ task khỏi plan (task vẫn còn) – kèm Hoàn tác. */
    public void removeTask(TaskEntity task, Consumer<Runnable> onRemoved) {
        runAsync(() -> app.tasks.setPlan(task.id, null), result -> {
            if (result.isSuccess()) {
                onRemoved.accept(() -> runAsync(() -> app.tasks.setPlan(task.id, planId), r -> {
                    if (!r.isSuccess()) message(str(R.string.error_action_failed));
                }));
            } else {
                message(str(R.string.error_action_failed));
            }
        });
    }

    /** Xóa plan: task được tách ra (planId = null), không bị xóa. */
    public void deletePlan() {
        runAsync(() -> app.plans.delete(planId), result -> {
            if (result.isSuccess()) {
                message(str(R.string.plan_deleted));
                close.setValue(new UiEvent<>(true));
            } else {
                message(str(R.string.error_action_failed));
            }
        });
    }
}
