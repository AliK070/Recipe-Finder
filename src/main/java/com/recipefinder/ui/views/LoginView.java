package com.recipefinder.ui.views;

import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.controllers.LoginController;
import com.recipefinder.interface_adapters.presenters.LoginPresenter;
import com.recipefinder.interface_adapters.viewmodels.LoginViewModel;
import com.recipefinder.ui.UiTheme;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Login form connected to the login use case. */
public final class LoginView extends JPanel {
    private final LoginController controller;
    private final LoginPresenter presenter;
    private final Consumer<UserId> onLoginSuccess;
    private final JTextField usernameField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final char passwordEchoChar = passwordField.getEchoChar();
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final JLabel messageLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("Log in");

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

        setLayout(new BorderLayout());
        setBackground(UiTheme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(24, 34, 24, 34));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Welcome back");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Sign in and find something delicious.");
        subtitle.setForeground(UiTheme.MUTED);
        form.add(title);
        form.add(Box.createVerticalStrut(5));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(24));

        JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setLabelFor(usernameField);
        form.add(usernameLabel);
        form.add(Box.createVerticalStrut(6));
        UiTheme.styleInput(usernameField);
        usernameField.setMaximumSize(
                new Dimension(320, usernameField.getPreferredSize().height));
        usernameField.setAlignmentX(LEFT_ALIGNMENT);
        usernameField.setToolTipText("Enter your username");
        form.add(usernameField);
        form.add(Box.createVerticalStrut(16));

        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setLabelFor(passwordField);
        form.add(passwordLabel);
        form.add(Box.createVerticalStrut(6));
        UiTheme.styleInput(passwordField);
        passwordField.setMaximumSize(
                new Dimension(320, passwordField.getPreferredSize().height));
        passwordField.setAlignmentX(LEFT_ALIGNMENT);
        passwordField.setToolTipText("Enter your password");
        form.add(passwordField);
        form.add(Box.createVerticalStrut(7));

        showPassword.setOpaque(false);
        showPassword.addActionListener(event ->
                passwordField.setEchoChar(showPassword.isSelected() ? (char) 0 : passwordEchoChar));
        form.add(showPassword);
        form.add(Box.createVerticalStrut(16));

        UiTheme.stylePrimaryButton(loginButton);
        loginButton.addActionListener(event -> submitLogin());
        loginButton.setAlignmentX(LEFT_ALIGNMENT);
        form.add(loginButton);
        form.add(Box.createVerticalStrut(12));

        messageLabel.setForeground(UiTheme.MUTED);
        add(form, BorderLayout.CENTER);
        messageLabel.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 2));
        add(messageLabel, BorderLayout.SOUTH);

        usernameField.addActionListener(event -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(event -> submitLogin());
    }

    private void submitLogin() {
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            showError("Enter your username.");
            usernameField.requestFocusInWindow();
            return;
        }

        char[] passwordCharacters = passwordField.getPassword();
        boolean passwordIsBlank = passwordCharacters.length == 0
                || new String(passwordCharacters).isBlank();
        if (passwordIsBlank) {
            Arrays.fill(passwordCharacters, '\0');
            showError("Enter your password.");
            passwordField.requestFocusInWindow();
            return;
        }

        String password = new String(passwordCharacters);
        Arrays.fill(passwordCharacters, '\0');
        controller.login(username, password);
        passwordField.setText("");
        showPassword.setSelected(false);
        passwordField.setEchoChar(passwordEchoChar);

        LoginViewModel viewModel = presenter.getViewModel();
        messageLabel.setText(viewModel.message().isBlank() ? " " : viewModel.message());
        messageLabel.setForeground(viewModel.success() ? UiTheme.SUCCESS : UiTheme.ERROR);
        if (viewModel.success() && viewModel.userId() != null) {
            onLoginSuccess.accept(viewModel.userId());
        }
    }

    private void showError(String message) {
        messageLabel.setText(message);
        messageLabel.setForeground(UiTheme.ERROR);
    }
}
