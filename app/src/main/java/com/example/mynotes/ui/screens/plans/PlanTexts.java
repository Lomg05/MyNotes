package com.example.mynotes.ui.screens.plans;

import android.content.Context;

import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.domain.model.PlanProgress;
import com.example.mynotes.ui.common.Formatters;

final class PlanTexts {

    private PlanTexts() {
    }

    static String dates(Context c, PlanEntity plan) {
        String start = Formatters.epochDay(plan.startDate);
        String end = Formatters.epochDay(plan.endDate);
        if (start != null && end != null) return c.getString(R.string.plan_dates_range, start, end);
        if (start != null) return c.getString(R.string.plan_dates_from, start);
        if (end != null) return c.getString(R.string.plan_dates_until, end);
        return c.getString(R.string.plan_no_dates);
    }

    static String progress(Context c, PlanProgress progress) {
        return c.getString(R.string.plan_progress, progress.done, progress.total, progress.percent);
    }
}
