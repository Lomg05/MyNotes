package com.example.mynotes.domain.model;

import java.time.DayOfWeek;

public enum WeekStart {
    MONDAY(DayOfWeek.MONDAY),
    SUNDAY(DayOfWeek.SUNDAY);

    public final DayOfWeek dayOfWeek;

    WeekStart(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }
}
