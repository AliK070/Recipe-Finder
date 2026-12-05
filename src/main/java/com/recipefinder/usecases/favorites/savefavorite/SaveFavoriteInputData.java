package com.recipefinder.usecases.favorites.savefavorite;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;

/** Input required to save a recipe to an account's favorites. */
public record SaveFavoriteInputData(UserId userId, RecipeKey recipeKey, RecipeSummary recipeSummary) {
    public SaveFavoriteInputData(UserId userId, RecipeKey recipeKey) {
        this(userId, recipeKey, null);
    }

    public SaveFavoriteInputData(UserId userId, RecipeSummary recipeSummary) {
        this(userId, recipeSummary == null ? null : recipeSummary.getKey(), recipeSummary);
    }
}
