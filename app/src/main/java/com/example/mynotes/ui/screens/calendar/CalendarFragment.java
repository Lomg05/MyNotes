package com.example.mynotes.ui.screens.calendar;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.databinding.FragmentCalendarBinding;
import com.example.mynotes.domain.model.CalendarMode;
import com.example.mynotes.domain.model.WeekStart;
import com.example.mynotes.domain.usecase.CalendarRanges;
import com.example.mynotes.ui.common.DateTimePickers;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.SubjectIndex;
import com.example.mynotes.ui.common.ViewModelFactory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Lịch ngày/tuần/tháng, đánh dấu hôm nay, chạm vào sự kiện để sửa. Giờ hiển thị theo múi giờ thiết bị. */
public class CalendarFragment extends Fragment {
    private FragmentCalendarBinding binding;
    private CalendarViewModel vm;
    private AppContainer app;
    private DayAdapter dayAdapter;
    private EventListAdapter eventAdapter;
    private WeekStart renderedWeekStart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCalendarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new CalendarViewModel(app)))
                .get(CalendarViewModel.class);
        DateTimePickers.dismissStale(this);
        renderedWeekStart = null;

        dayAdapter = new DayAdapter(vm::select);
        binding.dayGrid.setLayoutManager(new GridLayoutManager(requireContext(), 7));
        binding.dayGrid.setAdapter(dayAdapter);
        binding.dayGrid.setItemAnimator(null);

        eventAdapter = new EventListAdapter(event -> Screens.openEvent(this, event.id));
        binding.eventList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.eventList.setAdapter(eventAdapter);

        binding.modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.mode_day) vm.setMode(CalendarMode.DAY);
            else if (checkedId == R.id.mode_week) vm.setMode(CalendarMode.WEEK);
            else vm.setMode(CalendarMode.MONTH);
        });
        binding.prevButton.setOnClickListener(v -> vm.shift(-1));
        binding.nextButton.setOnClickListener(v -> vm.shift(1));
        binding.todayButton.setOnClickListener(v -> vm.goToday());
        binding.periodTitle.setOnClickListener(v -> DateTimePickers.pickDate(this,
                getString(R.string.picker_date), vm.currentSelected(), vm::select));
        binding.fabAdd.setOnClickListener(v -> Screens.newEventAt(this, defaultStart(vm.currentSelected())));

        vm.subjects().observe(getViewLifecycleOwner(), list -> eventAdapter.setSubjects(SubjectIndex.of(list)));
        vm.state().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        vm.refresh();
    }

    private void render(@Nullable CalendarViewModel.State state) {
        if (state == null) return;
        int modeButton = state.mode == CalendarMode.DAY ? R.id.mode_day
                : state.mode == CalendarMode.WEEK ? R.id.mode_week : R.id.mode_month;
        if (binding.modeGroup.getCheckedButtonId() != modeButton) binding.modeGroup.check(modeButton);

        binding.periodTitle.setText(periodTitle(state));
        binding.periodTitle.setContentDescription(getString(R.string.cd_pick_date, periodTitle(state)));

        boolean showGrid = state.mode != CalendarMode.DAY;
        binding.dayGrid.setVisibility(showGrid ? View.VISIBLE : View.GONE);
        binding.weekdayHeader.setVisibility(showGrid ? View.VISIBLE : View.GONE);
        binding.gridDivider.setVisibility(showGrid ? View.VISIBLE : View.GONE);
        if (showGrid && state.weekStart != renderedWeekStart) {
            renderWeekdayHeader(state.weekStart);
        }
        dayAdapter.submitList(state.cells);

        binding.listTitle.setText(state.mode == CalendarMode.WEEK
                ? getString(R.string.calendar_week_events)
                : Formatters.fullDate(requireContext(), state.selected));
        eventAdapter.setZone(state.zone);
        eventAdapter.submitList(state.items);
        if (state.items.isEmpty()) {
            EmptyStates.show(binding.empty, R.drawable.ic_calendar_24, R.string.calendar_empty_title,
                    R.string.calendar_empty_message, R.string.calendar_empty_action,
                    () -> Screens.newEventAt(this, defaultStart(state.selected)));
        } else {
            EmptyStates.hide(binding.empty);
        }
    }

    private String periodTitle(CalendarViewModel.State state) {
        switch (state.mode) {
            case DAY:
                return Formatters.fullDate(requireContext(), state.selected);
            case WEEK: {
                List<LocalDate> week = CalendarRanges.week(state.selected, state.weekStart);
                return getString(R.string.calendar_week_range, Formatters.shortDate(week.get(0)),
                        Formatters.date(week.get(6)));
            }
            case MONTH:
            default:
                return Formatters.monthTitle(requireContext(), YearMonth.from(state.selected));
        }
    }

    private void renderWeekdayHeader(WeekStart weekStart) {
        renderedWeekStart = weekStart;
        binding.weekdayHeader.removeAllViews();
        for (DayOfWeek day : CalendarRanges.weekdayOrder(weekStart)) {
            TextView label = new TextView(requireContext());
            label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            label.setGravity(Gravity.CENTER);
            TextViewCompat.setTextAppearance(label, com.google.android.material.R.style.TextAppearance_Material3_LabelMedium);
            label.setText(Formatters.weekdayShort(requireContext(), day));
            label.setContentDescription(Formatters.weekday(requireContext(), day));
            binding.weekdayHeader.addView(label);
        }
    }

    /** Hôm nay: giờ tròn kế tiếp; ngày khác: 08:00. */
    private long defaultStart(LocalDate date) {
        LocalDateTime now = LocalDateTime.now(app.clock);
        LocalDateTime start = date.equals(now.toLocalDate())
                ? now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
                : date.atTime(LocalTime.of(8, 0));
        return start.atZone(app.clock.getZone()).toInstant().toEpochMilli();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
