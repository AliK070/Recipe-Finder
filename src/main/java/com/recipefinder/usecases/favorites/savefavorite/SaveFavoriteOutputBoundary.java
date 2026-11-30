package com.recipefinder.usecases.favorites.savefavorite;

/** Receives the result of the save-favorite use case. */
public interface SaveFavoriteOutputBoundary {
    void present(SaveFavoriteOutputData outputData);
}
