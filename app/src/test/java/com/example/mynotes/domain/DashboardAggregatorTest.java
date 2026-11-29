package com.example.mynotes.domain;

import static com.example.mynotes.testutil.Fixtures.CLOCK;
import static com.example.mynotes.testutil.Fixtures.HOUR;
import static com.example.mynotes.testutil.Fixtures.NOW;
import static com.example.mynotes.testutil.Fixtures.at;
import static com.example.mynotes.testutil.Fixtures.event;
import static com.example.mynotes.testutil.Fixtures.note;
import static com.example.mynotes.testutil.Fixtures.plan;
import static com.example.mynotes.testutil.Fixtures.task;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.DashboardSummary;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.usecase.DashboardAggregator;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class DashboardAggregatorTest {

    @Test
    public void emptyData_givesEmptySections() {
        DashboardSummary s = DashboardAggregator.build(Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(), CLOCK, 5);
        assertTrue(s.todayTasks.isEmpty());
        assertTrue(s.overdueTasks.isEmpty());
        assertTrue(s.upcomingEvents.isEmpty());
        assertTrue(s.activePlans.isEmpty());
        assertTrue(s.recentNotes.isEmpty());
    }

    @Test
    public void tasks_splitIntoTodayAndOverdue_withoutDuplicates() {
        List<TaskEntity> tasks = Arrays.asList(
                task(1, at(2026, 11, 30, 8, 0), TaskStatus.TODO),   // đã qua giờ hôm nay → quá hạn
                task(2, at(2026, 11, 30, 20, 0), TaskStatus.TODO),  // hôm nay
                task(3, at(2026, 11, 30, 21, 0), TaskStatus.DONE),  // xong → không hiện
                task(4, at(2026, 11, 25, 8, 0), TaskStatus.TODO),   // quá hạn
                task(5, at(2026, 12, 3, 8, 0), TaskStatus.TODO));   // tương lai
        DashboardSummary s = DashboardAggregator.build(Collections.emptyList(), tasks,
                Collections.emptyList(), Collections.emptyList(), CLOCK, 5);
        assertEquals(1, s.todayCount);
        assertEquals(2L, s.todayTasks.get(0).id);
        assertEquals(2, s.overdueCount);
        assertEquals(4L, s.overdueTasks.get(0).id);
        assertEquals(1L, s.overdueTasks.get(1).id);
    }

    @Test
    public void events_onlyOngoingOrFuture_sortedByStart() {
        DashboardSummary s = DashboardAggregator.build(Collections.emptyList(), Collections.emptyList(),
                Arrays.asList(
                        event(1, "Đã qua", NOW - 3 * HOUR, NOW - 2 * HOUR),
                        event(2, "Sau", NOW + 5 * HOUR, NOW + 6 * HOUR),
                        event(3, "Đang diễn ra", NOW - HOUR, NOW + HOUR)),
                Collections.emptyList(), CLOCK, 5);
        assertEquals(2, s.upcomingEvents.size());
        assertEquals(3L, s.upcomingEvents.get(0).id);
        assertEquals(2L, s.upcomingEvents.get(1).id);
    }

    @Test
    public void plans_onlyRunning_withProgress() {
        long today = LocalDate.of(2026, 11, 30).toEpochDay();
        TaskEntity done = task(1, null, TaskStatus.DONE);
        done.planId = 1L;
        TaskEntity todo = task(2, null, TaskStatus.TODO);
        todo.planId = 1L;
        DashboardSummary s = DashboardAggregator.build(Collections.emptyList(), Arrays.asList(done, todo),
                Collections.emptyList(),
                Arrays.asList(
                        plan(1, "Đang chạy", today - 5, today + 5),
                        plan(2, "Đã kết thúc", today - 10, today - 1),
                        plan(3, "Chưa bắt đầu", today + 1, null),
                        plan(4, "Không giới hạn", null, null)),
                CLOCK, 5);
        assertEquals(2, s.activePlans.size());
        assertEquals(1L, s.activePlans.get(0).plan.id);
        assertEquals(50, s.activePlans.get(0).progress.percent);
        assertEquals(4L, s.activePlans.get(1).plan.id);
    }

    @Test
    public void notes_recentActive_limited() {
        List<NoteEntity> notes = new ArrayList<>();
        for (int i = 1; i <= 7; i++) notes.add(note(i, "N" + i, "", NOW - i * 1000L));
        NoteEntity archived = note(99, "Lưu trữ", "", NOW);
        archived.archivedAt = NOW;
        notes.add(archived);
        DashboardSummary s = DashboardAggregator.build(notes, Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(), CLOCK, 5);
        assertEquals(5, s.recentNotes.size());
        assertEquals(1L, s.recentNotes.get(0).id);
    }
}
