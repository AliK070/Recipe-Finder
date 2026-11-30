package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.usecases.account.login.LoginInputBoundary;
import com.recipefinder.usecases.account.login.LoginInputData;
import java.util.Objects;

/** Converts login form input into a login use-case request. */
public final class LoginController {
    private final LoginInputBoundary loginUseCase;

    public LoginController(LoginInputBoundary loginUseCase) {
        this.loginUseCase = Objects.requireNonNull(loginUseCase, "loginUseCase");
    }

    public void login(String username, String password) {
        loginUseCase.execute(new LoginInputData(username, password));
    }
}
