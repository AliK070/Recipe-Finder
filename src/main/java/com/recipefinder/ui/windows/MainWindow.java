
package com.recipefinder.ui.windows;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.controllers.LogoutController;
import com.recipefinder.interface_adapters.presenters.LogoutPresenter;
import com.recipefinder.interface_adapters.viewmodels.LogoutViewModel;
import com.recipefinder.ui.AppBuilder;
import com.recipefinder.ui.AppLogo;
import com.recipefinder.ui.UiTheme;
import com.recipefinder.ui.navigation.ViewNavigator;
import com.recipefinder.ui.views.FavoritesView;
import com.recipefinder.ui.views.ForYouView;
import com.recipefinder.ui.views.PreferencesView;
import com.recipefinder.ui.views.RecipeDetailsView;
import com.recipefinder.ui.views.SearchView;
import com.recipefinder.ui.weekly.WeeklyPlannerFactory;
import com.recipefinder.ui.weekly.WeeklyPlannerFeature;

/**
 * Main application window shown after a user logs in.
 * Supports recipe searching, recipe details, and preferences.
 */
public final class MainWindow extends JFrame {

    public static final String SEARCH_VIEW = "search";
    public static final String FOR_YOU_VIEW = "for-you";
    public static final String FAVORITES_VIEW = "favorites";
    public static final String DETAILS_VIEW = "details";
    public static final String PREFERENCES_VIEW = "preferences";
    public static final String WEEKLY_PLANNER_VIEW = "weekly-planner";

    private final LogoutController logoutController;
    private final LogoutPresenter logoutPresenter;
    private final Runnable onLogout;
    private final AppBuilder.AppComponents components;
    private ViewNavigator navigator;
    private RecipeDetailsView detailsView;
    private SearchView searchView;
    private ForYouView forYouView;
    private FavoritesView favoritesView;
    private WeeklyPlannerFeature weeklyPlannerFeature;

    private final Object weeklyFavoritesLoadLock = new Object();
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
        getContentPane().setBackground(UiTheme.PAGE);

        navigator = new ViewNavigator(container, layout);
        container.setBackground(UiTheme.PAGE);

        // Recipe details view.
        detailsView = new RecipeDetailsView(
                components.detailsController,
                components.detailsViewModel);

        detailsView.setOnBack(
                () -> navigator.show(SEARCH_VIEW));

        // Recipe search view.
        searchView = new SearchView(
                components.searchController,
                components.searchViewModel,
                recipe -> showRecipeDetails(recipe, SEARCH_VIEW),
                this::toggleFavoriteFromSearch);
        searchView.setFavoriteActionsEnabled(false);

        forYouView = new ForYouView(
                components.forYouViewModel,
                recipe -> showRecipeDetails(recipe, FOR_YOU_VIEW),
                this::toggleFavoriteFromForYou);

        favoritesView = new FavoritesView(
                components.sessionManager,
                components.loadFavoritesController,
                components.favoritesViewModel,
                components.removeFavoriteController,
                components.favoriteActionViewModel,
                components.recipeGateway,
                recipe -> showRecipeDetails(recipe, FAVORITES_VIEW));
        favoritesView.setOnFavoritesChanged(() -> {
            refreshForYouFavoriteKeys();
            loadWeeklySavedRecipes();
        });
        weeklyPlannerFeature = WeeklyPlannerFactory.create(
                components.mealPlanRepository,
                components.sessionManager::getCurrentUserId,
                components.savedRecipeLookup,
                components.recipeGateway,
                LocalDate.now());

        weeklyPlannerFeature.setOnRecipeRequested(
                key -> showRecipeDetails(key, WEEKLY_PLANNER_VIEW));


        // Add views to CardLayout.
        container.add(searchView, SEARCH_VIEW);
        container.add(forYouView, FOR_YOU_VIEW);
        container.add(favoritesView, FAVORITES_VIEW);
        container.add(weeklyPlannerFeature.getView(), WEEKLY_PLANNER_VIEW);
        container.add(detailsView, DETAILS_VIEW);
        container.add(preferencesView, PREFERENCES_VIEW);

