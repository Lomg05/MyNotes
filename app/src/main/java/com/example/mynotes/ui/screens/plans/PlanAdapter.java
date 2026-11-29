package com.example.mynotes.ui.screens.plans;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mynotes.databinding.ItemPlanBinding;
import com.example.mynotes.domain.model.PlanWithProgress;

import java.util.function.Consumer;

public class PlanAdapter extends ListAdapter<PlanWithProgress, PlanAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<PlanWithProgress> DIFF = new DiffUtil.ItemCallback<PlanWithProgress>() {
        @Override
        public boolean areItemsTheSame(@NonNull PlanWithProgress a, @NonNull PlanWithProgress b) {
            return a.plan.id == b.plan.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull PlanWithProgress a, @NonNull PlanWithProgress b) {
            return a.equals(b);
        }
    };

    private final Consumer<PlanWithProgress> onOpen;

    public PlanAdapter(Consumer<PlanWithProgress> onOpen) {
        super(DIFF);
        this.onOpen = onOpen;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemPlanBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemPlanBinding b;

        ViewHolder(ItemPlanBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(PlanWithProgress item) {
            Context c = b.getRoot().getContext();
            b.name.setText(item.plan.name);
            b.dates.setText(PlanTexts.dates(c, item.plan));
            b.progress.setProgressCompat(item.progress.percent, false);
            b.progressText.setText(PlanTexts.progress(c, item.progress));
            b.getRoot().setOnClickListener(v -> onOpen.accept(item));
        }
    }
}
