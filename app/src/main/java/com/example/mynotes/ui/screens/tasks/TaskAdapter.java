package com.example.mynotes.ui.screens.tasks;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.databinding.ItemTaskBinding;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.usecase.TaskRules;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Labels;
import com.example.mynotes.ui.common.SubjectIndex;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/** Danh sách công việc dùng chung cho màn Công việc và Chi tiết kế hoạch. */
public class TaskAdapter extends ListAdapter<TaskEntity, TaskAdapter.ViewHolder> {

    public interface Listener {
        void onOpen(TaskEntity task);

        void onToggleDone(TaskEntity task, boolean done);

        default void onRemoveFromPlan(TaskEntity task) {
        }
    }

    private static final DiffUtil.ItemCallback<TaskEntity> DIFF = new DiffUtil.ItemCallback<TaskEntity>() {
        @Override
        public boolean areItemsTheSame(@NonNull TaskEntity a, @NonNull TaskEntity b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull TaskEntity a, @NonNull TaskEntity b) {
            return a.equals(b);
        }
    };

    private final Clock clock;
    private final boolean showRemove;
    private final Listener listener;
    private SubjectIndex subjects = SubjectIndex.EMPTY;

    public TaskAdapter(Clock clock, boolean showRemove, Listener listener) {
        super(DIFF);
        this.clock = clock;
        this.showRemove = showRemove;
        this.listener = listener;
    }

    public void setSubjects(SubjectIndex subjects) {
        this.subjects = subjects;
        notifyItemRangeChanged(0, getItemCount());
    }

    /** Vẽ lại để cập nhật trạng thái quá hạn theo giờ hiện tại. */
    public void refreshTime() {
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemTaskBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTaskBinding b;

        ViewHolder(ItemTaskBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(TaskEntity task) {
            Context c = b.getRoot().getContext();
            boolean done = task.status == TaskStatus.DONE;

            b.title.setText(task.title);
            int flags = b.title.getPaintFlags();
            b.title.setPaintFlags(done ? flags | Paint.STRIKE_THRU_TEXT_FLAG : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);
            b.title.setAlpha(done ? 0.6f : 1f);

            b.doneCheck.setOnCheckedChangeListener(null);
            b.doneCheck.setChecked(done);
            b.doneCheck.setContentDescription(c.getString(R.string.cd_task_done_toggle, task.title));
            b.doneCheck.setOnCheckedChangeListener((button, checked) -> listener.onToggleDone(task, checked));

            boolean overdue = TaskRules.isOverdue(task, clock.millis());
            List<String> parts = new ArrayList<>();
            if (task.dueAt != null) {
                String due = Formatters.due(c, task.dueAt, clock);
                parts.add(overdue ? c.getString(R.string.task_overdue_prefix, due) : due);
            } else {
                parts.add(c.getString(R.string.task_no_due));
            }
            SubjectEntity subject = subjects.get(task.subjectId);
            if (subject != null) {
                parts.add(subject.name);
            }
            if (task.status == TaskStatus.IN_PROGRESS) {
                parts.add(Labels.status(c, task.status));
            }
            b.meta.setText(TextUtils.join(" · ", parts));
            b.meta.setTextColor(ContextCompat.getColor(c, overdue ? R.color.md_error : R.color.md_on_surface_variant));

            b.priority.setText(Labels.priority(c, task.priority));
            @ColorRes int bg;
            @ColorRes int fg;
            switch (task.priority) {
                case URGENT:
                    bg = R.color.md_error_container;
                    fg = R.color.md_on_error_container;
                    break;
                case HIGH:
                    bg = R.color.md_tertiary_container;
                    fg = R.color.md_on_tertiary_container;
                    break;
                case LOW:
                    bg = R.color.md_surface_variant;
                    fg = R.color.md_on_surface_variant;
                    break;
                case NORMAL:
                default:
                    bg = R.color.md_secondary_container;
                    fg = R.color.md_on_secondary_container;
                    break;
            }
            b.priority.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(c, bg)));
            b.priority.setTextColor(ContextCompat.getColor(c, fg));

            b.getRoot().setOnClickListener(v -> listener.onOpen(task));

            b.removeButton.setVisibility(showRemove ? View.VISIBLE : View.GONE);
            b.removeButton.setContentDescription(c.getString(R.string.cd_remove_from_plan, task.title));
            b.removeButton.setOnClickListener(showRemove ? v -> listener.onRemoveFromPlan(task) : null);
        }
    }
}
