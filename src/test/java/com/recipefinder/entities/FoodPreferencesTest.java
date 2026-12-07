package com.recipefinder.entities;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoodPreferencesTest {

    @Test
    void defaultsToNoRestrictionsOrPreferences() {
        FoodPreferences defaults = FoodPreferences.defaults();

        assertEquals(DietaryType.NONE, defaults.dietaryType());
        assertTrue(defaults.excludedAllergens().isEmpty());
        assertTrue(defaults.excludedIngredients().isEmpty());
        assertTrue(defaults.preferredCuisines().isEmpty());
        assertTrue(defaults.preferredCategories().isEmpty());
    }

    @Test
    void copiesInputSetsAndExposesImmutableValues() {
        Set<Allergen> allergens = EnumSet.of(Allergen.PEANUTS);
        Set<Ingredient> ingredients = new HashSet<>(Set.of(new Ingredient("pork")));
        Set<String> cuisines = new HashSet<>(Set.of("Thai"));
        Set<String> categories = new HashSet<>(Set.of("Curry"));

        FoodPreferences preferences = new FoodPreferences(
                DietaryType.VEGETARIAN, allergens, ingredients, cuisines, categories);
        allergens.add(Allergen.SESAME);
        ingredients.add(new Ingredient("beef"));
        cuisines.add("Italian");
        categories.add("Pasta");

        assertEquals(Set.of(Allergen.PEANUTS), preferences.excludedAllergens());
        assertEquals(Set.of(new Ingredient("pork")), preferences.excludedIngredients());
        assertEquals(Set.of("Thai"), preferences.preferredCuisines());
        assertEquals(Set.of("Curry"), preferences.preferredCategories());
        assertThrows(UnsupportedOperationException.class,
                () -> preferences.preferredCuisines().add("Italian"));
        assertThrows(UnsupportedOperationException.class,
                () -> preferences.excludedAllergens().add(Allergen.SESAME));
    }

    @Test
    void rejectsNullDietaryTypeOrPreferenceSets() {
        assertThrows(NullPointerException.class,
                () -> new FoodPreferences(null, Set.of(), Set.of(), Set.of(), Set.of()));
        assertThrows(NullPointerException.class,
                () -> new FoodPreferences(DietaryType.NONE, null, Set.of(), Set.of(), Set.of()));
        assertThrows(NullPointerException.class,
                () -> new FoodPreferences(DietaryType.NONE, Set.of(), null, Set.of(), Set.of()));
        assertThrows(NullPointerException.class,
                () -> new FoodPreferences(DietaryType.NONE, Set.of(), Set.of(), null, Set.of()));
        assertThrows(NullPointerException.class,
                () -> new FoodPreferences(DietaryType.NONE, Set.of(), Set.of(), Set.of(), null));
    }
}
