package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesOutputBoundary;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesOutputData;

public final class SearchRecipesPresenter implements SearchRecipesOutputBoundary {
    private final SearchViewModel viewModel;

    public SearchRecipesPresenter(SearchViewModel viewModel) {
        if (viewModel == null) throw new IllegalArgumentException("viewModel is required");
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(SearchRecipesOutputData outputData) {
        viewModel.setLoading(false);
        viewModel.setErrorMessage(outputData == null ? "Unable to search recipes." : "");
        if (outputData != null) {
            viewModel.setResults(outputData.getRecipes());
        }
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setLoading(false);
        viewModel.setResults(java.util.Collections.emptyList());
        viewModel.setErrorMessage(errorMessage == null ? "Unable to search recipes." : errorMessage);
    }
}
