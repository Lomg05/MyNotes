package com.example.mynotes.ui.common;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.mynotes.R;

/** Tiện ích điều hướng và tiêu đề toolbar cho Fragment. */
public final class Screens {
    public static final String ARG_NOTE_ID = "noteId";
    public static final String ARG_TASK_ID = "taskId";
    public static final String ARG_EVENT_ID = "eventId";
    public static final String ARG_PLAN_ID = "planId";
    public static final String ARG_START_AT = "startAt";

    private Screens() {
    }

    public static NavController nav(Fragment fragment) {
        return NavHostFragment.findNavController(fragment);
    }

    public static void setTitle(Fragment fragment, @StringRes int title) {
        if (fragment.getActivity() instanceof AppCompatActivity) {
            ActionBar bar = ((AppCompatActivity) fragment.getActivity()).getSupportActionBar();
            if (bar != null) bar.setTitle(title);
        }
    }

    public static long argLong(Fragment fragment, String key) {
        Bundle args = fragment.getArguments();
        return args == null ? 0L : args.getLong(key, 0L);
    }

    private static void navigate(Fragment fragment, @IdRes int destination, Bundle args) {
        NavController nav = nav(fragment);
        if (nav.getCurrentDestination() != null && nav.getCurrentDestination().getId() == destination) {
            return;
        }
        nav.navigate(destination, args);
    }

    private static Bundle longArg(String key, long value) {
        Bundle b = new Bundle();
        b.putLong(key, value);
        return b;
    }

    public static void openNote(Fragment f, long noteId) {
        navigate(f, R.id.noteEditorFragment, longArg(ARG_NOTE_ID, noteId));
    }

    public static void openTask(Fragment f, long taskId) {
        navigate(f, R.id.taskEditorFragment, longArg(ARG_TASK_ID, taskId));
    }

    public static void newTaskInPlan(Fragment f, long planId) {
        Bundle b = longArg(ARG_TASK_ID, 0L);
        b.putLong(ARG_PLAN_ID, planId);
        navigate(f, R.id.taskEditorFragment, b);
    }

    public static void openEvent(Fragment f, long eventId) {
        navigate(f, R.id.eventEditorFragment, longArg(ARG_EVENT_ID, eventId));
    }

    public static void newEventAt(Fragment f, long startAt) {
        Bundle b = longArg(ARG_EVENT_ID, 0L);
        b.putLong(ARG_START_AT, startAt);
        navigate(f, R.id.eventEditorFragment, b);
    }

    public static void openPlanEditor(Fragment f, long planId) {
        navigate(f, R.id.planEditorFragment, longArg(ARG_PLAN_ID, planId));
    }

    public static void openPlanDetail(Fragment f, long planId) {
        navigate(f, R.id.planDetailFragment, longArg(ARG_PLAN_ID, planId));
    }

    public static void open(Fragment f, @IdRes int destination) {
        navigate(f, destination, null);
    }
}
