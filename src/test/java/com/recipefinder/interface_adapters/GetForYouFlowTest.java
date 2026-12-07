package com.recipefinder.interface_adapters;

import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.controllers.GetForYouController;
import com.recipefinder.interface_adapters.presenters.GetForYouPresenter;
import com.recipefinder.interface_adapters.viewmodels.ForYouViewModel;
import com.recipefinder.interfaces.PreferencesRepository;
import com.recipefinder.interfaces.RecipeCandidateGateway;
import com.recipefinder.usecases.recommendations.MockRecipeCandidateGateway;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouInteractor;
import com.recipefinder.usecases.recommendations.getforyou.RecipeEligibilityPolicy;
import com.recipefinder.usecases.recommendations.getforyou.RecipeRanker;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the For You wiring: controller, interactor, presenter and view model, as in AppBuilder. */
class GetForYouFlowTest {

    private static final UserId USER = new UserId("user-1");

    @Test
    void recommendationsReachTheViewModel() {
        ForYouViewModel viewModel = new ForYouViewModel();

        controller(new MockRecipeCandidateGateway(), viewModel).execute(USER);

        assertEquals(12, viewModel.getRecommendations().size());
        assertEquals("", viewModel.getErrorMessage());
        assertFalse(viewModel.isLoading());
    }

    @Test
    void catalogFailureShowsAnErrorInsteadOfResults() {
        ForYouViewModel viewModel = new ForYouViewModel();
        RecipeCandidateGateway offline = limit -> {
            throw new IOException("offline");
        };

        controller(offline, viewModel).execute(USER);

        assertTrue(viewModel.getRecommendations().isEmpty());
        assertTrue(viewModel.getErrorMessage().startsWith("Recipes are unavailable"));
        assertFalse(viewModel.isLoading());
    }

    private static GetForYouController controller(RecipeCandidateGateway gateway, ForYouViewModel viewModel) {
        PreferencesRepository noSavedPreferences = new PreferencesRepository() {
            @Override
            public Optional<FoodPreferences> findByUserId(UserId userId) {
                return Optional.empty();
            }

            @Override
            public void save(UserId userId, FoodPreferences preferences) {
            }
        };
        GetForYouInteractor interactor = new GetForYouInteractor(noSavedPreferences, gateway,
                new RecipeRanker(new RecipeEligibilityPolicy()), new GetForYouPresenter(viewModel));
        return new GetForYouController(interactor, viewModel);
    }
}