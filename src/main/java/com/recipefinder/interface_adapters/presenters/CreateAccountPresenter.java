package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.RegisterViewModel;
import com.recipefinder.usecases.account.createaccount.CreateAccountOutputBoundary;
import com.recipefinder.usecases.account.createaccount.CreateAccountOutputData;
import java.util.Objects;

/** Converts account-creation output into registration-screen state. */
public final class CreateAccountPresenter implements CreateAccountOutputBoundary {
    private RegisterViewModel viewModel = RegisterViewModel.empty();

    @Override
    public void present(CreateAccountOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel = new RegisterViewModel(outputData.success(), outputData.message());
    }

    public RegisterViewModel getViewModel() {
        return viewModel;
    }
}
