package com.example.mynotes.ui.screens.plans;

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
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.databinding.FragmentPlanDetailBinding;
import com.example.mynotes.domain.model.PlanProgress;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.ui.common.Dialogs;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.SubjectIndex;
import com.example.mynotes.ui.common.ViewModelFactory;
import com.example.mynotes.ui.screens.tasks.StatusChange;
import com.example.mynotes.ui.screens.tasks.TaskAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Mục tiêu, thời gian, thanh tiến độ và danh sách công việc của kế hoạch. */
public class PlanDetailFragment extends Fragment {
    private FragmentPlanDetailBinding binding;
    private PlanDetailViewModel vm;
    private TaskAdapter adapter;
    private long planId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPlanDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        planId = Screens.argLong(this, Screens.ARG_PLAN_ID);
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new PlanDetailViewModel(app, planId)))
                .get(PlanDetailViewModel.class);

        adapter = new TaskAdapter(app.clock, true, new TaskAdapter.Listener() {
            @Override
            public void onOpen(TaskEntity task) {
                Screens.openTask(PlanDetailFragment.this, task.id);
            }

            @Override
            public void onToggleDone(TaskEntity task, boolean done) {
                vm.statusActions().toggleDone(task, done);
            }

            @Override
            public void onRemoveFromPlan(TaskEntity task) {
                vm.removeTask(task, undo -> MessageHost.show(PlanDetailFragment.this,
                        getString(R.string.plan_task_removed, task.title), getString(R.string.action_undo), undo));
            }
        });
        binding.taskList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.taskList.setAdapter(adapter);
        binding.addExistingButton.setOnClickListener(v -> pickExistingTasks());
        binding.createTaskButton.setOnClickListener(v -> Screens.newTaskInPlan(this, planId));

        vm.plan().observe(getViewLifecycleOwner(), this::renderPlan);
        vm.subjects().observe(getViewLifecycleOwner(), list -> adapter.setSubjects(SubjectIndex.of(list)));
        vm.tasks().observe(getViewLifecycleOwner(), tasks -> {
            adapter.submitList(tasks);
            binding.tasksEmpty.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        });
        vm.progress().observe(getViewLifecycleOwner(), this::renderProgress);
        vm.statusActions().changes().observe(getViewLifecycleOwner(), e -> {
            StatusChange change = e.consume();
            if (change == null) return;
            MessageHost.show(this, getString(change.current == TaskStatus.DONE
                            ? R.string.task_marked_done : R.string.task_marked_todo, change.title),
                    getString(R.string.action_undo), () -> vm.statusActions().undo(change));
        });
        vm.statusActions().failures().observe(getViewLifecycleOwner(), e -> {
            if (e.consume() == null) return;
            adapter.refreshTime();
            MessageHost.show(this, getString(R.string.error_action_failed));
        });
        vm.messages().observe(getViewLifecycleOwner(), e -> MessageHost.show(this, e.consume()));
        vm.close().observe(getViewLifecycleOwner(), e -> {
            if (e.consume() != null) Screens.nav(this).popBackStack();
        });

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_plan_detail, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                PlanEntity plan = vm.plan().getValue();
                if (plan == null) return false;
                if (item.getItemId() == R.id.action_edit) {
                    Screens.openPlanEditor(PlanDetailFragment.this, planId);
                    return true;
                }
                if (item.getItemId() == R.id.action_delete) {
                    Dialogs.confirm(requireContext(), R.string.plan_delete_title,
                            getString(R.string.plan_delete_message, plan.name), R.string.action_delete,
                            vm::deletePlan);
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    @Override
    public void onResume() {
        super.onResume();
        adapter.refreshTime();
    }

    private void renderPlan(@Nullable PlanEntity plan) {
        binding.progress.setVisibility(View.GONE);
        if (plan == null) {
            // Plan không tồn tại (id sai hoặc bị xóa từ khôi phục backup). Nếu chính màn này
            // vừa xóa plan thì sự kiện close đã điều hướng, không pop lần nữa.
            if (vm.close().getValue() == null) {
                MessageHost.show(this, getString(R.string.plan_not_found_title));
                Screens.nav(this).popBackStack();
            }
            return;
        }
        binding.content.setVisibility(View.VISIBLE);
        binding.name.setText(plan.name);
        binding.dates.setText(PlanTexts.dates(requireContext(), plan));
        binding.goal.setText(plan.goal.isEmpty() ? getString(R.string.plan_no_goal) : plan.goal);
    }

    private void renderProgress(PlanProgress progress) {
        binding.progressBar.setProgressCompat(progress.percent, true);
        binding.progressText.setText(PlanTexts.progress(requireContext(), progress));
        binding.progressText.setContentDescription(getString(R.string.plan_progress_cd, progress.percent)
                + ", " + PlanTexts.progress(requireContext(), progress));
    }

    private void pickExistingTasks() {
        vm.loadUnassigned(tasks -> {
            if (!isAdded()) return;
            if (tasks.isEmpty()) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.plan_pick_tasks_title)
                        .setMessage(R.string.plan_pick_tasks_empty)
                        .setPositiveButton(R.string.plan_create_task, (d, w) -> Screens.newTaskInPlan(this, planId))
                        .setNegativeButton(R.string.action_cancel, null)
                        .show();
                return;
            }
            String[] labels = new String[tasks.size()];
            boolean[] checked = new boolean[tasks.size()];
            for (int i = 0; i < tasks.size(); i++) labels[i] = tasks.get(i).title;
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.plan_pick_tasks_title)
                    .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                    .setPositiveButton(R.string.action_add, (d, w) -> {
                        List<Long> ids = new ArrayList<>();
                        for (int i = 0; i < tasks.size(); i++) if (checked[i]) ids.add(tasks.get(i).id);
                        vm.addTasks(ids);
                    })
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
