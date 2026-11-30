package com.recipefinder.usecases.favorites.removefavorite;

/** Entry point for the remove-favorite use case. */
public interface RemoveFavoriteInputBoundary {
    void execute(RemoveFavoriteInputData inputData);
}
