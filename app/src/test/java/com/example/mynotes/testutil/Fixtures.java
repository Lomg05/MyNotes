package com.example.mynotes.testutil;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Dữ liệu và đồng hồ cố định cho test (không phụ thuộc giờ máy chạy test). */
public final class Fixtures {
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** 30/11/2026 10:00 giờ Việt Nam. */
    public static final LocalDateTime NOW_LOCAL = LocalDateTime.of(2026, 11, 30, 10, 0);
    public static final Clock CLOCK = Clock.fixed(NOW_LOCAL.atZone(ZONE).toInstant(), ZONE);
    public static final long NOW = CLOCK.millis();
    public static final long HOUR = 3_600_000L;
    public static final long DAY = 24 * HOUR;

    private Fixtures() {
    }

    public static long at(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute).atZone(ZONE).toInstant().toEpochMilli();
    }

    public static Instant instant(long millis) {
        return Instant.ofEpochMilli(millis);
    }

    public static TaskEntity task(long id, String title, Long dueAt, TaskStatus status, TaskPriority priority) {
        TaskEntity t = new TaskEntity();
        t.id = id;
        t.title = title;
        t.dueAt = dueAt;
        t.status = status;
        t.priority = priority;
        t.createdAt = NOW - DAY;
        t.updatedAt = NOW - DAY;
        return t;
    }

    public static TaskEntity task(long id, Long dueAt, TaskStatus status) {
        return task(id, "Task " + id, dueAt, status, TaskPriority.NORMAL);
    }

    public static NoteEntity note(long id, String title, String content, long updatedAt) {
        NoteEntity n = new NoteEntity();
        n.id = id;
        n.title = title;
        n.content = content;
        n.createdAt = updatedAt;
        n.updatedAt = updatedAt;
        return n;
    }

    public static EventEntity event(long id, String title, long start, long end) {
        EventEntity e = new EventEntity();
        e.id = id;
        e.title = title;
        e.startAt = start;
        e.endAt = end;
        e.createdAt = NOW;
        e.updatedAt = NOW;
        return e;
    }

    public static PlanEntity plan(long id, String name, Long startDay, Long endDay) {
        PlanEntity p = new PlanEntity();
        p.id = id;
        p.name = name;
        p.startDate = startDay;
        p.endDate = endDay;
        p.createdAt = NOW;
        p.updatedAt = NOW;
        return p;
    }
}
