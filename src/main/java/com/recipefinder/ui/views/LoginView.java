package com.recipefinder.ui.views;

import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.controllers.LoginController;
import com.recipefinder.interface_adapters.presenters.LoginPresenter;
import com.recipefinder.interface_adapters.viewmodels.LoginViewModel;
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

/** Login form connected to the login use case. */
public final class LoginView extends JPanel {
    private final LoginController controller;
    private final LoginPresenter presenter;
    private final Consumer<UserId> onLoginSuccess;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel messageLabel = new JLabel(" ");

    public LoginView(LoginController controller, LoginPresenter presenter) {
        this(controller, presenter, userId -> { });
    }

    public LoginView(
            LoginController controller,
            LoginPresenter presenter,
            Consumer<UserId> onLoginSuccess) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.onLoginSuccess = Objects.requireNonNull(onLoginSuccess, "onLoginSuccess");

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Log in");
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

        JButton loginButton = new JButton("Log in");
        loginButton.addActionListener(event -> submitLogin());

        JPanel formPanel = new JPanel(new BorderLayout(8, 8));
        formPanel.add(fieldsPanel, BorderLayout.CENTER);
        formPanel.add(loginButton, BorderLayout.SOUTH);
        add(formPanel, BorderLayout.CENTER);

        add(messageLabel, BorderLayout.SOUTH);
    }

    private void submitLogin() {
        char[] passwordCharacters = passwordField.getPassword();
        String password = new String(passwordCharacters);
        Arrays.fill(passwordCharacters, '\0');

        controller.login(usernameField.getText(), password);
        passwordField.setText("");

        LoginViewModel viewModel = presenter.getViewModel();
        messageLabel.setText(viewModel.message().isBlank() ? " " : viewModel.message());
        messageLabel.setForeground(viewModel.success() ? new Color(0, 110, 40) : Color.RED);
        if (viewModel.success() && viewModel.userId() != null) {
            onLoginSuccess.accept(viewModel.userId());
        }
    }
}
