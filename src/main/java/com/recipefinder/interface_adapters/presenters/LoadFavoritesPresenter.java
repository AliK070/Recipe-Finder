package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.FavoritesViewModel;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesOutputBoundary;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesOutputData;
import java.util.Objects;

public final class LoadFavoritesPresenter implements LoadFavoritesOutputBoundary {
    private final FavoritesViewModel viewModel;

    public LoadFavoritesPresenter(FavoritesViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override
    public void present(LoadFavoritesOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel.setState(outputData.userId(), outputData.recipeKeys(), outputData.recipes(),
                outputData.success(), outputData.message());
    }
}
