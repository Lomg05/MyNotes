package com.example.mynotes.ui.screens.calendar;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mynotes.R;
import com.example.mynotes.databinding.ItemCalendarDayBinding;
import com.example.mynotes.ui.common.Formatters;

import java.time.LocalDate;
import java.util.function.Consumer;

/** Ô ngày trong lưới tháng/tuần: tô vòng hôm nay, tô nền ngày đang chọn, chấm báo có sự kiện. */
public class DayAdapter extends ListAdapter<CalendarViewModel.DayCell, DayAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<CalendarViewModel.DayCell> DIFF =
            new DiffUtil.ItemCallback<CalendarViewModel.DayCell>() {
                @Override
                public boolean areItemsTheSame(@NonNull CalendarViewModel.DayCell a, @NonNull CalendarViewModel.DayCell b) {
                    return a.date.equals(b.date);
                }

                @Override
                public boolean areContentsTheSame(@NonNull CalendarViewModel.DayCell a, @NonNull CalendarViewModel.DayCell b) {
                    return a.equals(b);
                }
            };

    private final Consumer<LocalDate> onSelect;

    public DayAdapter(Consumer<LocalDate> onSelect) {
        super(DIFF);
        this.onSelect = onSelect;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCalendarDayBinding b;

        ViewHolder(ItemCalendarDayBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(CalendarViewModel.DayCell cell) {
            Context c = b.getRoot().getContext();
            b.dayNumber.setText(String.valueOf(cell.date.getDayOfMonth()));
            if (cell.selected) {
                b.dayNumber.setBackgroundResource(R.drawable.bg_day_selected);
                b.dayNumber.setTextColor(ContextCompat.getColor(c, R.color.md_on_primary));
            } else {
                b.dayNumber.setBackgroundResource(cell.today ? R.drawable.bg_day_today : 0);
                b.dayNumber.setTextColor(ContextCompat.getColor(c,
                        cell.inPeriod ? R.color.md_on_surface : R.color.md_outline));
            }
            b.eventDot.setVisibility(cell.eventCount > 0 ? View.VISIBLE : View.INVISIBLE);

            StringBuilder description = new StringBuilder(
                    c.getString(R.string.cd_day_cell, Formatters.fullDate(c, cell.date), cell.eventCount));
            if (cell.today) description.append(", ").append(c.getString(R.string.cd_day_today));
            if (cell.selected) description.append(", ").append(c.getString(R.string.cd_day_selected));
            b.getRoot().setContentDescription(description);
            b.getRoot().setSelected(cell.selected);
            b.getRoot().setOnClickListener(v -> onSelect.accept(cell.date));
        }
    }
}
