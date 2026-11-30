package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.viewmodels.PreferencesViewModel;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesOutputBoundary;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesOutputData;
import java.util.Objects;

/** Converts preference-update output into state for the preferences screen. */
public final class UpdatePreferencesPresenter implements UpdatePreferencesOutputBoundary {
    private PreferencesViewModel viewModel = PreferencesViewModel.empty();

    @Override
    public void present(UpdatePreferencesOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel = new PreferencesViewModel(
                outputData.userId(), outputData.preferences(), outputData.success(), outputData.message());
    }

    public PreferencesViewModel getViewModel() {
        return viewModel;
    }
}
