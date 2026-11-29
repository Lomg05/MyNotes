package com.example.mynotes.ui.screens.notes;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.ItemNoteBinding;
import com.example.mynotes.domain.usecase.Tags;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.SubjectIndex;

import java.time.Clock;
import java.util.List;
import java.util.function.Consumer;

public class NoteAdapter extends ListAdapter<NoteEntity, NoteAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<NoteEntity> DIFF = new DiffUtil.ItemCallback<NoteEntity>() {
        @Override
        public boolean areItemsTheSame(@NonNull NoteEntity a, @NonNull NoteEntity b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull NoteEntity a, @NonNull NoteEntity b) {
            return a.equals(b);
        }
    };

    private final Clock clock;
    private final Consumer<NoteEntity> onOpen;
    private SubjectIndex subjects = SubjectIndex.EMPTY;

    public NoteAdapter(Clock clock, Consumer<NoteEntity> onOpen) {
        super(DIFF);
        this.clock = clock;
        this.onOpen = onOpen;
    }

    public void setSubjects(SubjectIndex subjects) {
        this.subjects = subjects;
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemNoteBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemNoteBinding b;

        ViewHolder(ItemNoteBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(NoteEntity note) {
            Context c = b.getRoot().getContext();
            b.title.setText(note.title);
            String snippet = note.content.trim();
            b.snippet.setText(snippet);
            b.snippet.setVisibility(snippet.isEmpty() ? View.GONE : View.VISIBLE);

            SubjectEntity subject = subjects.get(note.subjectId);
            if (subject != null) {
                b.subject.setText(subject.name);
                b.subject.setVisibility(View.VISIBLE);
                b.subjectDot.setVisibility(View.VISIBLE);
                b.subjectDot.setBackgroundTintList(ColorStateList.valueOf(subject.color));
            } else {
                b.subject.setVisibility(View.GONE);
                b.subjectDot.setVisibility(View.GONE);
            }

            List<String> tags = Tags.parse(note.tags);
            if (tags.isEmpty()) {
                // INVISIBLE (không phải GONE) để giữ khoảng trống, ngày sửa luôn nằm bên phải.
                b.tags.setText(null);
                b.tags.setVisibility(View.INVISIBLE);
            } else {
                StringBuilder sb = new StringBuilder();
                for (String t : tags) {
                    if (sb.length() > 0) sb.append("  ");
                    sb.append('#').append(t);
                }
                b.tags.setText(sb);
                b.tags.setVisibility(View.VISIBLE);
            }
            b.updated.setText(c.getString(R.string.note_updated, Formatters.due(c, note.updatedAt, clock)));
            b.getRoot().setOnClickListener(v -> onOpen.accept(note));
        }
    }
}
