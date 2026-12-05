package com.recipefinder.usecases.favorites.loadfavorites;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Result of loading an account's saved recipes. */
public record LoadFavoritesOutputData(
        UserId userId,
        Set<RecipeKey> recipeKeys,
        List<RecipeSummary> recipes,
        boolean success,
        String message) {

    public LoadFavoritesOutputData {
        recipeKeys = Set.copyOf(Objects.requireNonNull(recipeKeys, "recipeKeys"));
        recipes = recipes == null ? List.of() : List.copyOf(recipes);
    }

    public LoadFavoritesOutputData(UserId userId, Set<RecipeKey> recipeKeys, boolean success, String message) {
        this(userId, recipeKeys, List.of(), success, message);
    }

    public static LoadFavoritesOutputData success(UserId userId, Set<RecipeKey> recipeKeys) {
        return new LoadFavoritesOutputData(
                userId, recipeKeys, List.of(), true, "Favorites loaded successfully.");
    }

    public static LoadFavoritesOutputData success(
            UserId userId, Set<RecipeKey> recipeKeys, List<RecipeSummary> recipes) {
        return new LoadFavoritesOutputData(
                userId, recipeKeys, recipes, true, "Favorites loaded successfully.");
    }

    public static LoadFavoritesOutputData failure(UserId userId, String message) {
        return new LoadFavoritesOutputData(userId, Set.of(), List.of(), false, message);
    }
}
