package com.example.mynotes.domain.model;

import java.util.Objects;

/** Tiến độ kế hoạch – dữ liệu dẫn xuất, không lưu vào database. */
public final class PlanProgress {
    public static final PlanProgress EMPTY = new PlanProgress(0, 0, 0);

    public final int done;
    public final int total;
    public final int percent;

    public PlanProgress(int done, int total, int percent) {
        this.done = done;
        this.total = total;
        this.percent = percent;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlanProgress)) return false;
        PlanProgress p = (PlanProgress) o;
        return done == p.done && total == p.total && percent == p.percent;
    }

    @Override
    public int hashCode() {
        return Objects.hash(done, total, percent);
    }
}
