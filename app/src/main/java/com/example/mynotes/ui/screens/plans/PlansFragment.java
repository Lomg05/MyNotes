package com.example.mynotes.ui.screens.plans;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.databinding.FragmentPlansBinding;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.ViewModelFactory;

public class PlansFragment extends Fragment {
    private FragmentPlansBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPlansBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        PlansViewModel vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new PlansViewModel(app)))
                .get(PlansViewModel.class);

        PlanAdapter adapter = new PlanAdapter(item -> Screens.openPlanDetail(this, item.plan.id));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        binding.fabAdd.setOnClickListener(v -> Screens.openPlanEditor(this, 0L));

        vm.items().observe(getViewLifecycleOwner(), items -> {
            binding.progress.setVisibility(items == null ? View.VISIBLE : View.GONE);
            if (items == null) return;
            adapter.submitList(items);
            if (items.isEmpty()) {
                EmptyStates.show(binding.empty, R.drawable.ic_plan_24, R.string.plans_empty_title,
                        R.string.plans_empty_message, R.string.plans_empty_action,
                        () -> Screens.openPlanEditor(this, 0L));
            } else {
                EmptyStates.hide(binding.empty);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
