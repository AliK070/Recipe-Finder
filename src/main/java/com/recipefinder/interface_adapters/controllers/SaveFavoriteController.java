package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteInputBoundary;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteInputData;
import java.util.Objects;

public final class SaveFavoriteController {
    private final SaveFavoriteInputBoundary useCase;

    public SaveFavoriteController(SaveFavoriteInputBoundary useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    public void save(UserId userId, RecipeKey recipeKey) {
        useCase.execute(new SaveFavoriteInputData(userId, recipeKey));
    }

    public void save(UserId userId, RecipeSummary recipe) {
        useCase.execute(new SaveFavoriteInputData(userId, recipe));
    }
}
