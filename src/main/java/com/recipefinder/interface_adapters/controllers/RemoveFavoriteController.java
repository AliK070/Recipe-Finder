package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteInputBoundary;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteInputData;
import java.util.Objects;

public final class RemoveFavoriteController {
    private final RemoveFavoriteInputBoundary useCase;

    public RemoveFavoriteController(RemoveFavoriteInputBoundary useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    public void remove(UserId userId, RecipeKey recipeKey) {
        useCase.execute(new RemoveFavoriteInputData(userId, recipeKey));
    }
}
