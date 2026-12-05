
package com.recipefinder.ui;

import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBRecipeGateway;
import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBRecipeCandidateGateway;
import com.recipefinder.frameworks_drivers.persistence.json.JsonAccountRepository;
import com.recipefinder.frameworks_drivers.persistence.json.JsonFavoriteRepository;
import com.recipefinder.frameworks_drivers.persistence.json.JsonMealPlanRepository;
import com.recipefinder.frameworks_drivers.persistence.json.JsonPreferencesRepository;
import com.recipefinder.frameworks_drivers.session.InMemorySessionManager;

import com.recipefinder.interface_adapters.controllers.CreateAccountController;
import com.recipefinder.interface_adapters.controllers.GetRecipeDetailsController;
import com.recipefinder.interface_adapters.controllers.GetForYouController;
import com.recipefinder.interface_adapters.controllers.LoadFavoritesController;
import com.recipefinder.interface_adapters.controllers.LoadPreferencesController;
import com.recipefinder.interface_adapters.controllers.LoginController;
import com.recipefinder.interface_adapters.controllers.LogoutController;
import com.recipefinder.interface_adapters.controllers.RemoveFavoriteController;
import com.recipefinder.interface_adapters.controllers.SaveFavoriteController;
import com.recipefinder.interface_adapters.controllers.SearchRecipesController;
import com.recipefinder.interface_adapters.controllers.UpdatePreferencesController;

import com.recipefinder.interface_adapters.presenters.CreateAccountPresenter;
import com.recipefinder.interface_adapters.presenters.GetRecipeDetailsPresenter;
import com.recipefinder.interface_adapters.presenters.GetForYouPresenter;
import com.recipefinder.interface_adapters.presenters.LoadFavoritesPresenter;
import com.recipefinder.interface_adapters.presenters.LoadPreferencesPresenter;
import com.recipefinder.interface_adapters.presenters.LoginPresenter;
import com.recipefinder.interface_adapters.presenters.LogoutPresenter;
import com.recipefinder.interface_adapters.presenters.RemoveFavoritePresenter;
import com.recipefinder.interface_adapters.presenters.SaveFavoritePresenter;
import com.recipefinder.interface_adapters.presenters.SearchRecipesPresenter;
import com.recipefinder.interface_adapters.presenters.UpdatePreferencesPresenter;

import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.interface_adapters.viewmodels.FavoriteActionViewModel;
import com.recipefinder.interface_adapters.viewmodels.FavoritesViewModel;
import com.recipefinder.interface_adapters.viewmodels.ForYouViewModel;
import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;

import com.recipefinder.interfaces.AccountRepository;
import com.recipefinder.interfaces.FavoriteRepository;
import com.recipefinder.interfaces.MealPlanRepository;
import com.recipefinder.interfaces.PreferencesRepository;
import com.recipefinder.interfaces.RecipeGateway;
import com.recipefinder.interfaces.RecipeCandidateGateway;
import com.recipefinder.interfaces.SavedRecipeLookup;
import com.recipefinder.interfaces.SessionManager;

import com.recipefinder.ui.views.LoginView;
import com.recipefinder.ui.views.PreferencesView;
import com.recipefinder.ui.views.RegisterView;
import com.recipefinder.ui.windows.LoginWindow;
import com.recipefinder.ui.windows.MainWindow;

import com.recipefinder.usecases.account.createaccount.CreateAccountInteractor;
import com.recipefinder.usecases.account.login.LoginInteractor;
import com.recipefinder.usecases.account.logout.LogoutInteractor;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesInteractor;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteInteractor;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteInteractor;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesInteractor;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesInteractor;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInteractor;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInteractor;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouInteractor;
import com.recipefinder.usecases.recommendations.getforyou.RecipeEligibilityPolicy;
import com.recipefinder.usecases.recommendations.getforyou.RecipeRanker;

import java.nio.file.Path;
import javax.swing.SwingUtilities;

/**
 * Builds and connects account, preferences, Favorites, recipe search, and Swing components.
 */
public final class AppBuilder {

