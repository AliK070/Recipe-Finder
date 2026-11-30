package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsOutputBoundary;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsOutputData;

public final class GetRecipeDetailsPresenter implements GetRecipeDetailsOutputBoundary {
    private final RecipeDetailsViewModel viewModel;

    public GetRecipeDetailsPresenter(RecipeDetailsViewModel viewModel) {
        if (viewModel == null) throw new IllegalArgumentException("viewModel is required");
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(GetRecipeDetailsOutputData outputData) {
        viewModel.setLoading(false);
        if (outputData == null) {
            viewModel.setRecipe(null);
            viewModel.setErrorMessage("Unable to load recipe details.");
        } else {
            viewModel.setRecipe(outputData.getRecipe());
            viewModel.setErrorMessage(outputData.getErrorMessage());
        }
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setLoading(false);
        viewModel.setRecipe(null);
        viewModel.setErrorMessage(errorMessage == null ? "Unable to load recipe details." : errorMessage);
    }
}
