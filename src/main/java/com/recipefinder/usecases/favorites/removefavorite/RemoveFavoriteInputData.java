package com.recipefinder.usecases.favorites.removefavorite;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;

/** Input required to remove a recipe from an account's favorites. */
public record RemoveFavoriteInputData(UserId userId, RecipeKey recipeKey) {
}
