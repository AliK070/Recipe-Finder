package com.recipefinder.usecases.favorites.savefavorite;

/** Entry point for the save-favorite use case. */
public interface SaveFavoriteInputBoundary {
    void execute(SaveFavoriteInputData inputData);
}
