package com.example.mynotes.domain;

import static com.example.mynotes.testutil.Fixtures.ZONE;
import static com.example.mynotes.testutil.Fixtures.at;
import static com.example.mynotes.testutil.Fixtures.event;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.domain.model.WeekStart;
import com.example.mynotes.domain.usecase.CalendarRanges;
import com.example.mynotes.domain.usecase.EventOverlap;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

public class CalendarAndOverlapTest {

    @Test
    public void overlap_partialAndContained() {
        assertTrue(EventOverlap.overlaps(0, 10, 5, 15));
        assertTrue(EventOverlap.overlaps(0, 10, 2, 3));
        assertTrue(EventOverlap.overlaps(2, 3, 0, 10));
    }

    @Test
    public void overlap_touchingEdges_isNotOverlap() {
        assertFalse(EventOverlap.overlaps(0, 10, 10, 20));
        assertFalse(EventOverlap.overlaps(10, 20, 0, 10));
    }

    @Test
    public void overlap_find_excludesSelfAndSortsByStart() {
        List<EventEntity> events = Arrays.asList(
                event(1, "Toán", at(2026, 11, 30, 8, 0), at(2026, 11, 30, 10, 0)),
                event(2, "Lý", at(2026, 11, 30, 9, 30), at(2026, 11, 30, 11, 0)),
                event(3, "Hóa", at(2026, 11, 30, 13, 0), at(2026, 11, 30, 14, 0)));
        List<EventEntity> found = EventOverlap.find(events, at(2026, 11, 30, 9, 0), at(2026, 11, 30, 10, 30), 2);
        assertEquals(1, found.size());
        assertEquals(1, found.get(0).id);
    }

    @Test
    public void startOfWeek_mondayAndSunday() {
        LocalDate wednesday = LocalDate.of(2026, 12, 2);
        assertEquals(LocalDate.of(2026, 11, 30), CalendarRanges.startOfWeek(wednesday, WeekStart.MONDAY));
        assertEquals(LocalDate.of(2026, 11, 29), CalendarRanges.startOfWeek(wednesday, WeekStart.SUNDAY));
        assertEquals(DayOfWeek.SUNDAY, CalendarRanges.weekdayOrder(WeekStart.SUNDAY).get(0));
        assertEquals(7, CalendarRanges.week(wednesday, WeekStart.MONDAY).size());
    }

    @Test
    public void monthGrid_coversWholeMonthInFullWeeks() {
        List<LocalDate> grid = CalendarRanges.monthGrid(YearMonth.of(2026, 11), WeekStart.MONDAY);
        assertEquals(0, grid.size() % 7);
        assertEquals(LocalDate.of(2026, 10, 26), grid.get(0));      // Thứ Hai trước 01/11
        assertEquals(LocalDate.of(2026, 12, 6), grid.get(grid.size() - 1));
        assertTrue(grid.contains(LocalDate.of(2026, 11, 1)));
        assertTrue(grid.contains(LocalDate.of(2026, 11, 30)));
    }

    @Test
    public void eventsOn_includesMultiDayEventOnEachDay_inDeviceZone() {
        EventEntity overnight = event(1, "Trại hè", at(2026, 11, 30, 20, 0), at(2026, 12, 1, 8, 0));
        EventEntity morning = event(2, "Học", at(2026, 11, 30, 7, 0), at(2026, 11, 30, 8, 0));
        List<EventEntity> all = Arrays.asList(overnight, morning);
        assertEquals(2, CalendarRanges.eventsOn(all, LocalDate.of(2026, 11, 30), ZONE).size());
        // Sắp xếp theo giờ bắt đầu: 07:00 trước 20:00.
        assertEquals(2L, CalendarRanges.eventsOn(all, LocalDate.of(2026, 11, 30), ZONE).get(0).id);
        assertEquals(1, CalendarRanges.eventsOn(all, LocalDate.of(2026, 12, 1), ZONE).size());
        assertEquals(0, CalendarRanges.eventsOn(all, LocalDate.of(2026, 12, 2), ZONE).size());
    }

    @Test
    public void eventEndingAtMidnight_doesNotAppearNextDay() {
        EventEntity e = event(1, "Tối", at(2026, 11, 30, 22, 0), at(2026, 12, 1, 0, 0));
        assertTrue(CalendarRanges.occursOn(e, LocalDate.of(2026, 11, 30), ZONE));
        assertFalse(CalendarRanges.occursOn(e, LocalDate.of(2026, 12, 1), ZONE));
    }
}
