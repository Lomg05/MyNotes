package com.example.mynotes.ui.screens.plans;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.PlanWithProgress;
import com.example.mynotes.domain.usecase.PlanProgressCalculator;
import com.example.mynotes.ui.common.BaseViewModel;

import java.util.List;

/** Danh sách kế hoạch; tiến độ tính lại mỗi khi task thay đổi (không lưu vào DB). */
public class PlansViewModel extends BaseViewModel {
    private final LiveData<List<PlanEntity>> plans;
    private final LiveData<List<TaskEntity>> tasks;
    private final MediatorLiveData<List<PlanWithProgress>> items = new MediatorLiveData<>();

    public PlansViewModel(AppContainer app) {
        super(app);
        plans = app.plans.observeAll();
        tasks = app.tasks.observeAll();
        items.addSource(plans, x -> recompute());
        items.addSource(tasks, x -> recompute());
    }

    public LiveData<List<PlanWithProgress>> items() {
        return items;
    }

    private void recompute() {
        List<PlanEntity> p = plans.getValue();
        List<TaskEntity> t = tasks.getValue();
        if (p == null || t == null) return;
        items.setValue(PlanProgressCalculator.combine(p, t));
    }
}
