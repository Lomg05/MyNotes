package com.example.mynotes.ui.screens.calendar;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.domain.model.CalendarMode;
import com.example.mynotes.domain.model.WeekStart;
import com.example.mynotes.domain.usecase.CalendarRanges;
import com.example.mynotes.ui.common.BaseViewModel;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class CalendarViewModel extends BaseViewModel {

    public static final class DayCell {
        public final LocalDate date;
        public final boolean inPeriod;
        public final boolean today;
        public final boolean selected;
        public final int eventCount;

        DayCell(LocalDate date, boolean inPeriod, boolean today, boolean selected, int eventCount) {
            this.date = date;
            this.inPeriod = inPeriod;
            this.today = today;
            this.selected = selected;
            this.eventCount = eventCount;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof DayCell)) return false;
            DayCell c = (DayCell) o;
            return inPeriod == c.inPeriod && today == c.today && selected == c.selected
                    && eventCount == c.eventCount && date.equals(c.date);
        }

        @Override
        public int hashCode() {
            return Objects.hash(date, inPeriod, today, selected, eventCount);
        }
    }

    /** Phần tử danh sách: tiêu đề ngày (event == null) hoặc sự kiện trong ngày. */
    public static final class ListItem {
        public final LocalDate day;
        public final EventEntity event;

        ListItem(LocalDate day, EventEntity event) {
            this.day = day;
            this.event = event;
        }

        public boolean isHeader() {
            return event == null;
        }

        public String key() {
            return isHeader() ? "h" + day : "e" + event.id + "@" + day;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ListItem)) return false;
            ListItem i = (ListItem) o;
            return day.equals(i.day) && Objects.equals(event, i.event);
        }

        @Override
        public int hashCode() {
            return Objects.hash(day, event);
        }
    }

    public static final class State {
        public final CalendarMode mode;
        public final LocalDate selected;
        public final WeekStart weekStart;
        public final List<DayCell> cells;
        public final List<ListItem> items;
        public final ZoneId zone;

        State(CalendarMode mode, LocalDate selected, WeekStart weekStart, List<DayCell> cells,
              List<ListItem> items, ZoneId zone) {
            this.mode = mode;
            this.selected = selected;
            this.weekStart = weekStart;
            this.cells = cells;
            this.items = items;
            this.zone = zone;
        }
    }

    private final LiveData<List<EventEntity>> events;
    private final LiveData<List<SubjectEntity>> subjects;
    private final MutableLiveData<CalendarMode> mode = new MutableLiveData<>(CalendarMode.MONTH);
    private final MutableLiveData<LocalDate> selected;
    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private WeekStart weekStart;

    public CalendarViewModel(AppContainer app) {
        super(app);
        events = app.events.observeAll();
        subjects = app.subjects.observeAll();
        selected = new MutableLiveData<>(LocalDate.now(app.clock));
        weekStart = app.settings.getWeekStart();
        state.addSource(events, x -> recompute());
        state.addSource(mode, x -> recompute());
        state.addSource(selected, x -> recompute());
    }

    public LiveData<State> state() { return state; }
    public LiveData<List<SubjectEntity>> subjects() { return subjects; }

    /** Gọi khi quay lại màn hình: cập nhật ngày bắt đầu tuần và "hôm nay". */
    public void refresh() {
        weekStart = app.settings.getWeekStart();
        recompute();
    }

    public void setMode(CalendarMode value) {
        if (value != mode.getValue()) mode.setValue(value);
    }

    public void select(LocalDate date) {
        if (!date.equals(selected.getValue())) selected.setValue(date);
    }

    public void goToday() {
        select(LocalDate.now(app.clock));
    }

    /** Lùi (-1) hoặc tiến (+1) một ngày/tuần/tháng tùy chế độ. */
    public void shift(int direction) {
        LocalDate current = currentSelected();
        CalendarMode m = currentMode();
        if (m == CalendarMode.DAY) select(current.plusDays(direction));
        else if (m == CalendarMode.WEEK) select(current.plusWeeks(direction));
        else select(current.plusMonths(direction));
    }

    public LocalDate currentSelected() {
        LocalDate d = selected.getValue();
        return d == null ? LocalDate.now(app.clock) : d;
    }

    private CalendarMode currentMode() {
        CalendarMode m = mode.getValue();
        return m == null ? CalendarMode.MONTH : m;
    }

    private void recompute() {
        List<EventEntity> all = events.getValue();
        if (all == null) return;
        ZoneId zone = app.clock.getZone();
        LocalDate today = LocalDate.now(app.clock);
        LocalDate sel = currentSelected();
        CalendarMode m = currentMode();

        List<DayCell> cells = new ArrayList<>();
        List<ListItem> items = new ArrayList<>();
        if (m == CalendarMode.MONTH) {
            YearMonth month = YearMonth.from(sel);
            for (LocalDate d : CalendarRanges.monthGrid(month, weekStart)) {
                cells.add(new DayCell(d, YearMonth.from(d).equals(month), d.equals(today), d.equals(sel),
                        CalendarRanges.eventsOn(all, d, zone).size()));
            }
            for (EventEntity e : CalendarRanges.eventsOn(all, sel, zone)) items.add(new ListItem(sel, e));
        } else if (m == CalendarMode.WEEK) {
            for (LocalDate d : CalendarRanges.week(sel, weekStart)) {
                List<EventEntity> dayEvents = CalendarRanges.eventsOn(all, d, zone);
                cells.add(new DayCell(d, true, d.equals(today), d.equals(sel), dayEvents.size()));
                if (!dayEvents.isEmpty()) {
                    items.add(new ListItem(d, null));
                    for (EventEntity e : dayEvents) items.add(new ListItem(d, e));
                }
            }
        } else {
            for (EventEntity e : CalendarRanges.eventsOn(all, sel, zone)) items.add(new ListItem(sel, e));
        }
        state.setValue(new State(m, sel, weekStart, Collections.unmodifiableList(cells),
                Collections.unmodifiableList(items), zone));
    }
}
