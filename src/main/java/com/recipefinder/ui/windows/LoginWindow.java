package com.recipefinder.ui.windows;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;

import com.recipefinder.ui.AppLogo;
import com.recipefinder.ui.UiTheme;
import com.recipefinder.ui.views.LoginView;
import com.recipefinder.ui.views.RegisterView;

/** Window that lets users log in or create an account. */
public final class LoginWindow extends JFrame {
    public LoginWindow(LoginView loginView, RegisterView registerView) {
        super("Recipe Finder");
        Objects.requireNonNull(loginView, "loginView");
        Objects.requireNonNull(registerView, "registerView");

        JPanel content = new JPanel(new BorderLayout(0, 12));
        UiTheme.stylePage(content);
        content.setBorder(BorderFactory.createEmptyBorder(22, 24, 18, 24));

        JPanel welcome = new JPanel(new BorderLayout(0, 4));
        welcome.setOpaque(false);
        JLabel title = new JLabel("Recipe Finder");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 26f));
        title.setForeground(UiTheme.ACCENT_DARK);
        JLabel tagline = new JLabel("Good food starts with a plan.");
        tagline.setForeground(UiTheme.MUTED);

        JPanel welcomeText = new JPanel(new BorderLayout(0, 4));
        welcomeText.setOpaque(false);
        welcomeText.add(title, BorderLayout.NORTH);
        welcomeText.add(tagline, BorderLayout.CENTER);
        welcome.add(new JLabel(AppLogo.scaledIcon(60)), BorderLayout.WEST);
        welcome.add(welcomeText, BorderLayout.CENTER);

        JTabbedPane accountTabs = new JTabbedPane();
        accountTabs.setBorder(BorderFactory.createEmptyBorder());
        accountTabs.addTab("Log in", loginView);
        accountTabs.addTab("Create account", registerView);

        JLabel registrationMessage = new JLabel(" ");
        registrationMessage.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 2));
        registrationMessage.setForeground(UiTheme.SUCCESS);
        registerView.setOnAccountCreated(message -> {
            accountTabs.setSelectedComponent(loginView);
            registrationMessage.setText(message);
        });

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImage(AppLogo.windowIcon());
        setLayout(new BorderLayout());
        add(content, BorderLayout.CENTER);
        content.add(welcome, BorderLayout.NORTH);
        content.add(accountTabs, BorderLayout.CENTER);
        content.add(registrationMessage, BorderLayout.SOUTH);
        setMinimumSize(new java.awt.Dimension(540, 500));
        setSize(620, 650);
        setLocationRelativeTo(null);
    }
}
