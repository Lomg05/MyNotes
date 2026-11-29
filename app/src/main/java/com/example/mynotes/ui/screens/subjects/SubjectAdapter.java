package com.example.mynotes.ui.screens.subjects;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.ItemSubjectBinding;

public class SubjectAdapter extends ListAdapter<SubjectEntity, SubjectAdapter.ViewHolder> {

    public interface Listener {
        void onEdit(SubjectEntity subject);

        void onMore(View anchor, SubjectEntity subject);
    }

    private static final DiffUtil.ItemCallback<SubjectEntity> DIFF = new DiffUtil.ItemCallback<SubjectEntity>() {
        @Override
        public boolean areItemsTheSame(@NonNull SubjectEntity a, @NonNull SubjectEntity b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull SubjectEntity a, @NonNull SubjectEntity b) {
            return a.equals(b);
        }
    };

    private final Listener listener;

    public SubjectAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemSubjectBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemSubjectBinding b;

        ViewHolder(ItemSubjectBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(SubjectEntity subject) {
            b.name.setText(subject.name);
            b.name.setAlpha(subject.archived ? 0.6f : 1f);
            b.colorDot.setBackgroundTintList(ColorStateList.valueOf(subject.color));
            b.archivedLabel.setVisibility(subject.archived ? View.VISIBLE : View.GONE);
            b.moreButton.setContentDescription(
                    b.getRoot().getContext().getString(R.string.cd_subject_more, subject.name));
            b.getRoot().setOnClickListener(v -> listener.onEdit(subject));
            b.moreButton.setOnClickListener(v -> listener.onMore(v, subject));
        }
    }
}
