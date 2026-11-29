package com.example.mynotes.domain.model;

import com.example.mynotes.data.local.entity.PlanEntity;

import java.util.Objects;

public final class PlanWithProgress {
    public final PlanEntity plan;
    public final PlanProgress progress;

    public PlanWithProgress(PlanEntity plan, PlanProgress progress) {
        this.plan = plan;
        this.progress = progress;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlanWithProgress)) return false;
        PlanWithProgress p = (PlanWithProgress) o;
        return plan.equals(p.plan) && progress.equals(p.progress);
    }

    @Override
    public int hashCode() {
        return Objects.hash(plan, progress);
    }
}
