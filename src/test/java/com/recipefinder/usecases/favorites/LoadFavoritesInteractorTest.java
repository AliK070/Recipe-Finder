package com.recipefinder.usecases.favorites;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.FavoriteRepository;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesInputData;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesInteractor;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesOutputBoundary;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesOutputData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadFavoritesInteractorTest {

    @Test
    void loadsKeysAndRecipeSummariesForTheRequestedUser() {
        UserId userId = userId();
        RecipeSummary recipe = recipe("301", "Vegetable curry");
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.collections.put(userId,
                new FavoriteCollection(userId, Set.of(recipe.getKey())));
        repository.summaries.put(userId, List.of(recipe));
        RecordingPresenter presenter = new RecordingPresenter();

        new LoadFavoritesInteractor(repository, presenter)
                .execute(new LoadFavoritesInputData(userId));

        assertTrue(presenter.output.success());
        assertEquals(userId, presenter.output.userId());
        assertEquals(Set.of(recipe.getKey()), presenter.output.recipeKeys());
        assertEquals(List.of(recipe), presenter.output.recipes());
    }

    @Test
    void treatsNoFavoritesAsSuccessfulEmptyResult() {
        UserId userId = userId();
        RecordingPresenter presenter = new RecordingPresenter();

        new LoadFavoritesInteractor(new InMemoryFavoriteRepository(), presenter)
                .execute(new LoadFavoritesInputData(userId));

        assertTrue(presenter.output.success());
        assertTrue(presenter.output.recipeKeys().isEmpty());
        assertTrue(presenter.output.recipes().isEmpty());
    }

    @Test
    void reportsStorageFailureSeparatelyFromEmptyFavorites() {
        UserId userId = userId();
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.failRead = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new LoadFavoritesInteractor(repository, presenter)
                .execute(new LoadFavoritesInputData(userId));

        assertFalse(presenter.output.success());
        assertTrue(presenter.output.recipeKeys().isEmpty());
        assertEquals("Could not load favorites. Please try again.", presenter.output.message());
    }

    private static UserId userId() {
        return new UserId(UUID.randomUUID().toString());
    }

    private static RecipeSummary recipe(String id, String name) {
        return new RecipeSummary(new RecipeKey("themealdb", id), name, "Vegetarian", "Indian", "");
    }

    private static final class RecordingPresenter implements LoadFavoritesOutputBoundary {
        private LoadFavoritesOutputData output;

        @Override
        public void present(LoadFavoritesOutputData outputData) {
            output = outputData;
        }
    }

    private static final class InMemoryFavoriteRepository implements FavoriteRepository {
        private final Map<UserId, FavoriteCollection> collections = new HashMap<>();
        private final Map<UserId, List<RecipeSummary>> summaries = new HashMap<>();
        private boolean failRead;

        @Override
        public Optional<FavoriteCollection> findByUserId(UserId userId) {
            if (failRead) throw new IllegalStateException("Read failed");
            return Optional.ofNullable(collections.get(userId));
        }

        @Override
        public void save(FavoriteCollection favoriteCollection) {
            collections.put(favoriteCollection.userId(), favoriteCollection);
        }

        @Override
        public List<RecipeSummary> findSavedRecipeSummariesByUserId(UserId userId) {
            if (failRead) throw new IllegalStateException("Read failed");
            return summaries.getOrDefault(userId, List.of());
        }
    }
}
