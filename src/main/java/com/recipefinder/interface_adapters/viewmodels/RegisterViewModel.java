package com.recipefinder.interface_adapters.viewmodels;

/** UI-ready state for the account registration screen. */
public record RegisterViewModel(boolean success, String message) {
    public RegisterViewModel {
        if (message == null) {
            throw new IllegalArgumentException("message must not be null");
        }
    }

    public static RegisterViewModel empty() {
        return new RegisterViewModel(false, "");
    }
}
