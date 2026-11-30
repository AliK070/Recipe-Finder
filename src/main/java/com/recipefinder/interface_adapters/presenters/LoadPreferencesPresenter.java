package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.PreferencesViewModel;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesOutputBoundary;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesOutputData;
import java.util.Objects;

/** Converts loaded preferences into state for the preferences screen. */
public final class LoadPreferencesPresenter implements LoadPreferencesOutputBoundary {
    private PreferencesViewModel viewModel = PreferencesViewModel.empty();

    @Override
    public void present(LoadPreferencesOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel = new PreferencesViewModel(
                outputData.userId(), outputData.preferences(), outputData.success(), outputData.message());
    }

    public PreferencesViewModel getViewModel() {
        return viewModel;
    }
}
