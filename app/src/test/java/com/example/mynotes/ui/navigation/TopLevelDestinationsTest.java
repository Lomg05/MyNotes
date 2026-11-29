package com.example.mynotes.ui.navigation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.mynotes.R;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TopLevelDestinationsTest {

    @Test
    public void bottomNavigation_hasFiveDestinationsInOrder() {
        List<Integer> expected = Arrays.asList(
                R.id.dashboardFragment,
                R.id.notesFragment,
                R.id.calendarFragment,
                R.id.tasksFragment,
                R.id.plansFragment);
        assertEquals(expected, new ArrayList<>(TopLevelDestinations.ids()));
    }

    @Test
    public void settings_isNotTopLevel() {
        assertFalse(TopLevelDestinations.isTopLevel(R.id.settingsFragment));
        assertTrue(TopLevelDestinations.isTopLevel(R.id.dashboardFragment));
    }
}
