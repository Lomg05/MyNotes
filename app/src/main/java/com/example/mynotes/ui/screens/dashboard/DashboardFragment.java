package com.example.mynotes.ui.screens.dashboard;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.databinding.FragmentDashboardBinding;
import com.example.mynotes.databinding.ItemDashboardRowBinding;
import com.example.mynotes.databinding.ViewDashboardSectionBinding;
import com.example.mynotes.domain.model.DashboardSummary;
import com.example.mynotes.domain.model.PlanWithProgress;
import com.example.mynotes.domain.model.TaskFilter;
import com.example.mynotes.ui.MainActivity;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.SubjectIndex;
import com.example.mynotes.ui.common.ViewModelFactory;
import com.example.mynotes.ui.screens.tasks.TasksFragment;

import java.time.LocalDate;
import java.util.List;

public class DashboardFragment extends Fragment {
    private FragmentDashboardBinding binding;
    private DashboardViewModel vm;
    private AppContainer app;
    private SubjectIndex subjects = SubjectIndex.EMPTY;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new DashboardViewModel(app)))
                .get(DashboardViewModel.class);

        binding.actionNewNote.setOnClickListener(v -> Screens.openNote(this, 0L));
        binding.actionNewTask.setOnClickListener(v -> Screens.openTask(this, 0L));
        binding.actionNewEvent.setOnClickListener(v -> Screens.openEvent(this, 0L));
        binding.actionNewPlan.setOnClickListener(v -> Screens.openPlanEditor(this, 0L));

        setupSection(binding.sectionToday, R.string.dash_today_title, R.string.dash_add_task,
                () -> Screens.openTask(this, 0L));
        setupSection(binding.sectionOverdue, R.string.dash_overdue_title, 0, null);
        setupSection(binding.sectionEvents, R.string.dash_events_title, R.string.dash_add_event,
                () -> Screens.openEvent(this, 0L));
        setupSection(binding.sectionPlans, R.string.dash_plans_title, R.string.dash_add_plan,
                () -> Screens.openPlanEditor(this, 0L));
        setupSection(binding.sectionNotes, R.string.dash_notes_title, R.string.dash_add_note,
                () -> Screens.openNote(this, 0L));

        vm.subjects().observe(getViewLifecycleOwner(), list -> {
            subjects = SubjectIndex.of(list);
            DashboardSummary s = vm.summary().getValue();
            if (s != null) render(s);
        });
        vm.summary().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.todayDate.setText(Formatters.fullDate(requireContext(), LocalDate.now(app.clock)));
        vm.refresh();
    }

    private void setupSection(ViewDashboardSectionBinding s, @StringRes int title, @StringRes int action,
                              @Nullable Runnable onAction) {
        s.sectionTitle.setText(title);
        if (onAction != null) {
            s.sectionAction.setText(action);
            s.sectionAction.setOnClickListener(v -> onAction.run());
        }
    }

    private void render(@Nullable DashboardSummary summary) {
        binding.progress.setVisibility(summary == null ? View.VISIBLE : View.GONE);
        if (summary == null) return;
        Context c = requireContext();

        renderTasks(binding.sectionToday, summary.todayTasks, summary.todayCount, R.string.dash_today_empty,
                TaskFilter.TODAY, true);
        renderTasks(binding.sectionOverdue, summary.overdueTasks, summary.overdueCount, R.string.dash_overdue_empty,
                TaskFilter.OVERDUE, false);

        ViewDashboardSectionBinding events = binding.sectionEvents;
        events.sectionItems.removeAllViews();
        for (EventEntity e : summary.upcomingEvents) {
            ItemDashboardRowBinding row = addRow(events, e.title, Formatters.eventRange(e, app.clock.getZone()));
            row.accent.setVisibility(View.VISIBLE);
            row.accent.setBackgroundColor(e.color);
            row.getRoot().setOnClickListener(v -> Screens.openEvent(this, e.id));
        }
        setEmpty(events, summary.upcomingEvents.isEmpty(), R.string.dash_events_empty);
        setMore(events, !summary.upcomingEvents.isEmpty(), getString(R.string.action_see_all),
                () -> selectTab(R.id.calendarFragment));

        ViewDashboardSectionBinding plans = binding.sectionPlans;
        plans.sectionItems.removeAllViews();
        for (PlanWithProgress p : summary.activePlans) {
            ItemDashboardRowBinding row = addRow(plans, p.plan.name,
                    getString(R.string.plan_progress, p.progress.done, p.progress.total, p.progress.percent));
            row.rowProgress.setVisibility(View.VISIBLE);
            row.rowProgress.setProgressCompat(p.progress.percent, false);
            row.getRoot().setOnClickListener(v -> Screens.openPlanDetail(this, p.plan.id));
        }
        setEmpty(plans, summary.activePlans.isEmpty(), R.string.dash_plans_empty);
        setMore(plans, !summary.activePlans.isEmpty(), getString(R.string.action_see_all),
                () -> selectTab(R.id.plansFragment));

        ViewDashboardSectionBinding notes = binding.sectionNotes;
        notes.sectionItems.removeAllViews();
        for (NoteEntity n : summary.recentNotes) {
            SubjectEntity subject = subjects.get(n.subjectId);
            String updated = getString(R.string.note_updated, Formatters.due(c, n.updatedAt, app.clock));
            ItemDashboardRowBinding row = addRow(notes, n.title,
                    subject == null ? updated : subject.name + " · " + updated);
            row.getRoot().setOnClickListener(v -> Screens.openNote(this, n.id));
        }
        setEmpty(notes, summary.recentNotes.isEmpty(), R.string.dash_notes_empty);
        setMore(notes, !summary.recentNotes.isEmpty(), getString(R.string.action_see_all),
                () -> selectTab(R.id.notesFragment));
    }

    private void renderTasks(ViewDashboardSectionBinding section, List<TaskEntity> tasks, int total,
                             @StringRes int emptyText, TaskFilter filter, boolean showAction) {
        Context c = requireContext();
        section.sectionItems.removeAllViews();
        for (TaskEntity t : tasks) {
            SubjectEntity subject = subjects.get(t.subjectId);
            String due = t.dueAt == null ? getString(R.string.task_no_due) : Formatters.due(c, t.dueAt, app.clock);
            ItemDashboardRowBinding row = addRow(section, t.title, subject == null ? due : due + " · " + subject.name);
            if (filter == TaskFilter.OVERDUE) {
                row.rowSubtitle.setTextColor(ContextCompat.getColor(c, R.color.md_error));
            }
            row.getRoot().setOnClickListener(v -> Screens.openTask(this, t.id));
        }
        setEmpty(section, tasks.isEmpty(), emptyText);
        section.sectionAction.setVisibility(showAction ? View.VISIBLE : View.GONE);
        setMore(section, total > 0, getString(R.string.action_see_all_count, total), () -> openTasks(filter));
    }

    private ItemDashboardRowBinding addRow(ViewDashboardSectionBinding section, String title, String subtitle) {
        ItemDashboardRowBinding row = ItemDashboardRowBinding.inflate(getLayoutInflater(), section.sectionItems, false);
        row.rowTitle.setText(title);
        row.rowSubtitle.setText(subtitle);
        section.sectionItems.addView(row.getRoot());
        return row;
    }

    private void setEmpty(ViewDashboardSectionBinding section, boolean empty, @StringRes int text) {
        section.sectionEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        section.sectionEmpty.setText(text);
        if (section != binding.sectionToday && section != binding.sectionOverdue) {
            section.sectionAction.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
    }

    private void setMore(ViewDashboardSectionBinding section, boolean visible, String text, Runnable action) {
        section.sectionMore.setVisibility(visible ? View.VISIBLE : View.GONE);
        section.sectionMore.setText(text);
        section.sectionMore.setOnClickListener(v -> action.run());
    }

    private void openTasks(TaskFilter filter) {
        Bundle result = new Bundle();
        result.putString(TasksFragment.KEY_FILTER, filter.name());
        getParentFragmentManager().setFragmentResult(TasksFragment.RESULT_FILTER, result);
        selectTab(R.id.tasksFragment);
    }

    private void selectTab(int destination) {
        if (requireActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).selectTab(destination);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
