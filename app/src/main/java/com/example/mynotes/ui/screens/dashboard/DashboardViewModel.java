package com.example.mynotes.ui.screens.dashboard;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.DashboardSummary;
import com.example.mynotes.domain.usecase.DashboardAggregator;
import com.example.mynotes.ui.common.BaseViewModel;

import java.util.List;

/** Tổng hợp Trang chủ; tự cập nhật khi Note/Task/Event/Plan thay đổi. */
public class DashboardViewModel extends BaseViewModel {
    static final int SECTION_LIMIT = 5;

    private final LiveData<List<NoteEntity>> notes;
    private final LiveData<List<TaskEntity>> tasks;
    private final LiveData<List<EventEntity>> events;
    private final LiveData<List<PlanEntity>> plans;
    private final LiveData<List<SubjectEntity>> subjects;
    private final MediatorLiveData<DashboardSummary> summary = new MediatorLiveData<>();

    public DashboardViewModel(AppContainer app) {
        super(app);
        notes = app.notes.observeAll();
        tasks = app.tasks.observeAll();
        events = app.events.observeAll();
        plans = app.plans.observeAll();
        subjects = app.subjects.observeAll();
        summary.addSource(notes, x -> recompute());
        summary.addSource(tasks, x -> recompute());
        summary.addSource(events, x -> recompute());
        summary.addSource(plans, x -> recompute());
    }

    public LiveData<DashboardSummary> summary() { return summary; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }

    public void refresh() {
        recompute();
    }

    private void recompute() {
        if (notes.getValue() == null || tasks.getValue() == null
                || events.getValue() == null || plans.getValue() == null) {
            return;
        }
        summary.setValue(DashboardAggregator.build(notes.getValue(), tasks.getValue(), events.getValue(),
                plans.getValue(), app.clock, SECTION_LIMIT));
    }
}
