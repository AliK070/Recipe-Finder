package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInputBoundary;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInputData;

public final class SearchRecipesController {
    private final SearchRecipesInputBoundary interactor;
    private final SearchViewModel viewModel;

    public SearchRecipesController(SearchRecipesInputBoundary interactor) {
        this(interactor, null);
    }

    public SearchRecipesController(SearchRecipesInputBoundary interactor, SearchViewModel viewModel) {
        if (interactor == null) throw new IllegalArgumentException("interactor is required");
        this.interactor = interactor;
        this.viewModel = viewModel;
    }

    public void search(String query) { execute(query); }

    public void execute(String query) {
        if (viewModel != null) {
            // Reset observable request state before the interactor publishes its outcome.
            viewModel.setQuery(query);
            viewModel.setLoading(true);
            viewModel.setErrorMessage("");
        }
        interactor.execute(new SearchRecipesInputData(query));
    }
}
