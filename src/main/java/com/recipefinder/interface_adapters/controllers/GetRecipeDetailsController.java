package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInputBoundary;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInputData;

public final class GetRecipeDetailsController {
    private final GetRecipeDetailsInputBoundary interactor;
    private final RecipeDetailsViewModel viewModel;

    public GetRecipeDetailsController(GetRecipeDetailsInputBoundary interactor) {
        this(interactor, null);
    }

    public GetRecipeDetailsController(GetRecipeDetailsInputBoundary interactor,
                                      RecipeDetailsViewModel viewModel) {
        if (interactor == null) throw new IllegalArgumentException("interactor is required");
        this.interactor = interactor;
        this.viewModel = viewModel;
    }

    public void execute(String id) { execute("themealdb", id); }

    public void execute(RecipeKey key) {
        if (viewModel != null) {
            // The presenter clears loading on either success or failure.
            viewModel.setLoading(true);
            viewModel.setErrorMessage("");
        }
        interactor.execute(new GetRecipeDetailsInputData(key));
    }

    public void execute(String provider, String id) {
        execute(new RecipeKey(provider, id));
    }
}
