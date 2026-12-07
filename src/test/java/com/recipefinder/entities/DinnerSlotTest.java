package com.recipefinder.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the recipe and serving-count rules for a planned dinner. */
class DinnerSlotTest {

    private static final RecipeKey RECIPE =
            new RecipeKey("themealdb", "52795");

    @ParameterizedTest
    @ValueSource(ints = {1, 12})
    void acceptsServingCountBoundaries(int servings) {
        DinnerSlot dinner = new DinnerSlot(RECIPE, servings);

        assertEquals(RECIPE, dinner.recipeKey());
        assertEquals(servings, dinner.numServings());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 13})
    void rejectsServingCountsOutsideTheAllowedRange(int servings) {
        assertThrows(IllegalArgumentException.class,
                () -> new DinnerSlot(RECIPE, servings));
    }

    @Test
    void rejectsAMissingRecipeKey() {
        assertThrows(NullPointerException.class,
                () -> new DinnerSlot(null, 2));
    }
}