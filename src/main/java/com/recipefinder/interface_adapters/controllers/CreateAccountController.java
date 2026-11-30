package com.recipefinder.interface_adapters.controllers;

import com.recipefinder.usecases.account.createaccount.CreateAccountInputBoundary;
import com.recipefinder.usecases.account.createaccount.CreateAccountInputData;
import java.util.Objects;

/** Converts registration form input into a create-account use-case request. */
public final class CreateAccountController {
    private final CreateAccountInputBoundary createAccountUseCase;

    public CreateAccountController(CreateAccountInputBoundary createAccountUseCase) {
        this.createAccountUseCase = Objects.requireNonNull(
                createAccountUseCase, "createAccountUseCase");
    }

    public void createAccount(String username, String password) {
        createAccountUseCase.execute(new CreateAccountInputData(username, password));
    }
}