    private static final Path ACCOUNTS_FILE = Path.of("data", "accounts.json");
    private static final Path FAVORITES_FILE = Path.of("data", "favorites.json");
    private static final Path MEAL_PLANS_FILE = Path.of("data", "meal-plans.json");

    /** Shared by login, logout, Favorites, and later session-aware screens. */
    private final SessionManager sessionManager = new InMemorySessionManager();
    private final JsonFavoriteRepository favoriteRepository;
    private final MealPlanRepository mealPlanRepository;

    private final FavoritesViewModel favoritesViewModel = new FavoritesViewModel();
    private final FavoritesViewModel forYouFavoritesViewModel = new FavoritesViewModel();
    private final FavoritesViewModel weeklyFavoritesViewModel = new FavoritesViewModel();
    private final FavoriteActionViewModel favoriteActionViewModel = new FavoriteActionViewModel();
    private final ForYouViewModel forYouViewModel = new ForYouViewModel();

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
    private final LoadFavoritesController loadFavoritesController;
    private final LoadFavoritesController forYouLoadFavoritesController;
    private final LoadFavoritesController weeklyLoadFavoritesController;
    private final SaveFavoriteController saveFavoriteController;
    private final RemoveFavoriteController removeFavoriteController;
    private final GetForYouController getForYouController;
    private final RecipeGateway recipeGateway;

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
        public final LoadFavoritesController loadFavoritesController;
        public final LoadFavoritesController forYouLoadFavoritesController;
        public final LoadFavoritesController weeklyLoadFavoritesController;
        public final SaveFavoriteController saveFavoriteController;
        public final RemoveFavoriteController removeFavoriteController;
        public final FavoritesViewModel favoritesViewModel;
        public final FavoritesViewModel forYouFavoritesViewModel;
        public final FavoritesViewModel weeklyFavoritesViewModel;
        public final FavoriteActionViewModel favoriteActionViewModel;
        public final ForYouViewModel forYouViewModel;
        public final GetForYouController getForYouController;
        public final RecipeGateway recipeGateway;
        public final SessionManager sessionManager;
        public final SavedRecipeLookup savedRecipeLookup;
        public final MealPlanRepository mealPlanRepository;

