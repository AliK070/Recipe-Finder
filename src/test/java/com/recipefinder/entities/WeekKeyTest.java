package com.recipefinder.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Tests the identity and Monday-to-Sunday boundaries of a planning week. */
class WeekKeyTest {

    private static final UserId USER = new UserId("user-a");
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);

    @Test
    void includesAllSevenDatesAcrossYearBoundary() {
        WeekKey key = new WeekKey(USER, MONDAY);

        for (int offset = 0; offset < 7; offset++) {
            assertTrue(key.contains(MONDAY.plusDays(offset)));
        }
    }

    @Test
    void excludesDatesBeforeAndAfterTheWeek() {
        WeekKey key = new WeekKey(USER, MONDAY);

        assertFalse(key.contains(MONDAY.minusDays(1)));
        assertFalse(key.contains(MONDAY.plusDays(7)));
    }

    @Test
    void rejectsAWeekThatDoesNotStartOnMonday() {
        assertThrows(IllegalArgumentException.class,
                () -> new WeekKey(USER, MONDAY.plusDays(1)));
    }

    @Test
    void identifiesPlansByBothUserAndWeek() {
        WeekKey key = new WeekKey(USER, MONDAY);

        assertEquals(key, new WeekKey(new UserId("user-a"), MONDAY));
        assertNotEquals(key, new WeekKey(new UserId("user-b"), MONDAY));
        assertNotEquals(key, new WeekKey(USER, MONDAY.plusWeeks(1)));
    }

    @Test
    void rejectsMissingUserOrWeekStart() {
        assertThrows(NullPointerException.class,
                () -> new WeekKey(null, MONDAY));

        assertThrows(NullPointerException.class,
                () -> new WeekKey(USER, null));
    }
}