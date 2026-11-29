package com.example.mynotes.domain.model;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.TaskEntity;

import java.util.Objects;

public final class TaskDraft {
    public long id;
    public String title = "";
    public String description = "";
    @Nullable public Long dueAt;
    public TaskPriority priority = TaskPriority.NORMAL;
    public TaskStatus status = TaskStatus.TODO;
    @Nullable public Long subjectId;
    @Nullable public Long planId;

    public static TaskDraft from(TaskEntity t) {
        TaskDraft d = new TaskDraft();
        d.id = t.id;
        d.title = t.title;
        d.description = t.description;
        d.dueAt = t.dueAt;
        d.priority = t.priority;
        d.status = t.status;
        d.subjectId = t.subjectId;
        d.planId = t.planId;
        return d;
    }

    public TaskDraft copy() {
        TaskDraft d = new TaskDraft();
        d.id = id;
        d.title = title;
        d.description = description;
        d.dueAt = dueAt;
        d.priority = priority;
        d.status = status;
        d.subjectId = subjectId;
        d.planId = planId;
        return d;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskDraft)) return false;
        TaskDraft d = (TaskDraft) o;
        return id == d.id && Objects.equals(title, d.title) && Objects.equals(description, d.description)
                && Objects.equals(dueAt, d.dueAt) && priority == d.priority && status == d.status
                && Objects.equals(subjectId, d.subjectId) && Objects.equals(planId, d.planId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, dueAt, priority, status, subjectId, planId);
    }
}