        // Application header.
        JLabel titleLabel = new JLabel("Recipe Finder");
        titleLabel.setFont(titleLabel.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        titleLabel.setForeground(UiTheme.ACCENT_DARK);

        JPanel brand = new JPanel(new BorderLayout(8, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(AppLogo.scaledIcon(40)), BorderLayout.WEST);
        brand.add(titleLabel, BorderLayout.CENTER);

        JButton searchButton = new JButton("Recipes");
        UiTheme.styleSecondaryButton(searchButton);
        searchButton.addActionListener(event -> {
            navigator.show(SEARCH_VIEW);
            refreshForYouFavoriteKeys();
        });

        JButton forYouButton = new JButton("For You");
        UiTheme.styleSecondaryButton(forYouButton);
        forYouButton.addActionListener(event -> {
            navigator.show(FOR_YOU_VIEW);
            loadForYou();
        });

        JButton favoritesButton = new JButton("Saved");
        UiTheme.styleSecondaryButton(favoritesButton);
        favoritesButton.addActionListener(event -> {
            favoritesView.refresh();
            navigator.show(FAVORITES_VIEW);
        });

        JButton weeklyPlannerButton = new JButton("Weekly plan");
        UiTheme.styleSecondaryButton(weeklyPlannerButton);
        weeklyPlannerButton.addActionListener(event -> {
            navigator.show(WEEKLY_PLANNER_VIEW);
            weeklyPlannerFeature.open();
            loadWeeklySavedRecipes();
        });

        JButton preferencesButton = new JButton("Preferences");
        UiTheme.styleSecondaryButton(preferencesButton);
        preferencesButton.addActionListener(
                event -> navigator.show(PREFERENCES_VIEW));

        JButton logoutButton = new JButton("Log out");
        UiTheme.styleSecondaryButton(logoutButton);
        logoutButton.addActionListener(
                event -> logOut());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        actions.add(searchButton);
        actions.add(forYouButton);
        actions.add(favoritesButton);
        actions.add(weeklyPlannerButton);
        actions.add(preferencesButton);
        actions.add(logoutButton);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.SURFACE);
        header.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                javax.swing.BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        header.add(brand, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);

        setIconImage(AppLogo.windowIcon());
        add(header, BorderLayout.NORTH);
        add(container, BorderLayout.CENTER);

        setMinimumSize(new java.awt.Dimension(1140, 740));
        setSize(1080, 850);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                weeklyPlannerFeature.close();
                forYouView.close();
            }
        });

        // Show recipe search after login.
        navigator.show(SEARCH_VIEW);
        refreshForYouFavoriteKeys();
    }

    private void showRecipeDetails(RecipeSummary recipe, String returnView) {
        showRecipeDetails(recipe.getKey(), returnView);
    }

    private void showRecipeDetails(RecipeKey recipeKey, String returnView) {
        detailsView.setOnBack(() -> navigator.show(returnView));
        navigator.show(DETAILS_VIEW);
        detailsView.load(recipeKey);
    }

    private void loadForYou() {
        UserId userId = components.sessionManager.getCurrentUserId().orElse(null);
        if (userId == null) {
            components.getForYouController.execute(null);
            forYouView.showFavoriteLoadError("Sign in to load saved status.");
            searchView.showFavoriteLoadError("Sign in to load saved status.");
            return;
        }

        forYouView.setFavoriteActionsEnabled(false);
        searchView.setFavoriteActionsEnabled(false);
        components.forYouViewModel.setLoading(true);
        components.forYouViewModel.setErrorMessage("");

        new SwingWorker<FavoriteLoadResult, Void>() {
            @Override
            protected FavoriteLoadResult doInBackground() {
                components.forYouLoadFavoritesController.load(userId);
                boolean success = components.forYouFavoritesViewModel.isSuccess();
                Set<com.recipefinder.entities.RecipeKey> keys =
                        components.forYouFavoritesViewModel.getRecipeKeys();
                String message = components.forYouFavoritesViewModel.getMessage();

                components.getForYouController.execute(userId);
                return new FavoriteLoadResult(success, keys, message);
            }

            @Override
            protected void done() {
                if (!components.sessionManager.getCurrentUserId()
                        .filter(userId::equals).isPresent()) {
                    return;
                }
                try {
                    FavoriteLoadResult result = get();
                    if (result.success()) {
                        forYouView.setFavoriteKeys(result.recipeKeys());
                        forYouView.setFavoriteActionsEnabled(true);
                        searchView.setFavoriteKeys(result.recipeKeys());
                        searchView.setFavoriteActionsEnabled(true);
                    } else {
                        forYouView.showFavoriteLoadError(result.message());
                        searchView.showFavoriteLoadError(result.message());
                    }
                } catch (Exception exception) {
                    components.forYouViewModel.setErrorMessage(
                            "Could not load recommendations. Please try again.");
                    forYouView.showFavoriteLoadError(
                            "Could not load saved recipes. Please try again.");
                    searchView.showFavoriteLoadError(
                            "Could not load saved recipes. Please try again.");
                }
            }
        }.execute();
    }

    private void loadWeeklySavedRecipes() {
        UserId userId = components.sessionManager.getCurrentUserId().orElse(null);
        if (userId == null) {
            return;
        }

        long requestId = weeklyPlannerFeature.beginSavedRecipesLoad();
        if (requestId == WeeklyPlannerFeature.NO_FAVORITES_REQUEST) {
            return;
        }

        new SwingWorker<FavoriteLoadResult, Void>() {
            @Override
            protected FavoriteLoadResult doInBackground() {
                synchronized (weeklyFavoritesLoadLock) {
                    components.weeklyLoadFavoritesController.load(userId);

                    return new FavoriteLoadResult(
                            components.weeklyFavoritesViewModel.isSuccess(),
                            components.weeklyFavoritesViewModel.getRecipeKeys(),
                            components.weeklyFavoritesViewModel.getMessage());
                }
            }

            @Override
            protected void done() {
                try {
                    FavoriteLoadResult result = get();
                    if (result.success()) {
                        weeklyPlannerFeature.acceptSavedRecipeKeys(
                                requestId, List.copyOf(result.recipeKeys()));
                    } else {
                        weeklyPlannerFeature.showSavedRecipesError(
                                requestId,
                                result.message().isBlank()
                                        ? "Could not load saved recipes. Please try again."
                                        : result.message());
                    }
                } catch (Exception exception) {
                    weeklyPlannerFeature.showSavedRecipesError(
                            requestId,
                            "Could not load saved recipes. Please try again.");
                }
            }
        }.execute();
    }

    private void refreshForYouFavoriteKeys() {
        UserId userId = components.sessionManager.getCurrentUserId().orElse(null);
        if (userId == null) {
            forYouView.showFavoriteLoadError("Sign in to load saved status.");
            searchView.showFavoriteLoadError("Sign in to load saved status.");
            return;
        }

        forYouView.setFavoriteActionsEnabled(false);
        searchView.setFavoriteActionsEnabled(false);

        new SwingWorker<FavoriteLoadResult, Void>() {
            @Override
            protected FavoriteLoadResult doInBackground() {
                components.forYouLoadFavoritesController.load(userId);
                return new FavoriteLoadResult(
                        components.forYouFavoritesViewModel.isSuccess(),
                        components.forYouFavoritesViewModel.getRecipeKeys(),
                        components.forYouFavoritesViewModel.getMessage());
            }

            @Override
            protected void done() {
                if (!components.sessionManager.getCurrentUserId()
                        .filter(userId::equals).isPresent()) {
                    return;
                }
                try {
                    FavoriteLoadResult result = get();
                    if (result.success()) {
                        forYouView.setFavoriteKeys(result.recipeKeys());
                        forYouView.setFavoriteActionsEnabled(true);
                        searchView.setFavoriteKeys(result.recipeKeys());
                        searchView.setFavoriteActionsEnabled(true);
                    } else {
                        forYouView.showFavoriteLoadError(result.message());
                        searchView.showFavoriteLoadError(result.message());
                    }
                } catch (Exception exception) {
                    forYouView.showFavoriteLoadError(
                            "Could not load saved recipes. Please try again.");
                    searchView.showFavoriteLoadError(
                            "Could not load saved recipes. Please try again.");
                }
            }
        }.execute();
    }

    private void toggleFavoriteFromForYou(RecipeSummary recipe) {
        toggleFavorite(recipe, forYouView.isFavorite(recipe.getKey()));
    }

    private void toggleFavoriteFromSearch(RecipeSummary recipe) {
        toggleFavorite(recipe, searchView.isFavorite(recipe.getKey()));
    }

    private void toggleFavorite(RecipeSummary recipe, boolean currentlySaved) {
        UserId userId = components.sessionManager.getCurrentUserId().orElse(null);
        if (userId == null) {
            forYouView.showFavoriteActionMessage(
                    "Sign in to update saved recipes.", true);
            searchView.showFavoriteActionMessage(
                    "Sign in to update saved recipes.", true);
            return;
        }

        forYouView.setFavoriteActionsEnabled(false);
        searchView.setFavoriteActionsEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                if (currentlySaved) {
                    components.removeFavoriteController.remove(userId, recipe.getKey());
                } else {
                    components.saveFavoriteController.save(userId, recipe);
                }
                return components.favoriteActionViewModel.isSuccess();
            }

            @Override
            protected void done() {
                if (!components.sessionManager.getCurrentUserId()
                        .filter(userId::equals).isPresent()) {
                    return;
                }
                try {
                    if (get()) {
                        forYouView.updateFavorite(recipe.getKey(), !currentlySaved);
                        searchView.updateFavorite(recipe.getKey(), !currentlySaved);
                        favoritesView.refresh();
                        loadWeeklySavedRecipes();
                        forYouView.showFavoriteActionMessage(
                                components.favoriteActionViewModel.getMessage(), false);
                        searchView.showFavoriteActionMessage(
                                components.favoriteActionViewModel.getMessage(), false);
                    } else {
                        forYouView.showFavoriteActionMessage(
                                components.favoriteActionViewModel.getMessage(), true);
                        searchView.showFavoriteActionMessage(
                                components.favoriteActionViewModel.getMessage(), true);
                    }
                } catch (Exception exception) {
                    forYouView.showFavoriteActionMessage(
                            "Could not update saved recipes. Please try again.", true);
                    searchView.showFavoriteActionMessage(
                            "Could not update saved recipes. Please try again.", true);
                } finally {
                    forYouView.setFavoriteActionsEnabled(true);
                    searchView.setFavoriteActionsEnabled(true);
                }
            }
        }.execute();
    }

    private record FavoriteLoadResult(
            boolean success,
            Set<com.recipefinder.entities.RecipeKey> recipeKeys,
            String message) {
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
            weeklyPlannerFeature.close();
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
