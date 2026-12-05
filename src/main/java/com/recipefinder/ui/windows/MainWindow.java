
package com.recipefinder.ui.windows;

import com.recipefinder.interface_adapters.controllers.LogoutController;
import com.recipefinder.interface_adapters.presenters.LogoutPresenter;
import com.recipefinder.interface_adapters.viewmodels.LogoutViewModel;

import com.recipefinder.ui.AppBuilder;
import com.recipefinder.ui.navigation.ViewNavigator;
import com.recipefinder.ui.views.FavoritesView;
import com.recipefinder.ui.views.PreferencesView;
import com.recipefinder.ui.views.RecipeDetailsView;
import com.recipefinder.ui.views.SearchView;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.WindowConstants;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.Objects;

/**
 * Main application window shown after a user logs in.
 * Supports recipe searching, recipe details, and preferences.
 */
public final class MainWindow extends JFrame {

    public static final String SEARCH_VIEW = "search";
    public static final String FAVORITES_VIEW = "favorites";
    public static final String DETAILS_VIEW = "details";
    public static final String PREFERENCES_VIEW = "preferences";

    private final LogoutController logoutController;
    private final LogoutPresenter logoutPresenter;
    private final Runnable onLogout;
    private final AppBuilder.AppComponents components;

    private final CardLayout layout = new CardLayout();
    private final JPanel container = new JPanel(layout);

    public MainWindow(
            AppBuilder.AppComponents components,
            PreferencesView preferencesView,
            LogoutController logoutController,
            LogoutPresenter logoutPresenter,
            Runnable onLogout) {

        super("Recipe Finder");

        this.components = Objects.requireNonNull(components, "components");

        this.logoutController =
                Objects.requireNonNull(logoutController, "logoutController");

        this.logoutPresenter =
                Objects.requireNonNull(logoutPresenter, "logoutPresenter");

        this.onLogout =
                Objects.requireNonNull(onLogout, "onLogout");

        Objects.requireNonNull(preferencesView, "preferencesView");

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        ViewNavigator navigator =
                new ViewNavigator(container, layout);

        // Recipe details view.
        RecipeDetailsView detailsView = new RecipeDetailsView(
                components.detailsController,
                components.detailsViewModel);

        detailsView.setOnBack(
                () -> navigator.show(SEARCH_VIEW));

        // Recipe search view.
        SearchView searchView = new SearchView(
                components.searchController,
                components.searchViewModel,
                recipe -> {
                    detailsView.setOnBack(() -> navigator.show(SEARCH_VIEW));
                    navigator.show(DETAILS_VIEW);
                    detailsView.load(recipe.getKey());
                });

        FavoritesView favoritesView = new FavoritesView(
                components.sessionManager,
                components.loadFavoritesController,
                components.favoritesViewModel,
                components.removeFavoriteController,
                components.favoriteActionViewModel,
                components.recipeGateway,
                recipe -> {
                    detailsView.setOnBack(() -> navigator.show(FAVORITES_VIEW));
                    navigator.show(DETAILS_VIEW);
                    detailsView.load(recipe.getKey());
                });

        // Add views to CardLayout.
        container.add(searchView, SEARCH_VIEW);
        container.add(favoritesView, FAVORITES_VIEW);
        container.add(detailsView, DETAILS_VIEW);
        container.add(preferencesView, PREFERENCES_VIEW);

        // Application header.
        JLabel titleLabel = new JLabel("Recipe Finder");

        JButton searchButton = new JButton("Recipes");
        searchButton.addActionListener(
                event -> navigator.show(SEARCH_VIEW));

        JButton favoritesButton = new JButton("Saved");
        favoritesButton.addActionListener(event -> {
            favoritesView.refresh();
            navigator.show(FAVORITES_VIEW);
        });

        JButton preferencesButton = new JButton("Preferences");
        preferencesButton.addActionListener(
                event -> navigator.show(PREFERENCES_VIEW));

        JButton logoutButton = new JButton("Log out");
        logoutButton.addActionListener(
                event -> logOut());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        actions.add(searchButton);
        actions.add(favoritesButton);
        actions.add(preferencesButton);
        actions.add(logoutButton);

        JPanel header = new JPanel(new BorderLayout());
        header.add(titleLabel, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(container, BorderLayout.CENTER);

        setSize(720, 620);
        setLocationRelativeTo(null);

        // Show recipe search after login.
        navigator.show(SEARCH_VIEW);
    }

    /**
     * Logs out the current user and returns to the login window.
     */
    private void logOut() {

        logoutController.logout();

        LogoutViewModel viewModel =
                logoutPresenter.getViewModel();

        JOptionPane.showMessageDialog(
                this,
                viewModel.message(),
                viewModel.loggedOut()
                        ? "Logged out"
                        : "Logout failed",
                viewModel.loggedOut()
                        ? JOptionPane.INFORMATION_MESSAGE
                        : JOptionPane.ERROR_MESSAGE);

        if (viewModel.loggedOut()) {
            dispose();
            onLogout.run();
        }
    }

    /** Exposes the same session manager used by login and logout to session-aware screens. */
    public com.recipefinder.interfaces.SessionManager getSessionManager() {
        return components.sessionManager;
    }

    /** Returns the lookup backed by the same Favorites repository used by the Saved screen. */
    public com.recipefinder.interfaces.SavedRecipeLookup getSavedRecipeLookup() {
        return components.savedRecipeLookup;
    }
}
