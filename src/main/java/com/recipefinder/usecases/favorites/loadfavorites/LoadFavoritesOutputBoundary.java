package com.recipefinder.usecases.favorites.loadfavorites;

/** Receives the result of the load-favorites use case. */
public interface LoadFavoritesOutputBoundary {
    void present(LoadFavoritesOutputData outputData);
}
