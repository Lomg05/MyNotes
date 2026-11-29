package com.example.mynotes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.espresso.ViewInteraction;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.mynotes.ui.MainActivity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Kiểm thử UI: điều hướng, empty state, validation và luồng tạo ghi chú/công việc. */
@RunWith(AndroidJUnit4.class)
public class MainActivityNavigationTest {
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        // Bắt đầu từ database trống để empty state ổn định (chạy ngoài main thread).
        AppContainer.from(context).database.clearAllTables();
        scenario = ActivityScenario.launch(MainActivity.class);
    }

    @After
    public void tearDown() {
        scenario.close();
        AppContainer.from(ApplicationProvider.getApplicationContext()).database.clearAllTables();
    }

    /** Lưu chạy trên luồng nền của app nên chờ tối đa vài giây cho UI cập nhật. */
    private static void waitUntil(ViewInteraction interaction) {
        long deadline = System.currentTimeMillis() + 5000;
        while (true) {
            try {
                interaction.check(matches(isDisplayed()));
                return;
            } catch (NoMatchingViewException | AssertionError e) {
                if (System.currentTimeMillis() > deadline) throw e;
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    @Test
    public void launch_showsDashboardSectionsWithEmptyStates() {
        onView(withText(R.string.dash_today_title)).check(matches(isDisplayed()));
        onView(withText(R.string.dash_overdue_empty)).check(matches(isDisplayed()));
        onView(withId(R.id.bottom_nav)).check(matches(isDisplayed()));
        onView(withId(R.id.action_new_note)).check(matches(isDisplayed()));
    }

    @Test
    public void bottomNavigation_switchesBetweenFiveScreens() {
        onView(withId(R.id.notesFragment)).perform(click());
        waitUntil(onView(withText(R.string.notes_empty_title)));

        onView(withId(R.id.calendarFragment)).perform(click());
        onView(withId(R.id.mode_month)).check(matches(isDisplayed()));
        waitUntil(onView(withText(R.string.calendar_empty_title)));

        onView(withId(R.id.tasksFragment)).perform(click());
        waitUntil(onView(withText(R.string.tasks_empty_title)));

        onView(withId(R.id.plansFragment)).perform(click());
        waitUntil(onView(withText(R.string.plans_empty_title)));
    }

    @Test
    public void settings_opensFromToolbar_andHidesBottomNav() {
        onView(withId(R.id.action_settings)).perform(click());
        onView(withText(R.string.settings_appearance)).check(matches(isDisplayed()));
        onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(Visibility.GONE)));

        pressBack();
        onView(withText(R.string.dash_today_title)).check(matches(isDisplayed()));
        onView(withId(R.id.bottom_nav)).check(matches(isDisplayed()));
    }

    @Test
    public void createNote_blankTitleShowsError_thenSavesAndAppearsInList() {
        onView(withId(R.id.notesFragment)).perform(click());
        onView(withId(R.id.fab_add)).perform(click());

        onView(withId(R.id.content_input)).perform(replaceText("Nội dung được giữ lại"), closeSoftKeyboard());
        onView(withId(R.id.save_button)).perform(scrollTo(), click());
        waitUntil(onView(withText(R.string.error_title_blank)));
        // Draft không mất khi validation lỗi.
        onView(withId(R.id.content_input)).check(matches(withText("Nội dung được giữ lại")));

        onView(withId(R.id.title_input)).perform(replaceText("Ghi chú kiểm thử"), closeSoftKeyboard());
        onView(withId(R.id.save_button)).perform(scrollTo(), click());

        waitUntil(onView(allOf(withId(R.id.title), withText("Ghi chú kiểm thử"))));
    }

    @Test
    public void createTask_appearsInList() {
        onView(withId(R.id.tasksFragment)).perform(click());
        onView(withId(R.id.fab_add)).perform(click());
        onView(withId(R.id.title_input)).perform(replaceText("Làm bài tập"), closeSoftKeyboard());
        onView(withId(R.id.save_button)).perform(scrollTo(), click());
        waitUntil(onView(allOf(withId(R.id.title), withText("Làm bài tập"))));
    }

    @Test
    public void subjects_openFromNotesMenu_showsEmptyStateWithAction() {
        onView(withId(R.id.notesFragment)).perform(click());
        onView(withId(R.id.action_subjects)).perform(click());
        waitUntil(onView(withText(R.string.subject_empty_title)));
        onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(Visibility.GONE)));
    }
}
