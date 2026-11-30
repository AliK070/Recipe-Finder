package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;

/** UI-ready account preferences and the result message. */
public record PreferencesViewModel(
        UserId userId,
        FoodPreferences preferences,
        boolean success,
        String message) {

    public PreferencesViewModel {
        if (message == null) {
            throw new IllegalArgumentException("message must not be null");
        }
    }

    public static PreferencesViewModel empty() {
        return new PreferencesViewModel(null, null, false, "");
    }
}
