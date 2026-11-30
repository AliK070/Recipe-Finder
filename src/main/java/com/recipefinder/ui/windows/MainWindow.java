package com.recipefinder.ui.windows;

import com.recipefinder.interface_adapters.controllers.LogoutController;
import com.recipefinder.interface_adapters.presenters.LogoutPresenter;
import com.recipefinder.interface_adapters.viewmodels.LogoutViewModel;
import com.recipefinder.ui.views.PreferencesView;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/** Main application window shown after a user logs in. */
public final class MainWindow extends JFrame {
    private final LogoutController logoutController;
    private final LogoutPresenter logoutPresenter;
    private final Runnable onLogout;

    public MainWindow(
            PreferencesView preferencesView,
            LogoutController logoutController,
            LogoutPresenter logoutPresenter,
            Runnable onLogout) {
        super("Recipe Finder");
        this.logoutController = Objects.requireNonNull(logoutController, "logoutController");
        this.logoutPresenter = Objects.requireNonNull(logoutPresenter, "logoutPresenter");
        this.onLogout = Objects.requireNonNull(onLogout, "onLogout");
        Objects.requireNonNull(preferencesView, "preferencesView");

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        JLabel titleLabel = new JLabel("Recipe Finder");
        JButton logoutButton = new JButton("Log out");
        logoutButton.addActionListener(event -> logOut());

        JPanel header = new JPanel(new BorderLayout());
        header.add(titleLabel, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.add(logoutButton);
        header.add(actions, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(preferencesView, BorderLayout.CENTER);
        setSize(720, 620);
        setLocationRelativeTo(null);
    }

    private void logOut() {
        logoutController.logout();
        LogoutViewModel viewModel = logoutPresenter.getViewModel();
        JOptionPane.showMessageDialog(
                this,
                viewModel.message(),
                viewModel.loggedOut() ? "Logged out" : "Logout failed",
                viewModel.loggedOut() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);

        if (viewModel.loggedOut()) {
            dispose();
            onLogout.run();
        }
    }
}