        private AppComponents(
                SearchViewModel searchViewModel,
                RecipeDetailsViewModel detailsViewModel,
                SearchRecipesController searchController,
                GetRecipeDetailsController detailsController,
                LoadFavoritesController loadFavoritesController,
                LoadFavoritesController forYouLoadFavoritesController,
                LoadFavoritesController weeklyLoadFavoritesController,
                SaveFavoriteController saveFavoriteController,
                RemoveFavoriteController removeFavoriteController,
                FavoritesViewModel favoritesViewModel,
                FavoritesViewModel forYouFavoritesViewModel,
                FavoritesViewModel weeklyFavoritesViewModel,
                FavoriteActionViewModel favoriteActionViewModel,
                ForYouViewModel forYouViewModel,
                GetForYouController getForYouController,
                RecipeGateway recipeGateway,
                SessionManager sessionManager,
                SavedRecipeLookup savedRecipeLookup,
                MealPlanRepository mealPlanRepository) {

            this.searchViewModel = searchViewModel;
            this.detailsViewModel = detailsViewModel;
            this.searchController = searchController;
            this.detailsController = detailsController;
            this.loadFavoritesController = loadFavoritesController;
            this.forYouLoadFavoritesController = forYouLoadFavoritesController;
            this.weeklyLoadFavoritesController = weeklyLoadFavoritesController;
            this.saveFavoriteController = saveFavoriteController;
            this.removeFavoriteController = removeFavoriteController;
            this.favoritesViewModel = favoritesViewModel;
            this.forYouFavoritesViewModel = forYouFavoritesViewModel;
            this.weeklyFavoritesViewModel = weeklyFavoritesViewModel;
            this.favoriteActionViewModel = favoriteActionViewModel;
            this.forYouViewModel = forYouViewModel;
            this.getForYouController = getForYouController;
            this.recipeGateway = recipeGateway;
            this.sessionManager = sessionManager;
            this.savedRecipeLookup = savedRecipeLookup;
            this.mealPlanRepository = mealPlanRepository;
        }
    }

    public AppBuilder() {

        // Account and preferences dependencies
        AccountRepository accountRepository =
                new JsonAccountRepository(ACCOUNTS_FILE);

        PreferencesRepository preferencesRepository =
                new JsonPreferencesRepository(ACCOUNTS_FILE);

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
        recipeGateway =
                new TheMealDBRecipeGateway();

        favoriteRepository = new JsonFavoriteRepository(FAVORITES_FILE);
        mealPlanRepository = new JsonMealPlanRepository(MEAL_PLANS_FILE);
        LoadFavoritesPresenter loadFavoritesPresenter = new LoadFavoritesPresenter(favoritesViewModel);
        SaveFavoritePresenter saveFavoritePresenter = new SaveFavoritePresenter(favoriteActionViewModel);
        RemoveFavoritePresenter removeFavoritePresenter = new RemoveFavoritePresenter(favoriteActionViewModel);
        loadFavoritesController = new LoadFavoritesController(
                new LoadFavoritesInteractor(favoriteRepository, loadFavoritesPresenter));
        LoadFavoritesPresenter forYouLoadFavoritesPresenter =
                new LoadFavoritesPresenter(forYouFavoritesViewModel);
        forYouLoadFavoritesController = new LoadFavoritesController(
                new LoadFavoritesInteractor(favoriteRepository, forYouLoadFavoritesPresenter));
        LoadFavoritesPresenter weeklyLoadFavoritesPresenter =
                new LoadFavoritesPresenter(weeklyFavoritesViewModel);
        weeklyLoadFavoritesController = new LoadFavoritesController(
                new LoadFavoritesInteractor(favoriteRepository, weeklyLoadFavoritesPresenter));
        saveFavoriteController = new SaveFavoriteController(
                new SaveFavoriteInteractor(favoriteRepository, saveFavoritePresenter));
        removeFavoriteController = new RemoveFavoriteController(
                new RemoveFavoriteInteractor(favoriteRepository, removeFavoritePresenter));

        RecipeCandidateGateway candidateGateway = new TheMealDBRecipeCandidateGateway();
        GetForYouPresenter forYouPresenter = new GetForYouPresenter(forYouViewModel);
        GetForYouInteractor forYouInteractor = new GetForYouInteractor(
                preferencesRepository,
                candidateGateway,
                new RecipeRanker(new RecipeEligibilityPolicy()),
                forYouPresenter);
        getForYouController = new GetForYouController(forYouInteractor, forYouViewModel);

        searchViewModel = new SearchViewModel();
        detailsViewModel = new RecipeDetailsViewModel();

        SearchRecipesPresenter searchPresenter =
                new SearchRecipesPresenter(searchViewModel);

        SearchRecipesInteractor searchInteractor =
                new SearchRecipesInteractor(
                        recipeGateway,
                        searchPresenter);

        searchController = new SearchRecipesController(
                searchInteractor,
                searchViewModel);

        GetRecipeDetailsPresenter detailsPresenter =
                new GetRecipeDetailsPresenter(detailsViewModel);

        GetRecipeDetailsInteractor detailsInteractor =
                new GetRecipeDetailsInteractor(
                        recipeGateway,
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
                detailsController,
                loadFavoritesController,
                forYouLoadFavoritesController,
                weeklyLoadFavoritesController,
                saveFavoriteController,
                removeFavoriteController,
                favoritesViewModel,
                forYouFavoritesViewModel,
                weeklyFavoritesViewModel,
                favoriteActionViewModel,
                forYouViewModel,
                getForYouController,
                recipeGateway,
                sessionManager,
                favoriteRepository,
                mealPlanRepository);
    }

    /** Gives session-aware features the same lookup used by Favorites and weekly scheduling. */
    public SavedRecipeLookup getSavedRecipeLookup() {
        return favoriteRepository;
    }

    /** Returns the same session manager used by account login and logout. */
    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /**
     * Starts the login and registration window
     * on Swing's event thread.
     */
    public void start() {
        UiTheme.install();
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
                getRecipeComponents(),
                preferencesView,
                logoutController,
                logoutPresenter,
                this::showLoginWindow);

        mainWindow.setVisible(true);
    }
}
