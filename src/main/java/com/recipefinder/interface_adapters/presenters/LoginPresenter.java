package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.LoginViewModel;
import com.recipefinder.usecases.account.login.LoginOutputBoundary;
import com.recipefinder.usecases.account.login.LoginOutputData;
import java.util.Objects;

/** Converts login output into state for the login screen. */
public final class LoginPresenter implements LoginOutputBoundary {
    private LoginViewModel viewModel = LoginViewModel.empty();

    @Override
    public void present(LoginOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel = new LoginViewModel(
                outputData.userId(), outputData.success(), outputData.message());
    }

    public LoginViewModel getViewModel() {
        return viewModel;
    }
}
