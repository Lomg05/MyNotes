package com.example.mynotes.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

import java.util.Objects;

@Entity(tableName = "tasks",
        foreignKeys = {
                @ForeignKey(entity = SubjectEntity.class, parentColumns = "id",
                        childColumns = "subjectId", onDelete = ForeignKey.SET_NULL),
                @ForeignKey(entity = PlanEntity.class, parentColumns = "id",
                        childColumns = "planId", onDelete = ForeignKey.SET_NULL)
        },
        indices = {@Index("subjectId"), @Index("planId"), @Index("dueAt")})
public class TaskEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    @NonNull
    public String description = "";

    @Nullable
    public Long dueAt;

    @NonNull
    public TaskPriority priority = TaskPriority.NORMAL;

    @NonNull
    public TaskStatus status = TaskStatus.TODO;

    @Nullable
    public Long subjectId;

    /** Một task thuộc tối đa một Plan. */
    @Nullable
    public Long planId;

    public long createdAt;

    public long updatedAt;

    public boolean isDone() {
        return status == TaskStatus.DONE;
    }

    public TaskEntity copy() {
        TaskEntity c = new TaskEntity();
        c.id = id;
        c.title = title;
        c.description = description;
        c.dueAt = dueAt;
        c.priority = priority;
        c.status = status;
        c.subjectId = subjectId;
        c.planId = planId;
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskEntity)) return false;
        TaskEntity that = (TaskEntity) o;
        return id == that.id && createdAt == that.createdAt && updatedAt == that.updatedAt
                && title.equals(that.title) && description.equals(that.description)
                && Objects.equals(dueAt, that.dueAt) && priority == that.priority
                && status == that.status && Objects.equals(subjectId, that.subjectId)
                && Objects.equals(planId, that.planId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, dueAt, priority, status, subjectId, planId,
                createdAt, updatedAt);
    }
}
