package com.recipefinder.usecases.recommendations;

import com.recipefinder.entities.Allergen;
import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.PreferencesRepository;
import com.recipefinder.interfaces.RecipeCandidateGateway;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouInputData;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouInteractor;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouOutputBoundary;
import com.recipefinder.usecases.recommendations.getforyou.GetForYouOutputData;
import com.recipefinder.usecases.recommendations.getforyou.RecipeEligibilityPolicy;
import com.recipefinder.usecases.recommendations.getforyou.RecipeRanker;
import com.recipefinder.usecases.recommendations.getforyou.RecommendedRecipe;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetForYouInteractorTest {

    private static final UserId USER = new UserId("user-1");

    @Test
    void ranksMockCandidatesUsingSavedPreferences() {
        FoodPreferences vegetarianEggFree = new FoodPreferences(DietaryType.VEGETARIAN,
                Set.of(Allergen.EGGS), Set.of(), Set.of("Italian"), Set.of());
        RecordingPresenter presenter = new RecordingPresenter();

        interactor(new FixedPreferences(Optional.of(vegetarianEggFree)),
                new MockRecipeCandidateGateway(), presenter).execute(new GetForYouInputData(USER));

        assertNull(presenter.failure);
        List<RecommendedRecipe> recipes = presenter.success.recipes();
        assertEquals(3, recipes.size());
        assertEquals("Vegetable Lasagne", recipes.get(0).name());
        assertEquals("Matches your preferred cuisine", recipes.get(0).reason());
        assertEquals("", presenter.success.message());
    }

    @Test
    void usesDefaultPreferencesWhenNoneAreSaved() {
        RecordingPresenter presenter = new RecordingPresenter();

        interactor(new FixedPreferences(Optional.empty()), new MockRecipeCandidateGateway(), presenter)
                .execute(new GetForYouInputData(USER));

        assertEquals(12, presenter.success.recipes().size());
    }

    @Test
    void requestsTwentyFourCandidates() {
        RecordingGateway gateway = new RecordingGateway();

        interactor(new FixedPreferences(Optional.empty()), gateway, new RecordingPresenter())
                .execute(new GetForYouInputData(USER));

        assertEquals(24, gateway.requestedLimit);
    }

    @Test
    void noEligibleRecipesIsSuccessWithAMessage() {
        RecordingPresenter presenter = new RecordingPresenter();

        interactor(new FixedPreferences(Optional.empty()), limit -> List.of(), presenter)
                .execute(new GetForYouInputData(USER));

        assertNull(presenter.failure);
        assertTrue(presenter.success.recipes().isEmpty());
        assertTrue(presenter.success.message().startsWith("No recipes match"));
    }

    @Test
    void unavailableCatalogIsAFailure() {
        RecordingPresenter presenter = new RecordingPresenter();
        RecipeCandidateGateway offline = limit -> {
            throw new IOException("offline");
        };

        interactor(new FixedPreferences(Optional.empty()), offline, presenter)
                .execute(new GetForYouInputData(USER));

        assertNull(presenter.success);
        assertTrue(presenter.failure.startsWith("Recipes are unavailable"));
    }

    @Test
    void unexpectedCatalogErrorIsAFailure() {
        RecordingPresenter presenter = new RecordingPresenter();
        RecipeCandidateGateway broken = limit -> {
            throw new IllegalStateException("bad data");
        };

        interactor(new FixedPreferences(Optional.empty()), broken, presenter)
                .execute(new GetForYouInputData(USER));

        assertTrue(presenter.failure.startsWith("Recipes are unavailable"));
    }

    @Test
    void preferencesFailureIsAFailureAndSkipsTheCatalog() {
        RecordingPresenter presenter = new RecordingPresenter();
        RecordingGateway gateway = new RecordingGateway();

        interactor(new BrokenPreferences(), gateway, presenter).execute(new GetForYouInputData(USER));

        assertTrue(presenter.failure.startsWith("Couldn't load your preferences"));
        assertEquals(-1, gateway.requestedLimit);
    }

    @Test
    void missingUserIsAFailure() {
        RecordingPresenter presenter = new RecordingPresenter();

        interactor(new FixedPreferences(Optional.empty()), new MockRecipeCandidateGateway(), presenter)
                .execute(new GetForYouInputData(null));

        assertTrue(presenter.failure.startsWith("Sign in"));
    }

    @Test
    void missingInputIsAFailure() {
        RecordingPresenter presenter = new RecordingPresenter();

        interactor(new FixedPreferences(Optional.empty()), new MockRecipeCandidateGateway(), presenter)
                .execute(null);

        assertTrue(presenter.failure.startsWith("Sign in"));
    }

    @Test
    void rejectsMissingDependencies() {
        PreferencesRepository prefs = new FixedPreferences(Optional.empty());
        RecipeCandidateGateway gateway = new MockRecipeCandidateGateway();
        RecipeRanker ranker = new RecipeRanker(new RecipeEligibilityPolicy());
        RecordingPresenter presenter = new RecordingPresenter();

        assertThrows(NullPointerException.class,
                () -> new GetForYouInteractor(null, gateway, ranker, presenter));
        assertThrows(NullPointerException.class,
                () -> new GetForYouInteractor(prefs, null, ranker, presenter));
        assertThrows(NullPointerException.class,
                () -> new GetForYouInteractor(prefs, gateway, null, presenter));
        assertThrows(NullPointerException.class,
                () -> new GetForYouInteractor(prefs, gateway, ranker, null));
    }

    @Test
    void outputDataDefaultsMissingMessageToEmpty() {
        assertEquals("", new GetForYouOutputData(List.of(), null).message());
    }

    @Test
    void recommendedRecipeRequiresKeyAndReason() {
        RecipeKey key = new RecipeKey("test", "1");

        assertThrows(NullPointerException.class,
                () -> new RecommendedRecipe(null, "n", "c", "q", "", 0, "reason"));
        assertThrows(NullPointerException.class,
                () -> new RecommendedRecipe(key, "n", "c", "q", "", 0, null));
    }

    private static GetForYouInteractor interactor(PreferencesRepository preferences,
                                                  RecipeCandidateGateway gateway,
                                                  GetForYouOutputBoundary presenter) {
        return new GetForYouInteractor(preferences, gateway,
                new RecipeRanker(new RecipeEligibilityPolicy()), presenter);
    }

    /** Fake presenter that records what the interactor sent it. */
    private static final class RecordingPresenter implements GetForYouOutputBoundary {
        private GetForYouOutputData success;
        private String failure;

        @Override
        public void prepareSuccessView(GetForYouOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failure = errorMessage;
        }
    }

    /** Fake gateway that remembers the requested limit. */
    private static final class RecordingGateway implements RecipeCandidateGateway {
        private int requestedLimit = -1;

        @Override
        public List<Recipe> findCandidates(int limit) {
            requestedLimit = limit;
            return List.of();
        }
    }

    /** Preferences repository that returns a fixed answer. */
    private static final class FixedPreferences implements PreferencesRepository {
        private final Optional<FoodPreferences> preferences;

        FixedPreferences(Optional<FoodPreferences> preferences) {
            this.preferences = preferences;
        }

        @Override
        public Optional<FoodPreferences> findByUserId(UserId userId) {
            return preferences;
        }

        @Override
        public void save(UserId userId, FoodPreferences foodPreferences) {
        }
    }

    /** Preferences repository whose storage is broken. */
    private static final class BrokenPreferences implements PreferencesRepository {
        @Override
        public Optional<FoodPreferences> findByUserId(UserId userId) {
            throw new IllegalStateException("corrupted file");
        }

        @Override
        public void save(UserId userId, FoodPreferences foodPreferences) {
        }
    }
}
