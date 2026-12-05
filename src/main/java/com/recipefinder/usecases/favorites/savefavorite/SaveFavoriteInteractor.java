package com.recipefinder.usecases.favorites.savefavorite;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.interfaces.FavoriteRepository;
import java.util.Objects;
import java.util.Set;

/** Saves a recipe key to the favorites belonging to the given account. */
public final class SaveFavoriteInteractor implements SaveFavoriteInputBoundary {
    private final FavoriteRepository favoriteRepository;
    private final SaveFavoriteOutputBoundary presenter;

    public SaveFavoriteInteractor(
            FavoriteRepository favoriteRepository,
            SaveFavoriteOutputBoundary presenter) {
        this.favoriteRepository = Objects.requireNonNull(favoriteRepository, "favoriteRepository");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public void execute(SaveFavoriteInputData inputData) {
        if (inputData == null || inputData.userId() == null || inputData.recipeKey() == null) {
            presenter.present(SaveFavoriteOutputData.failure(
                    inputData == null ? null : inputData.userId(),
                    inputData == null ? null : inputData.recipeKey(),
                    "A user ID and recipe key are required to save a favorite."));
            return;
        }

        FavoriteCollection favorites;
        try {
            favorites = favoriteRepository.findByUserId(inputData.userId())
                    .orElseGet(() -> new FavoriteCollection(inputData.userId(), Set.of()));
        } catch (RuntimeException exception) {
            presenter.present(SaveFavoriteOutputData.failure(
                    inputData.userId(),
                    inputData.recipeKey(),
                    "Could not load favorites. Please try again."));
            return;
        }

        if (favorites.contains(inputData.recipeKey())) {
            if (inputData.recipeSummary() != null) {
                try {
                    favoriteRepository.saveRecipeSummary(inputData.userId(), inputData.recipeSummary());
                } catch (RuntimeException exception) {
                    presenter.present(SaveFavoriteOutputData.failure(
                            inputData.userId(), inputData.recipeKey(),
                            "Could not update the saved recipe details. Please try again."));
                    return;
                }
            }
            presenter.present(SaveFavoriteOutputData.alreadySaved(
                    inputData.userId(), inputData.recipeKey()));
            return;
        }

        try {
            if (inputData.recipeSummary() == null) {
                favoriteRepository.save(favorites.add(inputData.recipeKey()));
            } else {
                favoriteRepository.saveRecipeSummary(inputData.userId(), inputData.recipeSummary());
            }
        } catch (RuntimeException exception) {
            presenter.present(SaveFavoriteOutputData.failure(
                    inputData.userId(),
                    inputData.recipeKey(),
                    "Could not save the favorite. Please try again."));
            return;
        }

        presenter.present(SaveFavoriteOutputData.success(inputData.userId(), inputData.recipeKey()));
    }
}
