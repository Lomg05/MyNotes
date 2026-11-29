package com.example.mynotes.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.domain.validation.Validators;

import org.junit.Test;

public class ValidatorsTest {

    // ---- Tiêu đề trống

    @Test
    public void title_blankOrWhitespace_isInvalid() {
        for (String blank : new String[]{null, "", "   ", "\n\t "}) {
            ValidationResult r = Validators.validateTitle(blank);
            assertFalse("'" + blank + "' phải không hợp lệ", r.isValid());
            assertEquals(ValidationError.TITLE_BLANK, r.get(ValidationResult.FIELD_TITLE));
        }
    }

    @Test
    public void title_withText_isValid_andCleanTrims() {
        assertTrue(Validators.validateTitle("  Ôn tập chương 1 ").isValid());
        assertEquals("Ôn tập chương 1", Validators.clean("  Ôn tập chương 1 "));
    }

    @Test
    public void subjectName_blank_isInvalid() {
        assertEquals(ValidationError.NAME_BLANK,
                Validators.validateSubjectName(" ").get(ValidationResult.FIELD_NAME));
        assertTrue(Validators.validateSubjectName("Toán").isValid());
    }

    // ---- Event startAt < endAt

    @Test
    public void event_endBeforeStart_isInvalid() {
        ValidationResult r = Validators.validateEvent("Học nhóm", 2000, 1000);
        assertEquals(ValidationError.END_NOT_AFTER_START, r.get(ValidationResult.FIELD_END));
    }

    @Test
    public void event_endEqualsStart_isInvalid() {
        assertFalse(Validators.validateEvent("Học nhóm", 1000, 1000).isValid());
    }

    @Test
    public void event_startBeforeEnd_isValid() {
        assertTrue(Validators.validateEvent("Học nhóm", 1000, 1001).isValid());
    }

    @Test
    public void event_blankTitleAndBadTimes_reportsBoth() {
        ValidationResult r = Validators.validateEvent(" ", 5, 1);
        assertEquals(ValidationError.TITLE_BLANK, r.get(ValidationResult.FIELD_TITLE));
        assertEquals(ValidationError.END_NOT_AFTER_START, r.get(ValidationResult.FIELD_END));
    }

    // ---- Plan

    @Test
    public void plan_endBeforeStart_isInvalid_butSameDayIsValid() {
        assertEquals(ValidationError.PLAN_END_BEFORE_START,
                Validators.validatePlan("Ôn thi", 10L, 9L).get(ValidationResult.FIELD_END));
        assertTrue(Validators.validatePlan("Ôn thi", 10L, 10L).isValid());
        assertTrue(Validators.validatePlan("Ôn thi", null, 9L).isValid());
        assertEquals(ValidationError.NAME_BLANK,
                Validators.validatePlan("", null, null).get(ValidationResult.FIELD_NAME));
    }

    // ---- Reminder target

    @Test
    public void reminder_targetMissing_isInvalid() {
        ValidationResult r = Validators.validateReminder(false, 5000L, 1000);
        assertEquals(ValidationError.REMINDER_TARGET_NOT_FOUND, r.get(ValidationResult.FIELD_REMINDER));
    }

    @Test
    public void reminder_noTime_isInvalid() {
        assertEquals(ValidationError.REMINDER_NEEDS_TIME,
                Validators.validateReminder(true, null, 1000).get(ValidationResult.FIELD_REMINDER));
    }

    @Test
    public void reminder_inPastOrNow_isInvalid() {
        assertEquals(ValidationError.REMINDER_IN_PAST,
                Validators.validateReminder(true, 1000L, 1000).get(ValidationResult.FIELD_REMINDER));
        assertEquals(ValidationError.REMINDER_IN_PAST,
                Validators.validateReminder(true, 999L, 1000).get(ValidationResult.FIELD_REMINDER));
    }

    @Test
    public void reminder_futureWithTarget_isValid() {
        ValidationResult r = Validators.validateReminder(true, 1001L, 1000);
        assertTrue(r.isValid());
        assertNull(r.get(ValidationResult.FIELD_REMINDER));
    }
}
