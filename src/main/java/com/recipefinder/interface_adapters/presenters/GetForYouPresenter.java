package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.ForYouViewModel;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouOutputBoundary;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouOutputData;

import java.util.List;
import java.util.Objects;

/** Converts recommendation results into state the For You screen can display. */
public final class GetForYouPresenter implements GetForYouOutputBoundary {
    private final ForYouViewModel viewModel;

    public GetForYouPresenter(ForYouViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override
    public void prepareSuccessView(GetForYouOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel.setRecommendations(outputData.recipes());
        viewModel.setMessage(outputData.message());
        viewModel.setErrorMessage("");
        viewModel.setLoading(false);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setRecommendations(List.of());
        viewModel.setMessage("");
        viewModel.setErrorMessage(errorMessage);
        viewModel.setLoading(false);
    }
}
