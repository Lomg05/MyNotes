package com.example.mynotes.domain.model;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.PlanEntity;

import java.util.Objects;

public final class PlanDraft {
    public long id;
    public String name = "";
    public String goal = "";
    @Nullable public Long startDate;
    @Nullable public Long endDate;

    public static PlanDraft from(PlanEntity p) {
        PlanDraft d = new PlanDraft();
        d.id = p.id;
        d.name = p.name;
        d.goal = p.goal;
        d.startDate = p.startDate;
        d.endDate = p.endDate;
        return d;
    }

    public PlanDraft copy() {
        PlanDraft d = new PlanDraft();
        d.id = id;
        d.name = name;
        d.goal = goal;
        d.startDate = startDate;
        d.endDate = endDate;
        return d;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlanDraft)) return false;
        PlanDraft d = (PlanDraft) o;
        return id == d.id && Objects.equals(name, d.name) && Objects.equals(goal, d.goal)
                && Objects.equals(startDate, d.startDate) && Objects.equals(endDate, d.endDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, goal, startDate, endDate);
    }
}
