package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.viewmodels.ForYouViewModel;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouInputBoundary;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouInputData;

import java.util.Objects;

/** Accepts requests from the For You screen and starts recommendation generation. */
public final class GetForYouController {
    private final GetForYouInputBoundary useCase;
    private final ForYouViewModel viewModel;

    public GetForYouController(GetForYouInputBoundary useCase) {
        this(useCase, null);
    }

    public GetForYouController(
            GetForYouInputBoundary useCase,
            ForYouViewModel viewModel) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
        this.viewModel = viewModel;
    }

    public void load(UserId userId) {
        execute(userId);
    }

    public void execute(UserId userId) {
        if (viewModel != null) {
            viewModel.setLoading(true);
            viewModel.setErrorMessage("");
            viewModel.setMessage("");
        }
        useCase.execute(new GetForYouInputData(userId));
    }
}
