package com.recipefinder.usecases.favorites.savefavorite;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;

/** Input required to save a recipe to an account's favorites. */
public record SaveFavoriteInputData(UserId userId, RecipeKey recipeKey) {
}
