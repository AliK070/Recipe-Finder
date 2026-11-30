package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.UserId;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesInputBoundary;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesInputData;
import java.util.Objects;

/** Converts a preferences-screen request into a load-preferences use-case request. */
public final class LoadPreferencesController {
    private final LoadPreferencesInputBoundary loadPreferencesUseCase;

    public LoadPreferencesController(LoadPreferencesInputBoundary loadPreferencesUseCase) {
        this.loadPreferencesUseCase = Objects.requireNonNull(
                loadPreferencesUseCase, "loadPreferencesUseCase");
    }

    public void loadPreferences(UserId userId) {
        loadPreferencesUseCase.execute(new LoadPreferencesInputData(userId));
    }
}
