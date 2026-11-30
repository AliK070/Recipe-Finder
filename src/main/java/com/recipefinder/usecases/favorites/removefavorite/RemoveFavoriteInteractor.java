package com.recipefinder.usecases.favorites.removefavorite;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.interfaces.FavoriteRepository;
import java.util.Objects;
import java.util.Optional;

/** Removes a recipe key from the favorites belonging to the given account. */
public final class RemoveFavoriteInteractor implements RemoveFavoriteInputBoundary {
    private final FavoriteRepository favoriteRepository;
    private final RemoveFavoriteOutputBoundary presenter;

    public RemoveFavoriteInteractor(
            FavoriteRepository favoriteRepository,
            RemoveFavoriteOutputBoundary presenter) {
        this.favoriteRepository = Objects.requireNonNull(favoriteRepository, "favoriteRepository");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(RemoveFavoriteInputData inputData) {
        if (inputData == null || inputData.userId() == null || inputData.recipeKey() == null) {
            presenter.present(RemoveFavoriteOutputData.failure(
                    inputData == null ? null : inputData.userId(),
                    inputData == null ? null : inputData.recipeKey(),
                    "A user ID and recipe key are required to remove a favorite."));
            return;
        }

        Optional<FavoriteCollection> storedFavorites;
        try {
            storedFavorites = favoriteRepository.findByUserId(inputData.userId());
        } catch (RuntimeException exception) {
            presenter.present(RemoveFavoriteOutputData.failure(
                    inputData.userId(),
                    inputData.recipeKey(),
                    "Could not load favorites. Please try again."));
            return;
        }

        if (storedFavorites.isEmpty()
                || !storedFavorites.get().contains(inputData.recipeKey())) {
            presenter.present(RemoveFavoriteOutputData.notInFavorites(
                    inputData.userId(), inputData.recipeKey()));
            return;
        }

        try {
            favoriteRepository.save(storedFavorites.get().remove(inputData.recipeKey()));
        } catch (RuntimeException exception) {
            presenter.present(RemoveFavoriteOutputData.failure(
                    inputData.userId(),
                    inputData.recipeKey(),
                    "Could not remove the favorite. Please try again."));
            return;
        }

        presenter.present(RemoveFavoriteOutputData.success(inputData.userId(), inputData.recipeKey()));
    }
}
