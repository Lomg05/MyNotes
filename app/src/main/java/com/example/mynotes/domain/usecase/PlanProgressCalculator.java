package com.example.mynotes.domain.usecase;

import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.PlanProgress;
import com.example.mynotes.domain.model.PlanWithProgress;
import com.example.mynotes.domain.model.TaskStatus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** progress = done / total * 100 (làm tròn xuống); total = 0 → 0%. */
public final class PlanProgressCalculator {

    private PlanProgressCalculator() {
    }

    public static int percent(int done, int total) {
        if (total <= 0) {
            return 0;
        }
        return (int) ((done * 100L) / total);
    }

    public static PlanProgress of(Collection<TaskEntity> tasks) {
        int done = 0;
        for (TaskEntity task : tasks) {
            if (task.status == TaskStatus.DONE) done++;
        }
        return new PlanProgress(done, tasks.size(), percent(done, tasks.size()));
    }

    public static List<PlanWithProgress> combine(List<PlanEntity> plans, List<TaskEntity> tasks) {
        Map<Long, List<TaskEntity>> byPlan = new HashMap<>();
        for (TaskEntity task : tasks) {
            if (task.planId == null) continue;
            List<TaskEntity> list = byPlan.get(task.planId);
            if (list == null) {
                list = new ArrayList<>();
                byPlan.put(task.planId, list);
            }
            list.add(task);
        }
        List<PlanWithProgress> result = new ArrayList<>();
        for (PlanEntity plan : plans) {
            List<TaskEntity> planTasks = byPlan.get(plan.id);
            result.add(new PlanWithProgress(plan,
                    planTasks == null ? PlanProgress.EMPTY : of(planTasks)));
        }
        return result;
    }
}
