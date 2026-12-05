package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.UserId;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesInputBoundary;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesInputData;
import java.util.Objects;

public final class LoadFavoritesController {
    private final LoadFavoritesInputBoundary useCase;

    public LoadFavoritesController(LoadFavoritesInputBoundary useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    public void load(UserId userId) {
        useCase.execute(new LoadFavoritesInputData(userId));
    }
}
