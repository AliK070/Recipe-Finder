package com.recipefinder.interface_adapters.viewmodels;

/** UI-ready logout state and message. */
public record LogoutViewModel(boolean loggedOut, String message) {
    public LogoutViewModel {
        if (message == null) {
            throw new IllegalArgumentException("message must not be null");
        }
    }

    public static LogoutViewModel empty() {
        return new LogoutViewModel(false, "");
    }
}
