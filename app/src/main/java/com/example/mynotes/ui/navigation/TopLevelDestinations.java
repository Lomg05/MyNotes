package com.example.mynotes.ui.navigation;

import com.example.mynotes.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Năm điểm đến cấp cao nhất của bottom navigation. Ở các màn hình này toolbar
 * không hiện nút quay lại và bottom navigation luôn hiển thị.
 */
public final class TopLevelDestinations {

    private TopLevelDestinations() {
    }

    public static Set<Integer> ids() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
                R.id.dashboardFragment,
                R.id.notesFragment,
                R.id.calendarFragment,
                R.id.tasksFragment,
                R.id.plansFragment
        )));
    }

    public static boolean isTopLevel(int destinationId) {
        return ids().contains(destinationId);
    }
}
