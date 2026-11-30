package com.recipefinder.ui;

import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBRecipeGateway;
import com.recipefinder.interface_adapters.controllers.GetRecipeDetailsController;
import com.recipefinder.interface_adapters.controllers.SearchRecipesController;
import com.recipefinder.interface_adapters.presenters.GetRecipeDetailsPresenter;
import com.recipefinder.interface_adapters.presenters.SearchRecipesPresenter;
import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInteractor;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInteractor;

public final class AppBuilder {
    public static final class AppComponents {
        public final SearchViewModel searchViewModel;
        public final RecipeDetailsViewModel detailsViewModel;
        public final SearchRecipesController searchController;
        public final GetRecipeDetailsController detailsController;

        private AppComponents(SearchViewModel searchViewModel,
                              RecipeDetailsViewModel detailsViewModel,
                              SearchRecipesController searchController,
                              GetRecipeDetailsController detailsController) {
            this.searchViewModel = searchViewModel;
            this.detailsViewModel = detailsViewModel;
            this.searchController = searchController;
            this.detailsController = detailsController;
        }
    }

    private AppBuilder() {}

    public static AppComponents build() {
        TheMealDBRecipeGateway gateway = new TheMealDBRecipeGateway();
        SearchViewModel searchViewModel = new SearchViewModel();
        RecipeDetailsViewModel detailsViewModel = new RecipeDetailsViewModel();

        SearchRecipesPresenter searchPresenter = new SearchRecipesPresenter(searchViewModel);
        SearchRecipesInteractor searchInteractor = new SearchRecipesInteractor(gateway, searchPresenter);
        SearchRecipesController searchController =
                new SearchRecipesController(searchInteractor, searchViewModel);

        GetRecipeDetailsPresenter detailsPresenter =
                new GetRecipeDetailsPresenter(detailsViewModel);
        GetRecipeDetailsInteractor detailsInteractor =
                new GetRecipeDetailsInteractor(gateway, detailsPresenter);
        GetRecipeDetailsController detailsController =
                new GetRecipeDetailsController(detailsInteractor, detailsViewModel);

        return new AppComponents(searchViewModel, detailsViewModel,
                searchController, detailsController);
    }
}
