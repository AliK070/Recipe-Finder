package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.entities.UserId;

/** UI-ready state for a login attempt. */
public record LoginViewModel(UserId userId, boolean success, String message) {
    public LoginViewModel {
        if (message == null) {
            throw new IllegalArgumentException("message must not be null");
        }
    }

    public static LoginViewModel empty() {
        return new LoginViewModel(null, false, "");
    }
}
