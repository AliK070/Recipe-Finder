package com.recipefinder.usecases.favorites.loadfavorites;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.interfaces.FavoriteRepository;
import java.util.Objects;
import java.util.Set;

/** Loads the saved recipe keys belonging to an account. */
public final class LoadFavoritesInteractor implements LoadFavoritesInputBoundary {
    private final FavoriteRepository favoriteRepository;
    private final LoadFavoritesOutputBoundary presenter;

    public LoadFavoritesInteractor(
            FavoriteRepository favoriteRepository,
            LoadFavoritesOutputBoundary presenter) {
        this.favoriteRepository = Objects.requireNonNull(favoriteRepository, "favoriteRepository");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(LoadFavoritesInputData inputData) {
        if (inputData == null || inputData.userId() == null) {
            presenter.present(LoadFavoritesOutputData.failure(
                    inputData == null ? null : inputData.userId(),
                    "A user ID is required to load favorites."));
            return;
        }

        Set<RecipeKey> recipeKeys;
        try {
            recipeKeys = favoriteRepository.findByUserId(inputData.userId())
                    .map(FavoriteCollection::recipeKeys)
                    .orElseGet(Set::of);
        } catch (RuntimeException exception) {
            presenter.present(LoadFavoritesOutputData.failure(
                    inputData.userId(), "Could not load favorites. Please try again."));
            return;
        }

        presenter.present(LoadFavoritesOutputData.success(inputData.userId(), recipeKeys));
    }
}
