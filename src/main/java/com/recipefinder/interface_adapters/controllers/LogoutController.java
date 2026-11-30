package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.usecases.account.logout.LogoutInputBoundary;
import com.recipefinder.usecases.account.logout.LogoutInputData;
import java.util.Objects;

/** Converts a logout action into a logout use-case request. */
public final class LogoutController {
    private final LogoutInputBoundary logoutUseCase;

    public LogoutController(LogoutInputBoundary logoutUseCase) {
        this.logoutUseCase = Objects.requireNonNull(logoutUseCase, "logoutUseCase");
    }

    public void logout() {
        logoutUseCase.execute(new LogoutInputData());
    }
}
