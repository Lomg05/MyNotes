package com.example.mynotes.ui.screens.plans;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.databinding.FragmentPlanEditorBinding;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.DateTimePickers;
import com.example.mynotes.ui.common.EditorState;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Forms;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.UnsavedChangesGuard;
import com.example.mynotes.ui.common.ViewModelFactory;

import java.time.LocalDate;

public class PlanEditorFragment extends Fragment {
    private FragmentPlanEditorBinding binding;
    private PlanEditorViewModel vm;
    private AppContainer app;
    private boolean populated;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPlanEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = AppContainer.from(requireContext());
        long planId = Screens.argLong(this, Screens.ARG_PLAN_ID);
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new PlanEditorViewModel(app, planId)))
                .get(PlanEditorViewModel.class);
        Screens.setTitle(this, planId == 0 ? R.string.title_plan_new : R.string.title_plan_edit);
        UnsavedChangesGuard.install(this, vm::isDirty);
        DateTimePickers.dismissStale(this);

        Forms.onTextChanged(binding.nameInput, vm::setName);
        Forms.onTextChanged(binding.goalInput, vm::setGoal);
        binding.startInput.setOnClickListener(v -> pickDate(true));
        binding.endInput.setOnClickListener(v -> pickDate(false));
        binding.startLayout.setEndIconOnClickListener(v -> {
            vm.setStartDate(null);
            renderDates();
        });
        binding.endLayout.setEndIconOnClickListener(v -> {
            vm.setEndDate(null);
            renderDates();
        });
        binding.saveButton.setOnClickListener(v -> vm.save());

        vm.state().observe(getViewLifecycleOwner(), this::renderState);
        vm.errors().observe(getViewLifecycleOwner(), errors -> {
            Forms.setError(binding.nameLayout, errors.get(ValidationResult.FIELD_NAME));
            Forms.setError(binding.endLayout, errors.get(ValidationResult.FIELD_END));
        });
        vm.saving().observe(getViewLifecycleOwner(), saving -> {
            binding.saveButton.setEnabled(!saving);
            binding.saveButton.setText(saving ? R.string.action_saving : R.string.action_save);
        });
        vm.messages().observe(getViewLifecycleOwner(), e -> MessageHost.show(this, e.consume()));
        vm.saved().observe(getViewLifecycleOwner(), e -> {
            PlanEntity plan = e.consume();
            if (plan == null) return;
            NavController nav = Screens.nav(this);
            if (planId == 0) {
                // Kế hoạch mới: mở thẳng màn chi tiết để thêm công việc.
                Bundle args = new Bundle();
                args.putLong(Screens.ARG_PLAN_ID, plan.id);
                nav.navigate(R.id.planDetailFragment, args, new NavOptions.Builder()
                        .setPopUpTo(R.id.planEditorFragment, true).build());
            } else {
                nav.popBackStack();
            }
        });
    }

    private void renderState(EditorState state) {
        binding.progress.setVisibility(state == EditorState.LOADING ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(state == EditorState.READY ? View.VISIBLE : View.INVISIBLE);
        if (state == EditorState.NOT_FOUND) {
            EmptyStates.show(binding.notFound, R.drawable.ic_plan_24, R.string.plan_not_found_title,
                    R.string.plan_not_found_message, R.string.action_back, () -> Screens.nav(this).popBackStack());
        } else {
            EmptyStates.hide(binding.notFound);
        }
        if (state == EditorState.READY && !populated) {
            populated = true;
            Forms.setText(binding.nameInput, vm.draft().name);
            Forms.setText(binding.goalInput, vm.draft().goal);
            renderDates();
            if (vm.isNew()) binding.nameInput.requestFocus();
        }
    }

    private void renderDates() {
        if (binding == null) return;
        String start = Formatters.epochDay(vm.draft().startDate);
        String end = Formatters.epochDay(vm.draft().endDate);
        Forms.setText(binding.startInput, start);
        Forms.setText(binding.endInput, end);
        binding.startLayout.setEndIconVisible(start != null);
        binding.endLayout.setEndIconVisible(end != null);
    }

    private void pickDate(boolean start) {
        Long current = start ? vm.draft().startDate : vm.draft().endDate;
        LocalDate initial = current != null ? LocalDate.ofEpochDay(current) : LocalDate.now(app.clock);
        DateTimePickers.pickDate(this, getString(start ? R.string.picker_start_date : R.string.picker_end_date),
                initial, date -> {
                    if (start) vm.setStartDate(date.toEpochDay());
                    else vm.setEndDate(date.toEpochDay());
                    renderDates();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        populated = false;
        binding = null;
    }
}
