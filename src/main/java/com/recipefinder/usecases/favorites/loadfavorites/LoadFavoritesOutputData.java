package com.recipefinder.usecases.favorites.loadfavorites;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import java.util.Objects;
import java.util.Set;

/** Result of loading an account's saved recipes. */
public record LoadFavoritesOutputData(
        UserId userId,
        Set<RecipeKey> recipeKeys,
        boolean success,
        String message) {

    public LoadFavoritesOutputData {
        recipeKeys = Set.copyOf(Objects.requireNonNull(recipeKeys, "recipeKeys"));
    }

    public static LoadFavoritesOutputData success(UserId userId, Set<RecipeKey> recipeKeys) {
        return new LoadFavoritesOutputData(
                userId, recipeKeys, true, "Favorites loaded successfully.");
    }

    public static LoadFavoritesOutputData failure(UserId userId, String message) {
        return new LoadFavoritesOutputData(userId, Set.of(), false, message);
    }
}
