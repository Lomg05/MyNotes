package com.example.mynotes.ui.screens.calendar;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.ItemEventBinding;
import com.example.mynotes.databinding.ItemSectionHeaderBinding;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.SubjectIndex;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Danh sách sự kiện có tiêu đề theo ngày (chế độ tuần) hoặc không (ngày/tháng). */
public class EventListAdapter extends ListAdapter<CalendarViewModel.ListItem, RecyclerView.ViewHolder> {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_EVENT = 1;

    private static final DiffUtil.ItemCallback<CalendarViewModel.ListItem> DIFF =
            new DiffUtil.ItemCallback<CalendarViewModel.ListItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull CalendarViewModel.ListItem a, @NonNull CalendarViewModel.ListItem b) {
                    return a.key().equals(b.key());
                }

                @Override
                public boolean areContentsTheSame(@NonNull CalendarViewModel.ListItem a, @NonNull CalendarViewModel.ListItem b) {
                    return a.equals(b);
                }
            };

    private final Consumer<EventEntity> onOpen;
    private SubjectIndex subjects = SubjectIndex.EMPTY;
    private ZoneId zone = ZoneId.systemDefault();

    public EventListAdapter(Consumer<EventEntity> onOpen) {
        super(DIFF);
        this.onOpen = onOpen;
    }

    public void setSubjects(SubjectIndex subjects) {
        this.subjects = subjects;
        notifyItemRangeChanged(0, getItemCount());
    }

    public void setZone(ZoneId zone) {
        this.zone = zone;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).isHeader() ? TYPE_HEADER : TYPE_EVENT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderHolder(ItemSectionHeaderBinding.inflate(inflater, parent, false));
        }
        return new EventHolder(ItemEventBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        CalendarViewModel.ListItem item = getItem(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).bind(item);
        } else {
            ((EventHolder) holder).bind(item);
        }
    }

    static final class HeaderHolder extends RecyclerView.ViewHolder {
        private final ItemSectionHeaderBinding b;

        HeaderHolder(ItemSectionHeaderBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(CalendarViewModel.ListItem item) {
            b.header.setText(Formatters.fullDate(b.getRoot().getContext(), item.day));
        }
    }

    final class EventHolder extends RecyclerView.ViewHolder {
        private final ItemEventBinding b;

        EventHolder(ItemEventBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(CalendarViewModel.ListItem item) {
            bindEvent(b, item.event, Formatters.eventTimeOnDay(item.event, item.day, zone), subjects, onOpen);
        }
    }

    /** Dùng chung để vẽ một sự kiện. */
    static void bindEvent(ItemEventBinding b, EventEntity event, String time, SubjectIndex subjects,
                          Consumer<EventEntity> onOpen) {
        b.colorBar.setBackgroundColor(event.color);
        b.title.setText(event.title);
        b.time.setText(time);
        List<String> parts = new ArrayList<>();
        SubjectEntity subject = subjects.get(event.subjectId);
        if (subject != null) parts.add(subject.name);
        if (event.location != null && !event.location.isEmpty()) parts.add(event.location);
        b.meta.setText(TextUtils.join(" · ", parts));
        b.meta.setVisibility(parts.isEmpty() ? View.GONE : View.VISIBLE);
        b.getRoot().setContentDescription(event.title + ", " + time
                + (parts.isEmpty() ? "" : ", " + TextUtils.join(", ", parts)));
        b.getRoot().setOnClickListener(v -> onOpen.accept(event));
    }
}
