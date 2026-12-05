package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.FavoriteActionViewModel;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteOutputBoundary;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteOutputData;
import java.util.Objects;

public final class SaveFavoritePresenter implements SaveFavoriteOutputBoundary {
    private final FavoriteActionViewModel viewModel;

    public SaveFavoritePresenter(FavoriteActionViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override
    public void present(SaveFavoriteOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel.setResult(outputData.recipeKey(), outputData.success(), outputData.alreadySaved(),
                false, outputData.message());
    }
}
