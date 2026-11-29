package com.example.mynotes.domain;

import static com.example.mynotes.testutil.Fixtures.plan;
import static com.example.mynotes.testutil.Fixtures.task;
import static org.junit.Assert.assertEquals;

import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.PlanProgress;
import com.example.mynotes.domain.model.PlanWithProgress;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.usecase.PlanProgressCalculator;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PlanProgressTest {

    @Test
    public void empty_isZeroPercent() {
        PlanProgress p = PlanProgressCalculator.of(Collections.emptyList());
        assertEquals(0, p.total);
        assertEquals(0, p.done);
        assertEquals(0, p.percent);
        assertEquals(0, PlanProgressCalculator.percent(0, 0));
    }

    @Test
    public void partial_isDoneOverTotal_roundedDown() {
        PlanProgress p = PlanProgressCalculator.of(Arrays.asList(
                task(1, null, TaskStatus.DONE),
                task(2, null, TaskStatus.IN_PROGRESS),
                task(3, null, TaskStatus.TODO)));
        assertEquals(1, p.done);
        assertEquals(3, p.total);
        assertEquals(33, p.percent);
        assertEquals(66, PlanProgressCalculator.percent(2, 3));
        assertEquals(50, PlanProgressCalculator.percent(1, 2));
    }

    @Test
    public void allDone_isHundred() {
        PlanProgress p = PlanProgressCalculator.of(Arrays.asList(
                task(1, null, TaskStatus.DONE),
                task(2, null, TaskStatus.DONE)));
        assertEquals(100, p.percent);
    }

    @Test
    public void combine_groupsTasksByPlan_andIgnoresIndependentTasks() {
        TaskEntity a = task(1, null, TaskStatus.DONE);
        a.planId = 10L;
        TaskEntity b = task(2, null, TaskStatus.TODO);
        b.planId = 10L;
        TaskEntity independent = task(3, null, TaskStatus.DONE);
        List<PlanWithProgress> result = PlanProgressCalculator.combine(
                Arrays.asList(plan(10, "Ôn thi", null, null), plan(20, "Trống", null, null)),
                Arrays.asList(a, b, independent));
        assertEquals(50, result.get(0).progress.percent);
        assertEquals(2, result.get(0).progress.total);
        assertEquals(0, result.get(1).progress.percent);
        assertEquals(0, result.get(1).progress.total);
    }
}
