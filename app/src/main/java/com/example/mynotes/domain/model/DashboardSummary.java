package com.example.mynotes.domain.model;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.TaskEntity;

import java.util.List;

/** Dữ liệu tổng hợp cho Trang chủ. Danh sách đã được giới hạn số phần tử; *Count là tổng thực tế. */
public final class DashboardSummary {
    public final List<TaskEntity> todayTasks;
    public final int todayCount;
    public final List<TaskEntity> overdueTasks;
    public final int overdueCount;
    public final List<EventEntity> upcomingEvents;
    public final List<PlanWithProgress> activePlans;
    public final List<NoteEntity> recentNotes;

    public DashboardSummary(List<TaskEntity> todayTasks, int todayCount,
                            List<TaskEntity> overdueTasks, int overdueCount,
                            List<EventEntity> upcomingEvents,
                            List<PlanWithProgress> activePlans,
                            List<NoteEntity> recentNotes) {
        this.todayTasks = todayTasks;
        this.todayCount = todayCount;
        this.overdueTasks = overdueTasks;
        this.overdueCount = overdueCount;
        this.upcomingEvents = upcomingEvents;
        this.activePlans = activePlans;
        this.recentNotes = recentNotes;
    }
}
