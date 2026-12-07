package com.recipefinder.entities;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoriteCollectionTest {

    private static final UserId USER_ID = new UserId("user-1");
    private static final RecipeKey FIRST_RECIPE = new RecipeKey("themealdb", "101");
    private static final RecipeKey SECOND_RECIPE = new RecipeKey("themealdb", "202");

    @Test
    void copiesTheInputSetAndExposesAnImmutableSet() {
        Set<RecipeKey> input = new HashSet<>(Set.of(FIRST_RECIPE));

        FavoriteCollection collection = new FavoriteCollection(USER_ID, input);
        input.add(SECOND_RECIPE);

        assertEquals(Set.of(FIRST_RECIPE), collection.recipeKeys());
        assertThrows(UnsupportedOperationException.class,
                () -> collection.recipeKeys().add(SECOND_RECIPE));
    }

    @Test
    void addingRecipeReturnsUpdatedCollectionWithoutChangingOriginal() {
        FavoriteCollection original = new FavoriteCollection(USER_ID, Set.of(FIRST_RECIPE));

        FavoriteCollection updated = original.add(SECOND_RECIPE);

        assertEquals(Set.of(FIRST_RECIPE), original.recipeKeys());
        assertEquals(Set.of(FIRST_RECIPE, SECOND_RECIPE), updated.recipeKeys());
        assertTrue(updated.contains(SECOND_RECIPE));
    }

    @Test
    void addingDuplicateAndRemovingMissingRecipeAreSafeNoOps() {
        FavoriteCollection original = new FavoriteCollection(USER_ID, Set.of(FIRST_RECIPE));

        assertEquals(original, original.add(FIRST_RECIPE));
        assertEquals(original, original.remove(SECOND_RECIPE));
    }

    @Test
    void removingSavedRecipeReturnsUpdatedCollectionWithoutChangingOriginal() {
        FavoriteCollection original = new FavoriteCollection(
                USER_ID, Set.of(FIRST_RECIPE, SECOND_RECIPE));

        FavoriteCollection updated = original.remove(FIRST_RECIPE);

        assertEquals(Set.of(FIRST_RECIPE, SECOND_RECIPE), original.recipeKeys());
        assertEquals(Set.of(SECOND_RECIPE), updated.recipeKeys());
        assertFalse(updated.contains(FIRST_RECIPE));
    }

    @Test
    void rejectsNullUserIdSetAndRecipeKey() {
        assertThrows(NullPointerException.class,
                () -> new FavoriteCollection(null, Set.of()));
        assertThrows(NullPointerException.class,
                () -> new FavoriteCollection(USER_ID, null));
        FavoriteCollection collection = new FavoriteCollection(USER_ID, Set.of());
        assertThrows(NullPointerException.class, () -> collection.contains(null));
        assertThrows(NullPointerException.class, () -> collection.add(null));
        assertThrows(NullPointerException.class, () -> collection.remove(null));
    }
}
