package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesInputBoundary;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesInputData;
import java.util.Objects;

/** Converts submitted preferences into an update-preferences use-case request. */
public final class UpdatePreferencesController {
    private final UpdatePreferencesInputBoundary updatePreferencesUseCase;

    public UpdatePreferencesController(UpdatePreferencesInputBoundary updatePreferencesUseCase) {
        this.updatePreferencesUseCase = Objects.requireNonNull(
                updatePreferencesUseCase, "updatePreferencesUseCase");
    }

    public void updatePreferences(UserId userId, FoodPreferences preferences) {
        updatePreferencesUseCase.execute(new UpdatePreferencesInputData(userId, preferences));
    }
}
