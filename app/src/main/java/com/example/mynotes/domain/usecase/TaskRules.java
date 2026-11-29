package com.example.mynotes.domain.usecase;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.TaskFilter;
import com.example.mynotes.domain.model.TaskSort;
import com.example.mynotes.domain.model.TaskStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Quy tắc dẫn xuất cho Task: quá hạn, lọc, sắp xếp, tìm kiếm. */
public final class TaskRules {

    private TaskRules() {
    }

    /** Quá hạn = có hạn chót, hạn chót &lt; now và chưa DONE. Không lưu vào database. */
    public static boolean isOverdue(TaskEntity task, long now) {
        return task.dueAt != null && task.dueAt < now && task.status != TaskStatus.DONE;
    }

    public static boolean isDueOn(TaskEntity task, LocalDate day, ZoneId zone) {
        return task.dueAt != null && toDate(task.dueAt, zone).equals(day);
    }

    public static boolean matches(TaskEntity task, TaskFilter filter, Clock clock) {
        LocalDate today = LocalDate.now(clock);
        ZoneId zone = clock.getZone();
        switch (filter) {
            case TODAY:
                return task.status != TaskStatus.DONE && isDueOn(task, today, zone);
            case UPCOMING:
                return task.status != TaskStatus.DONE && task.dueAt != null
                        && toDate(task.dueAt, zone).isAfter(today);
            case OVERDUE:
                return isOverdue(task, clock.millis());
            case COMPLETED:
                return task.status == TaskStatus.DONE;
            case ALL:
            default:
                return true;
        }
    }

    public static List<TaskEntity> apply(List<TaskEntity> tasks, TaskFilter filter, TaskSort sort,
                                         @Nullable String query, Clock clock) {
        List<String> keywords = TextMatcher.keywords(query);
        List<TaskEntity> result = new ArrayList<>();
        for (TaskEntity task : tasks) {
            if (!matches(task, filter, clock)) continue;
            if (!TextMatcher.matchesAll(task.title + "\n" + task.description, keywords)) continue;
            result.add(task);
        }
        result.sort(comparator(sort));
        return result;
    }

    /** Task chưa xong lên trước; sau đó theo hạn chót hoặc mức ưu tiên. */
    public static Comparator<TaskEntity> comparator(TaskSort sort) {
        Comparator<TaskEntity> doneLast = (a, b) -> Boolean.compare(a.isDone(), b.isDone());
        Comparator<TaskEntity> byDue = (a, b) -> {
            if (a.dueAt == null && b.dueAt == null) return 0;
            if (a.dueAt == null) return 1;
            if (b.dueAt == null) return -1;
            return Long.compare(a.dueAt, b.dueAt);
        };
        Comparator<TaskEntity> byPriority = (a, b) -> Integer.compare(b.priority.ordinal(), a.priority.ordinal());
        Comparator<TaskEntity> byId = (a, b) -> Long.compare(a.id, b.id);
        if (sort == TaskSort.PRIORITY) {
            return doneLast.thenComparing(byPriority).thenComparing(byDue).thenComparing(byId);
        }
        return doneLast.thenComparing(byDue).thenComparing(byPriority).thenComparing(byId);
    }

    private static LocalDate toDate(long millis, ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
    }
}
