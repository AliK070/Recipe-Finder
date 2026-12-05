package com.recipefinder.ui.views;

import com.recipefinder.interface_adapters.controllers.CreateAccountController;
import com.recipefinder.interface_adapters.presenters.CreateAccountPresenter;
import com.recipefinder.interface_adapters.viewmodels.RegisterViewModel;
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

/** Registration form connected to the create-account use case. */
public final class RegisterView extends JPanel {
    private final CreateAccountController controller;
    private final CreateAccountPresenter presenter;
    private final JTextField usernameField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final char passwordEchoChar = passwordField.getEchoChar();
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final JLabel messageLabel = new JLabel(" ");
    private final JButton createAccountButton = new JButton("Create account");
    private Consumer<String> onAccountCreated = message -> { };

    public RegisterView(CreateAccountController controller, CreateAccountPresenter presenter) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.presenter = Objects.requireNonNull(presenter, "presenter");

        setLayout(new BorderLayout());
        setBackground(UiTheme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(24, 34, 24, 34));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel("Create your account");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 24f));
        titleLabel.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Save favorites and plan a week of meals.");
        subtitle.setForeground(UiTheme.MUTED);
        form.add(titleLabel);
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
        usernameField.setToolTipText("Choose a username");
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
        passwordField.setToolTipText("Choose a password");
        form.add(passwordField);
        form.add(Box.createVerticalStrut(7));

        showPassword.setOpaque(false);
        showPassword.addActionListener(event ->
                passwordField.setEchoChar(showPassword.isSelected() ? (char) 0 : passwordEchoChar));
        form.add(showPassword);
        form.add(Box.createVerticalStrut(16));

        UiTheme.stylePrimaryButton(createAccountButton);
        createAccountButton.addActionListener(event -> submitRegistration());
        createAccountButton.setAlignmentX(LEFT_ALIGNMENT);
        form.add(createAccountButton);
        form.add(Box.createVerticalStrut(12));
        messageLabel.setForeground(UiTheme.MUTED);
        form.add(messageLabel);
        add(form, BorderLayout.CENTER);
        usernameField.addActionListener(event -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(event -> submitRegistration());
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
        messageLabel.setForeground(viewModel.success() ? UiTheme.SUCCESS : UiTheme.ERROR);
        if (viewModel.success()) {
            passwordField.setText("");
            showPassword.setSelected(false);
            passwordField.setEchoChar(passwordEchoChar);
            onAccountCreated.accept(viewModel.message());
        }
    }
}
