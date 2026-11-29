package com.example.mynotes.ui.common;

import android.content.Context;

import androidx.annotation.Nullable;

import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.EventEntity;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Định dạng ngày giờ kiểu Việt Nam (dd/MM/yyyy, 24 giờ) theo múi giờ thiết bị.
 * Tên thứ lấy từ resource để không phụ thuộc dữ liệu locale của hệ thống.
 */
public final class Formatters {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formatters() {
    }

    public static LocalDateTime toLocal(long millis, ZoneId zone) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone);
    }

    public static String time(long millis, ZoneId zone) {
        return TIME.format(toLocal(millis, zone));
    }

    public static String dateTime(long millis, ZoneId zone) {
        return DATE_TIME.format(toLocal(millis, zone));
    }

    public static String date(LocalDate date) {
        return DATE.format(date);
    }

    public static String shortDate(LocalDate date) {
        return SHORT_DATE.format(date);
    }

    @Nullable
    public static String epochDay(@Nullable Long epochDay) {
        return epochDay == null ? null : date(LocalDate.ofEpochDay(epochDay));
    }

    public static String weekday(Context context, DayOfWeek day) {
        return context.getResources().getStringArray(R.array.weekdays_long)[day.getValue() - 1];
    }

    public static String weekdayShort(Context context, DayOfWeek day) {
        return context.getResources().getStringArray(R.array.weekdays_short)[day.getValue() - 1];
    }

    /** "Thứ Hai, 30/11/2026" */
    public static String fullDate(Context context, LocalDate date) {
        return context.getString(R.string.format_full_date, weekday(context, date.getDayOfWeek()), date(date));
    }

    public static String monthTitle(Context context, YearMonth month) {
        return context.getString(R.string.format_month_title, month.getMonthValue(), month.getYear());
    }

    /** "Hôm nay, 14:00" / "Ngày mai, 08:00" / "Hôm qua, 23:59" / "05/12/2026 09:00". */
    public static String due(Context context, long dueAt, Clock clock) {
        ZoneId zone = clock.getZone();
        LocalDateTime due = toLocal(dueAt, zone);
        LocalDate today = LocalDate.now(clock);
        String time = TIME.format(due);
        LocalDate day = due.toLocalDate();
        if (day.equals(today)) return context.getString(R.string.format_today_time, time);
        if (day.equals(today.plusDays(1))) return context.getString(R.string.format_tomorrow_time, time);
        if (day.equals(today.minusDays(1))) return context.getString(R.string.format_yesterday_time, time);
        return DATE_TIME.format(due);
    }

    /** Cùng ngày: "30/11/2026 · 08:00 – 09:30"; khác ngày: "30/11/2026 08:00 – 01/12/2026 10:00". */
    public static String eventRange(EventEntity event, ZoneId zone) {
        LocalDateTime start = toLocal(event.startAt, zone);
        LocalDateTime end = toLocal(event.endAt, zone);
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return DATE.format(start) + " · " + TIME.format(start) + " – " + TIME.format(end);
        }
        return DATE_TIME.format(start) + " – " + DATE_TIME.format(end);
    }

    /** Chỉ giờ khi nằm trong ngày đang xem, kèm ngày nếu sự kiện kéo dài sang ngày khác. */
    public static String eventTimeOnDay(EventEntity event, LocalDate day, ZoneId zone) {
        LocalDateTime start = toLocal(event.startAt, zone);
        LocalDateTime end = toLocal(event.endAt, zone);
        String startText = start.toLocalDate().equals(day) ? TIME.format(start) : SHORT_DATE.format(start) + " " + TIME.format(start);
        String endText = end.toLocalDate().equals(day) ? TIME.format(end) : SHORT_DATE.format(end) + " " + TIME.format(end);
        return startText + " – " + endText;
    }
}
