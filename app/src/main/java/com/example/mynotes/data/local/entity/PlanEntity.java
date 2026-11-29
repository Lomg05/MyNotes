package com.example.mynotes.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "plans")
public class PlanEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    @NonNull
    public String goal = "";

    /** Ngày bắt đầu dạng epochDay (LocalDate.toEpochDay), không phụ thuộc múi giờ. */
    @Nullable
    public Long startDate;

    @Nullable
    public Long endDate;

    public long createdAt;

    public long updatedAt;

    public PlanEntity copy() {
        PlanEntity c = new PlanEntity();
        c.id = id;
        c.name = name;
        c.goal = goal;
        c.startDate = startDate;
        c.endDate = endDate;
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlanEntity)) return false;
        PlanEntity that = (PlanEntity) o;
        return id == that.id && createdAt == that.createdAt && updatedAt == that.updatedAt
                && name.equals(that.name) && goal.equals(that.goal)
                && Objects.equals(startDate, that.startDate) && Objects.equals(endDate, that.endDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, goal, startDate, endDate, createdAt, updatedAt);
    }
}
