package com.recipefinder.usecases.favorites.removefavorite;

/** Receives the result of the remove-favorite use case. */
public interface RemoveFavoriteOutputBoundary {
    void present(RemoveFavoriteOutputData outputData);
}
