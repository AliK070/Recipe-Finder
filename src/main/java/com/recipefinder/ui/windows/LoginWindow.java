package com.recipefinder.ui.windows;

import com.recipefinder.ui.views.LoginView;
import com.recipefinder.ui.views.RegisterView;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.Objects;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;

/** Window that lets users log in or create an account. */
public final class LoginWindow extends JFrame {
    public LoginWindow(LoginView loginView, RegisterView registerView) {
        super("Recipe Finder");
        Objects.requireNonNull(loginView, "loginView");
        Objects.requireNonNull(registerView, "registerView");

        JTabbedPane accountTabs = new JTabbedPane();
        accountTabs.addTab("Log in", loginView);
        accountTabs.addTab("Create account", registerView);

        JLabel registrationMessage = new JLabel(" ");
        registerView.setOnAccountCreated(message -> {
            accountTabs.setSelectedComponent(loginView);
            registrationMessage.setText(message);
            registrationMessage.setForeground(new Color(0, 110, 40));
        });

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(accountTabs, BorderLayout.CENTER);
        add(registrationMessage, BorderLayout.SOUTH);
        setSize(460, 380);
        setLocationRelativeTo(null);
    }
}
