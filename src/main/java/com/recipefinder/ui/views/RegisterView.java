package com.recipefinder.ui.views;

import com.recipefinder.interface_adapters.controllers.CreateAccountController;
import com.recipefinder.interface_adapters.presenters.CreateAccountPresenter;
import com.recipefinder.interface_adapters.viewmodels.RegisterViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Registration form connected to the create-account use case. */
public final class RegisterView extends JPanel {
    private final CreateAccountController controller;
    private final CreateAccountPresenter presenter;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel messageLabel = new JLabel(" ");
    private Consumer<String> onAccountCreated = message -> { };

    public RegisterView(CreateAccountController controller, CreateAccountPresenter presenter) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.presenter = Objects.requireNonNull(presenter, "presenter");

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Create an account");
        add(titleLabel, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setLabelFor(usernameField);
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setLabelFor(passwordField);
        fieldsPanel.add(usernameLabel);
        fieldsPanel.add(usernameField);
        fieldsPanel.add(passwordLabel);
        fieldsPanel.add(passwordField);

        JButton createAccountButton = new JButton("Create account");
        createAccountButton.addActionListener(event -> submitRegistration());

        JPanel formPanel = new JPanel(new BorderLayout(8, 8));
        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(createAccountButton, BorderLayout.SOUTH);
        add(formPanel, BorderLayout.CENTER);

        add(messageLabel, BorderLayout.SOUTH);
    }

    public void setOnAccountCreated(Consumer<String> onAccountCreated) {
        this.onAccountCreated = Objects.requireNonNull(onAccountCreated, "onAccountCreated");
    }

    private void submitRegistration() {
        char[] passwordCharacters = passwordField.getPassword();
        String password = new String(passwordCharacters);
        Arrays.fill(passwordCharacters, '\0');

        controller.createAccount(usernameField.getText(), password);

        RegisterViewModel viewModel = presenter.getViewModel();
        messageLabel.setText(viewModel.message().isBlank() ? " " : viewModel.message());
        messageLabel.setForeground(viewModel.success() ? new Color(0, 110, 40) : Color.RED);
        if (viewModel.success()) {
            passwordField.setText("");
            onAccountCreated.accept(viewModel.message());
        }
    }
}
