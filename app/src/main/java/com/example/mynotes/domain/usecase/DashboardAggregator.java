package com.example.mynotes.domain.usecase;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.DashboardSummary;
import com.example.mynotes.domain.model.PlanWithProgress;
import com.example.mynotes.domain.model.TaskSort;
import com.example.mynotes.domain.model.TaskStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Tổng hợp Trang chủ:
 * <ul>
 *   <li>Việc hôm nay: chưa DONE, hạn trong hôm nay và chưa qua giờ (đã qua giờ thì vào "Quá hạn").</li>
 *   <li>Quá hạn: dueAt &lt; now và chưa DONE.</li>
 *   <li>Sự kiện sắp tới: đang diễn ra hoặc chưa bắt đầu.</li>
 *   <li>Kế hoạch đang chạy: hôm nay nằm trong [startDate, endDate] (ngày trống = không giới hạn).</li>
 *   <li>Ghi chú gần đây: chưa lưu trữ, mới cập nhật nhất.</li>
 * </ul>
 */
public final class DashboardAggregator {

    private DashboardAggregator() {
    }

    public static DashboardSummary build(List<NoteEntity> notes, List<TaskEntity> tasks,
                                         List<EventEntity> events, List<PlanEntity> plans,
                                         Clock clock, int limit) {
        long now = clock.millis();
        LocalDate today = LocalDate.now(clock);

        List<TaskEntity> todayTasks = new ArrayList<>();
        List<TaskEntity> overdueTasks = new ArrayList<>();
        for (TaskEntity task : tasks) {
            if (task.status == TaskStatus.DONE) continue;
            if (TaskRules.isOverdue(task, now)) {
                overdueTasks.add(task);
            } else if (TaskRules.isDueOn(task, today, clock.getZone())) {
                todayTasks.add(task);
            }
        }
        todayTasks.sort(TaskRules.comparator(TaskSort.DEADLINE));
        overdueTasks.sort(TaskRules.comparator(TaskSort.DEADLINE));

        List<EventEntity> upcoming = new ArrayList<>();
        for (EventEntity event : events) {
            if (event.endAt > now) upcoming.add(event);
        }
        upcoming.sort((a, b) -> Long.compare(a.startAt, b.startAt));

        List<PlanEntity> running = new ArrayList<>();
        long todayDay = today.toEpochDay();
        for (PlanEntity plan : plans) {
            boolean started = plan.startDate == null || plan.startDate <= todayDay;
            boolean notEnded = plan.endDate == null || plan.endDate >= todayDay;
            if (started && notEnded) running.add(plan);
        }
        running.sort((a, b) -> {
            if (a.endDate == null && b.endDate == null) return Long.compare(b.updatedAt, a.updatedAt);
            if (a.endDate == null) return 1;
            if (b.endDate == null) return -1;
            return Long.compare(a.endDate, b.endDate);
        });
        List<PlanWithProgress> activePlans = PlanProgressCalculator.combine(running, tasks);

        List<NoteEntity> recent = new ArrayList<>();
        for (NoteEntity note : notes) {
            if (!note.isArchived()) recent.add(note);
        }
        recent.sort(NoteSearch.NEWEST_FIRST);

        return new DashboardSummary(
                take(todayTasks, limit), todayTasks.size(),
                take(overdueTasks, limit), overdueTasks.size(),
                take(upcoming, limit),
                take(activePlans, limit),
                take(recent, limit));
    }

    private static <T> List<T> take(List<T> list, int limit) {
        return list.size() <= limit ? list : new ArrayList<>(list.subList(0, limit));
    }
}
