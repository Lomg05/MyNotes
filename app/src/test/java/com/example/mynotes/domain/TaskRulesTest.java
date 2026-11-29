package com.example.mynotes.domain;

import static com.example.mynotes.testutil.Fixtures.CLOCK;
import static com.example.mynotes.testutil.Fixtures.DAY;
import static com.example.mynotes.testutil.Fixtures.HOUR;
import static com.example.mynotes.testutil.Fixtures.NOW;
import static com.example.mynotes.testutil.Fixtures.at;
import static com.example.mynotes.testutil.Fixtures.task;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.TaskFilter;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskSort;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.usecase.TaskRules;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TaskRulesTest {

    // ---- Overdue là trạng thái tính toán: dueAt < now và status != DONE

    @Test
    public void overdue_pastDueAndNotDone() {
        assertTrue(TaskRules.isOverdue(task(1, NOW - 1, TaskStatus.TODO), NOW));
        assertTrue(TaskRules.isOverdue(task(1, NOW - DAY, TaskStatus.IN_PROGRESS), NOW));
    }

    @Test
    public void overdue_falseWhenDone() {
        assertFalse(TaskRules.isOverdue(task(1, NOW - DAY, TaskStatus.DONE), NOW));
    }

    @Test
    public void overdue_falseWhenNoDueOrFuture() {
        assertFalse(TaskRules.isOverdue(task(1, null, TaskStatus.TODO), NOW));
        assertFalse(TaskRules.isOverdue(task(1, NOW, TaskStatus.TODO), NOW));
        assertFalse(TaskRules.isOverdue(task(1, NOW + 1, TaskStatus.TODO), NOW));
    }

    // ---- Filters (đồng hồ cố định 30/11/2026 10:00 +07:00)

    private List<TaskEntity> sample() {
        return Arrays.asList(
                task(1, at(2026, 11, 30, 8, 0), TaskStatus.TODO),    // hôm nay, đã qua giờ → quá hạn
                task(2, at(2026, 11, 30, 23, 0), TaskStatus.TODO),   // hôm nay, chưa đến giờ
                task(3, at(2026, 12, 2, 9, 0), TaskStatus.TODO),     // sắp tới
                task(4, at(2026, 11, 28, 9, 0), TaskStatus.IN_PROGRESS), // quá hạn
                task(5, at(2026, 11, 29, 9, 0), TaskStatus.DONE),    // đã xong (không quá hạn)
                task(6, null, TaskStatus.TODO));                     // không hạn
    }

    private List<Long> ids(List<TaskEntity> tasks) {
        List<Long> result = new ArrayList<>();
        for (TaskEntity t : tasks) result.add(t.id);
        return result;
    }

    @Test
    public void filter_all_returnsEverything() {
        assertEquals(6, TaskRules.apply(sample(), TaskFilter.ALL, TaskSort.DEADLINE, "", CLOCK).size());
    }

    @Test
    public void filter_today_notDoneAndDueToday() {
        assertEquals(Arrays.asList(1L, 2L), ids(TaskRules.apply(sample(), TaskFilter.TODAY, TaskSort.DEADLINE, "", CLOCK)));
    }

    @Test
    public void filter_upcoming_afterToday() {
        assertEquals(Arrays.asList(3L), ids(TaskRules.apply(sample(), TaskFilter.UPCOMING, TaskSort.DEADLINE, "", CLOCK)));
    }

    @Test
    public void filter_overdue() {
        assertEquals(Arrays.asList(4L, 1L), ids(TaskRules.apply(sample(), TaskFilter.OVERDUE, TaskSort.DEADLINE, "", CLOCK)));
    }

    @Test
    public void filter_completed() {
        assertEquals(Arrays.asList(5L), ids(TaskRules.apply(sample(), TaskFilter.COMPLETED, TaskSort.DEADLINE, "", CLOCK)));
    }

    @Test
    public void filter_todayRespectsDeviceTimezone() {
        // 30/11 23:30 giờ VN = 30/11 16:30 UTC → vẫn là "hôm nay" theo múi giờ thiết bị.
        TaskEntity lateTonight = task(9, at(2026, 11, 30, 23, 30), TaskStatus.TODO);
        assertTrue(TaskRules.matches(lateTonight, TaskFilter.TODAY, CLOCK));
        // 01/12 00:30 giờ VN là ngày mai.
        TaskEntity afterMidnight = task(10, at(2026, 12, 1, 0, 30), TaskStatus.TODO);
        assertFalse(TaskRules.matches(afterMidnight, TaskFilter.TODAY, CLOCK));
        assertTrue(TaskRules.matches(afterMidnight, TaskFilter.UPCOMING, CLOCK));
    }

    // ---- Sort

    @Test
    public void sort_deadline_nullsLast_doneLast() {
        List<Long> order = ids(TaskRules.apply(sample(), TaskFilter.ALL, TaskSort.DEADLINE, "", CLOCK));
        assertEquals(Arrays.asList(4L, 1L, 2L, 3L, 6L, 5L), order);
    }

    @Test
    public void sort_priority_highestFirst_thenDeadline() {
        List<TaskEntity> tasks = Arrays.asList(
                task(1, "a", NOW + HOUR, TaskStatus.TODO, TaskPriority.LOW),
                task(2, "b", NOW + 2 * HOUR, TaskStatus.TODO, TaskPriority.URGENT),
                task(3, "c", NOW + 3 * HOUR, TaskStatus.TODO, TaskPriority.HIGH),
                task(4, "d", NOW + HOUR, TaskStatus.TODO, TaskPriority.HIGH));
        assertEquals(Arrays.asList(2L, 4L, 3L, 1L),
                ids(TaskRules.apply(tasks, TaskFilter.ALL, TaskSort.PRIORITY, null, CLOCK)));
    }

    // ---- Search

    @Test
    public void search_caseAndAccentInsensitive_titleOrDescription() {
        TaskEntity a = task(1, "Làm bài tập Đại số", null, TaskStatus.TODO, TaskPriority.NORMAL);
        TaskEntity b = task(2, "Nộp báo cáo", null, TaskStatus.TODO, TaskPriority.NORMAL);
        b.description = "Môn Vật lý đại cương";
        TaskEntity c = task(3, "Đọc sách", null, TaskStatus.TODO, TaskPriority.NORMAL);
        List<TaskEntity> all = Arrays.asList(a, b, c);
        // Mọi từ khóa phải khớp: "dai so" chỉ có ở task 1.
        assertEquals(Arrays.asList(1L), ids(TaskRules.apply(all, TaskFilter.ALL, TaskSort.DEADLINE, "DAI SO", CLOCK)));
        // "đại" khớp tiêu đề task 1 và mô tả task 2.
        assertEquals(Arrays.asList(1L, 2L), ids(TaskRules.apply(all, TaskFilter.ALL, TaskSort.DEADLINE, "đại", CLOCK)));
        assertTrue(TaskRules.apply(all, TaskFilter.ALL, TaskSort.DEADLINE, "hoá học", CLOCK).isEmpty());
    }
}
