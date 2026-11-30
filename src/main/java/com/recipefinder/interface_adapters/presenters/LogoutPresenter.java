package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.LogoutViewModel;
import com.recipefinder.usecases.account.logout.LogoutOutputBoundary;
import com.recipefinder.usecases.account.logout.LogoutOutputData;
import java.util.Objects;

/** Converts logout output into state for the logged-in interface. */
public final class LogoutPresenter implements LogoutOutputBoundary {
    private LogoutViewModel viewModel = LogoutViewModel.empty();

    @Override
    public void present(LogoutOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel = new LogoutViewModel(outputData.success(), outputData.message());
    }

    public LogoutViewModel getViewModel() {
        return viewModel;
    }
}
