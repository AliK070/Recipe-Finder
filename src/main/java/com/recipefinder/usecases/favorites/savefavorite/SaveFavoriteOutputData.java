package com.recipefinder.usecases.favorites.savefavorite;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;

/** Result of attempting to save a recipe to an account's favorites. */
public record SaveFavoriteOutputData(
        UserId userId,
        RecipeKey recipeKey,
        boolean success,
        boolean alreadySaved,
        String message) {

    public static SaveFavoriteOutputData success(UserId userId, RecipeKey recipeKey) {
        return new SaveFavoriteOutputData(
                userId, recipeKey, true, false, "Recipe added to favorites.");
    }

    public static SaveFavoriteOutputData alreadySaved(UserId userId, RecipeKey recipeKey) {
        return new SaveFavoriteOutputData(
                userId, recipeKey, true, true, "Recipe is already in favorites.");
    }

    public static SaveFavoriteOutputData failure(
            UserId userId, RecipeKey recipeKey, String message) {
        return new SaveFavoriteOutputData(userId, recipeKey, false, false, message);
    }
}
