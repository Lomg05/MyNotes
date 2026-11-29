package com.example.mynotes.domain.usecase;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.domain.model.WeekStart;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Tính khoảng ngày cho chế độ xem ngày/tuần/tháng theo múi giờ thiết bị. */
public final class CalendarRanges {

    private CalendarRanges() {
    }

    public static LocalDate startOfWeek(LocalDate date, WeekStart weekStart) {
        return date.with(TemporalAdjusters.previousOrSame(weekStart.dayOfWeek));
    }

    public static List<LocalDate> week(LocalDate date, WeekStart weekStart) {
        LocalDate start = startOfWeek(date, weekStart);
        List<LocalDate> days = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            days.add(start.plusDays(i));
        }
        return days;
    }

    /** Lưới tháng gồm các tuần đầy đủ (bao trọn tháng), 4–6 hàng × 7 ngày. */
    public static List<LocalDate> monthGrid(YearMonth month, WeekStart weekStart) {
        LocalDate start = startOfWeek(month.atDay(1), weekStart);
        LocalDate end = startOfWeek(month.atEndOfMonth(), weekStart).plusDays(6);
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            days.add(d);
        }
        return days;
    }

    public static List<DayOfWeek> weekdayOrder(WeekStart weekStart) {
        List<DayOfWeek> order = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            order.add(weekStart.dayOfWeek.plus(i));
        }
        return order;
    }

    public static long startOfDayMillis(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant().toEpochMilli();
    }

    /** Mốc kết thúc (không bao gồm) của ngày = đầu ngày hôm sau. */
    public static long endOfDayMillis(LocalDate date, ZoneId zone) {
        return startOfDayMillis(date.plusDays(1), zone);
    }

    public static boolean occursOn(EventEntity event, LocalDate date, ZoneId zone) {
        return EventOverlap.overlaps(event.startAt, event.endAt,
                startOfDayMillis(date, zone), endOfDayMillis(date, zone));
    }

    public static List<EventEntity> eventsOn(List<EventEntity> events, LocalDate date, ZoneId zone) {
        List<EventEntity> result = new ArrayList<>();
        for (EventEntity e : events) {
            if (occursOn(e, date, zone)) {
                result.add(e);
            }
        }
        result.sort((a, b) -> Long.compare(a.startAt, b.startAt));
        return result;
    }
}
