package com.example.mynotes.ui.screens.tasks;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.databinding.FragmentTasksBinding;
import com.example.mynotes.domain.model.TaskFilter;
import com.example.mynotes.domain.model.TaskSort;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Forms;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.SubjectIndex;
import com.example.mynotes.ui.common.ViewModelFactory;

public class TasksFragment extends Fragment {
    /** Fragment result từ Trang chủ để mở danh sách với bộ lọc cụ thể (ví dụ Quá hạn). */
    public static final String RESULT_FILTER = "tasks_filter";
    public static final String KEY_FILTER = "filter";

    private FragmentTasksBinding binding;
    private TasksViewModel vm;
    private TaskAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTasksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new TasksViewModel(app)))
                .get(TasksViewModel.class);

        adapter = new TaskAdapter(app.clock, false, new TaskAdapter.Listener() {
            @Override
            public void onOpen(TaskEntity task) {
                Screens.openTask(TasksFragment.this, task.id);
            }

            @Override
            public void onToggleDone(TaskEntity task, boolean done) {
                vm.statusActions().toggleDone(task, done);
            }
        });
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        Forms.onTextChanged(binding.searchInput, vm::setQuery);
        binding.filterGroup.setOnCheckedStateChangeListener((group, ids) -> {
            if (!ids.isEmpty()) vm.setFilter(filterFor(ids.get(0)));
        });
        binding.fabAdd.setOnClickListener(v -> Screens.openTask(this, 0L));

        getParentFragmentManager().setFragmentResultListener(RESULT_FILTER, getViewLifecycleOwner(),
                (key, bundle) -> {
                    String name = bundle.getString(KEY_FILTER);
                    if (name != null) vm.setFilter(TaskFilter.valueOf(name));
                });

        vm.subjects().observe(getViewLifecycleOwner(), list -> adapter.setSubjects(SubjectIndex.of(list)));
        vm.state().observe(getViewLifecycleOwner(), this::render);
        vm.statusActions().changes().observe(getViewLifecycleOwner(), e -> {
            StatusChange change = e.consume();
            if (change == null) return;
            String text = getString(change.current == TaskStatus.DONE
                    ? R.string.task_marked_done : R.string.task_marked_todo, change.title);
            MessageHost.show(this, text, getString(R.string.action_undo),
                    () -> vm.statusActions().undo(change));
        });
        vm.statusActions().failures().observe(getViewLifecycleOwner(), e -> {
            if (e.consume() == null) return;
            adapter.refreshTime();
            MessageHost.show(this, getString(R.string.error_action_failed));
        });

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_tasks, menu);
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                TasksViewModel.State s = vm.state().getValue();
                TaskSort sort = s == null ? TaskSort.DEADLINE : s.sort;
                menu.findItem(sort == TaskSort.PRIORITY ? R.id.sort_priority : R.id.sort_deadline).setChecked(true);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() == R.id.sort_deadline) {
                    vm.setSort(TaskSort.DEADLINE);
                    return true;
                }
                if (item.getItemId() == R.id.sort_priority) {
                    vm.setSort(TaskSort.PRIORITY);
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    @Override
    public void onResume() {
        super.onResume();
        vm.refresh();
        adapter.refreshTime();
    }

    private void render(@Nullable TasksViewModel.State state) {
        binding.progress.setVisibility(state == null ? View.VISIBLE : View.GONE);
        if (state == null) return;
        int chipId = chipFor(state.filter);
        if (binding.filterGroup.getCheckedChipId() != chipId) binding.filterGroup.check(chipId);
        adapter.submitList(state.items);
        if (!state.items.isEmpty()) {
            EmptyStates.hide(binding.empty);
        } else if (!state.hasAnyTasks) {
            EmptyStates.show(binding.empty, R.drawable.ic_task_24, R.string.tasks_empty_title,
                    R.string.tasks_empty_message, R.string.tasks_empty_action, () -> Screens.openTask(this, 0L));
        } else {
            EmptyStates.show(binding.empty, R.drawable.ic_search_24, R.string.tasks_no_results_title,
                    R.string.tasks_no_results_message, 0, null);
        }
        requireActivity().invalidateMenu();
    }

    private static TaskFilter filterFor(int chipId) {
        if (chipId == R.id.filter_today) return TaskFilter.TODAY;
        if (chipId == R.id.filter_upcoming) return TaskFilter.UPCOMING;
        if (chipId == R.id.filter_overdue) return TaskFilter.OVERDUE;
        if (chipId == R.id.filter_completed) return TaskFilter.COMPLETED;
        return TaskFilter.ALL;
    }

    private static int chipFor(TaskFilter filter) {
        switch (filter) {
            case TODAY:
                return R.id.filter_today;
            case UPCOMING:
                return R.id.filter_upcoming;
            case OVERDUE:
                return R.id.filter_overdue;
            case COMPLETED:
                return R.id.filter_completed;
            case ALL:
            default:
                return R.id.filter_all;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
