package com.recipefinder.usecases.favorites.removefavorite;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;

/** Result of attempting to remove a recipe from an account's favorites. */
public record RemoveFavoriteOutputData(
        UserId userId,
        RecipeKey recipeKey,
        boolean success,
        boolean removed,
        String message) {

    public static RemoveFavoriteOutputData success(UserId userId, RecipeKey recipeKey) {
        return new RemoveFavoriteOutputData(
                userId, recipeKey, true, true, "Recipe removed from favorites.");
    }

    /** A missing favorite is a successful no-op, so removal can be safely repeated. */
    public static RemoveFavoriteOutputData notInFavorites(UserId userId, RecipeKey recipeKey) {
        return new RemoveFavoriteOutputData(
                userId, recipeKey, true, false, "Recipe was not in favorites.");
    }

    public static RemoveFavoriteOutputData failure(
            UserId userId, RecipeKey recipeKey, String message) {
        return new RemoveFavoriteOutputData(userId, recipeKey, false, false, message);
    }
}
