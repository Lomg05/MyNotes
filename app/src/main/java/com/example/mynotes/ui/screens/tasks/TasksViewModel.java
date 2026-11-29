package com.example.mynotes.ui.screens.tasks;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.TaskFilter;
import com.example.mynotes.domain.model.TaskSort;
import com.example.mynotes.domain.usecase.TaskRules;
import com.example.mynotes.ui.common.BaseViewModel;

import java.util.List;

public class TasksViewModel extends BaseViewModel {

    public static final class State {
        public final List<TaskEntity> items;
        public final boolean hasAnyTasks;
        public final TaskFilter filter;
        public final TaskSort sort;
        public final boolean hasQuery;

        State(List<TaskEntity> items, boolean hasAnyTasks, TaskFilter filter, TaskSort sort, boolean hasQuery) {
            this.items = items;
            this.hasAnyTasks = hasAnyTasks;
            this.filter = filter;
            this.sort = sort;
            this.hasQuery = hasQuery;
        }
    }

    private final LiveData<List<TaskEntity>> tasks;
    private final LiveData<List<SubjectEntity>> subjects;
    private final MutableLiveData<TaskFilter> filter = new MutableLiveData<>(TaskFilter.ALL);
    private final MutableLiveData<TaskSort> sort = new MutableLiveData<>(TaskSort.DEADLINE);
    private final MutableLiveData<String> query = new MutableLiveData<>("");
    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private final TaskStatusActions statusActions;

    public TasksViewModel(AppContainer app) {
        super(app);
        tasks = app.tasks.observeAll();
        subjects = app.subjects.observeAll();
        statusActions = new TaskStatusActions(app);
        state.addSource(tasks, x -> recompute());
        state.addSource(filter, x -> recompute());
        state.addSource(sort, x -> recompute());
        state.addSource(query, x -> recompute());
    }

    public LiveData<State> state() { return state; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }
    public TaskStatusActions statusActions() { return statusActions; }

    /** Tính lại theo giờ hiện tại (Hôm nay/Quá hạn thay đổi theo thời gian). */
    public void refresh() {
        recompute();
    }

    private void recompute() {
        List<TaskEntity> all = tasks.getValue();
        if (all == null) return;
        TaskFilter f = filter.getValue() == null ? TaskFilter.ALL : filter.getValue();
        TaskSort s = sort.getValue() == null ? TaskSort.DEADLINE : sort.getValue();
        String q = query.getValue() == null ? "" : query.getValue();
        state.setValue(new State(TaskRules.apply(all, f, s, q, app.clock), !all.isEmpty(), f, s,
                !q.trim().isEmpty()));
    }

    public void setFilter(TaskFilter value) {
        if (value != filter.getValue()) filter.setValue(value);
    }

    public void setSort(TaskSort value) {
        if (value != sort.getValue()) sort.setValue(value);
    }

    public void setQuery(String value) {
        if (!value.equals(query.getValue())) query.setValue(value);
    }
}
