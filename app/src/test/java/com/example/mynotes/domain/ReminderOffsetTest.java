package com.example.mynotes.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.mynotes.domain.model.ReminderOffset;

import org.junit.Test;

public class ReminderOffsetTest {

    @Test
    public void remindAt_subtractsOffsetFromTarget() {
        long target = 10_000_000L;
        assertEquals(Long.valueOf(target), ReminderOffset.AT_TIME.remindAt(target));
        assertEquals(Long.valueOf(target - 15 * 60_000L), ReminderOffset.MINUTES_15.remindAt(target));
        assertEquals(Long.valueOf(target - 24 * 3_600_000L), ReminderOffset.DAYS_1.remindAt(target));
    }

    @Test
    public void remindAt_nullWhenNoneOrNoTarget() {
        assertNull(ReminderOffset.NONE.remindAt(1000L));
        assertNull(ReminderOffset.HOURS_1.remindAt(null));
    }

    @Test
    public void fromDifference_roundTrips() {
        long target = 50_000_000L;
        for (ReminderOffset offset : ReminderOffset.values()) {
            assertEquals(offset, ReminderOffset.fromDifference(target, offset.remindAt(target)));
        }
        assertEquals(ReminderOffset.NONE, ReminderOffset.fromDifference(target, target - 7));
    }
}
