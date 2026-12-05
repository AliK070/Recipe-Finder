package com.recipefinder.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests weekly assignments, preservation of other dates, and immutability. */
class MealPlanTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);

    private static final WeekKey WEEK =
            new WeekKey(new UserId("user-a"), MONDAY);

    private static final DinnerSlot FIRST_DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52795"), 2);

    private static final DinnerSlot SECOND_DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52772"), 4);

    @Test
    void newPlanHasNoAssignments() {
        MealPlan plan = new MealPlan(WEEK);

        assertTrue(plan.getDinners().isEmpty());
        assertTrue(plan.getDinner(MONDAY).isEmpty());
    }

    @Test
    void assigningDinnerPreservesOtherDatesAndTheOriginalPlan() {
        MealPlan original = new MealPlan(WEEK)
                .withDinner(TUESDAY, SECOND_DINNER);

        MealPlan updated = original.withDinner(MONDAY, FIRST_DINNER);

        assertEquals(FIRST_DINNER,
                updated.getDinner(MONDAY).orElseThrow());

        assertEquals(SECOND_DINNER,
                updated.getDinner(TUESDAY).orElseThrow());

        assertEquals(2, updated.getDinners().size());

        assertTrue(original.getDinner(MONDAY).isEmpty());

        assertEquals(SECOND_DINNER,
                original.getDinner(TUESDAY).orElseThrow());
    }

    @Test
    void replacingDinnerKeepsOneAssignmentPerDate() {
        MealPlan original = new MealPlan(WEEK)
                .withDinner(MONDAY, FIRST_DINNER)
                .withDinner(TUESDAY, SECOND_DINNER);

        MealPlan updated = original.withDinner(MONDAY, SECOND_DINNER);

        assertEquals(SECOND_DINNER,
                updated.getDinner(MONDAY).orElseThrow());

        assertEquals(SECOND_DINNER,
                updated.getDinner(TUESDAY).orElseThrow());

        assertEquals(2, updated.getDinners().size());

        assertEquals(FIRST_DINNER,
                original.getDinner(MONDAY).orElseThrow());
    }

    @Test
    void removingDinnerPreservesOtherDatesAndTheOriginalPlan() {
        MealPlan original = new MealPlan(WEEK)
                .withDinner(MONDAY, FIRST_DINNER)
                .withDinner(TUESDAY, SECOND_DINNER);

        MealPlan updated = original.withoutDinner(MONDAY);

        assertTrue(updated.getDinner(MONDAY).isEmpty());

        assertEquals(SECOND_DINNER,
                updated.getDinner(TUESDAY).orElseThrow());

        assertEquals(1, updated.getDinners().size());

        assertEquals(FIRST_DINNER,
                original.getDinner(MONDAY).orElseThrow());
    }

    @Test
    void removingAnEmptyDatePreservesExistingDinners() {
        MealPlan original = new MealPlan(WEEK)
                .withDinner(TUESDAY, SECOND_DINNER);

        MealPlan updated = original.withoutDinner(MONDAY);

        assertEquals(original.getDinners(), updated.getDinners());
    }

    @Test
    void rejectsOperationsOnDatesOutsideItsWeek() {
        MealPlan plan = new MealPlan(WEEK);

        for (LocalDate date :
                List.of(MONDAY.minusDays(1), MONDAY.plusDays(7))) {

            assertThrows(IllegalArgumentException.class,
                    () -> plan.withDinner(date, FIRST_DINNER));

            assertThrows(IllegalArgumentException.class,
                    () -> plan.withoutDinner(date));

            assertThrows(IllegalArgumentException.class,
                    () -> plan.getDinner(date));
        }
    }

    @Test
    void constructorRejectsAssignmentsOutsideItsWeek() {
        Map<LocalDate, DinnerSlot> dinners =
                Map.of(MONDAY.plusDays(7), FIRST_DINNER);

        assertThrows(IllegalArgumentException.class,
                () -> new MealPlan(WEEK, dinners));
    }

    @Test
    void changingTheInputMapCannotChangeThePlan() {
        Map<LocalDate, DinnerSlot> dinners = new HashMap<>();
        dinners.put(MONDAY, FIRST_DINNER);

        MealPlan plan = new MealPlan(WEEK, dinners);

        dinners.clear();
        dinners.put(TUESDAY, SECOND_DINNER);

        assertEquals(FIRST_DINNER,
                plan.getDinner(MONDAY).orElseThrow());

        assertTrue(plan.getDinner(TUESDAY).isEmpty());
        assertEquals(1, plan.getDinners().size());
    }

    @Test
    void returnedAssignmentsCannotBeUsedToModifyThePlan() {
        MealPlan plan = new MealPlan(WEEK)
                .withDinner(MONDAY, FIRST_DINNER);

        assertThrows(UnsupportedOperationException.class,
                () -> plan.getDinners().put(TUESDAY, SECOND_DINNER));

        assertEquals(FIRST_DINNER,
                plan.getDinner(MONDAY).orElseThrow());

        assertTrue(plan.getDinner(TUESDAY).isEmpty());
    }
}