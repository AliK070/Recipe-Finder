
package com.recipefinder.ui;

import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBRecipeGateway;
import com.recipefinder.frameworks_drivers.persistence.json.JsonAccountRepository;
import com.recipefinder.frameworks_drivers.persistence.json.JsonPreferencesRepository;
import com.recipefinder.frameworks_drivers.session.InMemorySessionManager;

import com.recipefinder.interface_adapters.controllers.CreateAccountController;
import com.recipefinder.interface_adapters.controllers.GetRecipeDetailsController;
import com.recipefinder.interface_adapters.controllers.LoadPreferencesController;
import com.recipefinder.interface_adapters.controllers.LoginController;
import com.recipefinder.interface_adapters.controllers.LogoutController;
import com.recipefinder.interface_adapters.controllers.SearchRecipesController;
import com.recipefinder.interface_adapters.controllers.UpdatePreferencesController;

import com.recipefinder.interface_adapters.presenters.CreateAccountPresenter;
import com.recipefinder.interface_adapters.presenters.GetRecipeDetailsPresenter;
import com.recipefinder.interface_adapters.presenters.LoadPreferencesPresenter;
import com.recipefinder.interface_adapters.presenters.LoginPresenter;
import com.recipefinder.interface_adapters.presenters.LogoutPresenter;
import com.recipefinder.interface_adapters.presenters.SearchRecipesPresenter;
import com.recipefinder.interface_adapters.presenters.UpdatePreferencesPresenter;

import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;

import com.recipefinder.interfaces.AccountRepository;
import com.recipefinder.interfaces.PreferencesRepository;
import com.recipefinder.interfaces.SessionManager;

import com.recipefinder.ui.views.LoginView;
import com.recipefinder.ui.views.PreferencesView;
import com.recipefinder.ui.views.RegisterView;
import com.recipefinder.ui.windows.LoginWindow;
import com.recipefinder.ui.windows.MainWindow;

import com.recipefinder.usecases.account.createaccount.CreateAccountInteractor;
import com.recipefinder.usecases.account.login.LoginInteractor;
import com.recipefinder.usecases.account.logout.LogoutInteractor;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesInteractor;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesInteractor;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInteractor;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInteractor;

import java.nio.file.Path;
import javax.swing.SwingUtilities;

/**
 * Builds and connects the account, preferences, recipe search,
 * recipe details, and Swing application components.
 */
public final class AppBuilder {

    private static final Path ACCOUNTS_FILE = Path.of("data", "accounts.json");

    // Account and preferences presenters
    private final CreateAccountPresenter createAccountPresenter =
            new CreateAccountPresenter();
    private final LoginPresenter loginPresenter =
            new LoginPresenter();
    private final LogoutPresenter logoutPresenter =
            new LogoutPresenter();
    private final LoadPreferencesPresenter loadPreferencesPresenter =
            new LoadPreferencesPresenter();
    private final UpdatePreferencesPresenter updatePreferencesPresenter =
            new UpdatePreferencesPresenter();

    // Account and preferences controllers
    private final CreateAccountController createAccountController;
    private final LoginController loginController;
    private final LogoutController logoutController;
    private final LoadPreferencesController loadPreferencesController;
    private final UpdatePreferencesController updatePreferencesController;

    // Recipe search and details components
    private final SearchViewModel searchViewModel;
    private final RecipeDetailsViewModel detailsViewModel;
    private final SearchRecipesController searchController;
    private final GetRecipeDetailsController detailsController;

    // Application windows
    private LoginWindow loginWindow;
    private MainWindow mainWindow;

    /**
     * Holds the recipe-related components for use by recipe views.
     */
    public static final class AppComponents {
        public final SearchViewModel searchViewModel;
        public final RecipeDetailsViewModel detailsViewModel;
        public final SearchRecipesController searchController;
        public final GetRecipeDetailsController detailsController;

        private AppComponents(
                SearchViewModel searchViewModel,
                RecipeDetailsViewModel detailsViewModel,
                SearchRecipesController searchController,
                GetRecipeDetailsController detailsController) {

            this.searchViewModel = searchViewModel;
            this.detailsViewModel = detailsViewModel;
            this.searchController = searchController;
            this.detailsController = detailsController;
        }
    }

    public AppBuilder() {

        // Account and preferences dependencies
        AccountRepository accountRepository =
                new JsonAccountRepository(ACCOUNTS_FILE);

        PreferencesRepository preferencesRepository =
                new JsonPreferencesRepository(ACCOUNTS_FILE);

        SessionManager sessionManager =
                new InMemorySessionManager();

        createAccountController = new CreateAccountController(
                new CreateAccountInteractor(
                        accountRepository,
                        createAccountPresenter));

        loginController = new LoginController(
                new LoginInteractor(
                        accountRepository,
                        sessionManager,
                        loginPresenter));

        logoutController = new LogoutController(
                new LogoutInteractor(
                        sessionManager,
                        logoutPresenter));

        loadPreferencesController = new LoadPreferencesController(
                new LoadPreferencesInteractor(
                        preferencesRepository,
                        loadPreferencesPresenter));

        updatePreferencesController = new UpdatePreferencesController(
                new UpdatePreferencesInteractor(
                        accountRepository,
                        preferencesRepository,
                        updatePreferencesPresenter));

        // Recipe search and details dependencies
        TheMealDBRecipeGateway gateway =
                new TheMealDBRecipeGateway();

        searchViewModel = new SearchViewModel();
        detailsViewModel = new RecipeDetailsViewModel();

        SearchRecipesPresenter searchPresenter =
                new SearchRecipesPresenter(searchViewModel);

        SearchRecipesInteractor searchInteractor =
                new SearchRecipesInteractor(
                        gateway,
                        searchPresenter);

        searchController = new SearchRecipesController(
                searchInteractor,
                searchViewModel);

        GetRecipeDetailsPresenter detailsPresenter =
                new GetRecipeDetailsPresenter(detailsViewModel);

        GetRecipeDetailsInteractor detailsInteractor =
                new GetRecipeDetailsInteractor(
                        gateway,
                        detailsPresenter);

        detailsController = new GetRecipeDetailsController(
                detailsInteractor,
                detailsViewModel);
    }

    /**
     * Provides access to the recipe-related components.
     */
    public AppComponents getRecipeComponents() {
        return new AppComponents(
                searchViewModel,
                detailsViewModel,
                searchController,
                detailsController);
    }

    /**
     * Starts the login and registration window
     * on Swing's event thread.
     */
    public void start() {
        SwingUtilities.invokeLater(this::showLoginWindow);
    }

    private void showLoginWindow() {

        if (mainWindow != null) {
            mainWindow.dispose();
            mainWindow = null;
        }

        LoginView loginView = new LoginView(
                loginController,
                loginPresenter,
                this::showMainWindow);

        RegisterView registerView = new RegisterView(
                createAccountController,
                createAccountPresenter);

        loginWindow = new LoginWindow(
                loginView,
                registerView);

        loginWindow.setVisible(true);
    }

    private void showMainWindow(UserId userId) {

        if (loginWindow != null) {
            loginWindow.dispose();
            loginWindow = null;
        }

        PreferencesView preferencesView = new PreferencesView(
                userId,
                loadPreferencesController,
                loadPreferencesPresenter,
                updatePreferencesController,
                updatePreferencesPresenter);

        mainWindow = new MainWindow(
                preferencesView,
                logoutController,
                logoutPresenter,
                this::showLoginWindow);

        mainWindow.setVisible(true);
    }
}
