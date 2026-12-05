package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.FavoriteActionViewModel;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteOutputBoundary;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteOutputData;
import java.util.Objects;

public final class RemoveFavoritePresenter implements RemoveFavoriteOutputBoundary {
    private final FavoriteActionViewModel viewModel;

    public RemoveFavoritePresenter(FavoriteActionViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override
    public void present(RemoveFavoriteOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel.setResult(outputData.recipeKey(), outputData.success(), false,
                outputData.removed(), outputData.message());
    }
}
