package com.recipefinder.usecases.favorites;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.FavoriteRepository;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteInputData;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteInteractor;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteOutputBoundary;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteOutputData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoveFavoriteInteractorTest {

    @Test
    void removesRecipeFromTheSpecifiedUsersFavorites() {
        UserId userId = userId();
        RecipeKey recipeKey = key("201");
        RecipeKey otherKey = key("202");
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.collections.put(userId, new FavoriteCollection(userId, Set.of(recipeKey, otherKey)));
        RecordingPresenter presenter = new RecordingPresenter();

        new RemoveFavoriteInteractor(repository, presenter)
                .execute(new RemoveFavoriteInputData(userId, recipeKey));

        assertTrue(presenter.output.success());
        assertTrue(presenter.output.removed());
        assertEquals(Set.of(otherKey), repository.findByUserId(userId).orElseThrow().recipeKeys());
    }

    @Test
    void removingNonexistentRecipeIsSuccessfulNoOp() {
        UserId userId = userId();
        RecipeKey existingKey = key("203");
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.collections.put(userId, new FavoriteCollection(userId, Set.of(existingKey)));
        RecordingPresenter presenter = new RecordingPresenter();

        new RemoveFavoriteInteractor(repository, presenter)
                .execute(new RemoveFavoriteInputData(userId, key("missing")));

        assertTrue(presenter.output.success());
        assertFalse(presenter.output.removed());
        assertEquals("Recipe was not in favorites.", presenter.output.message());
        assertEquals(0, repository.saveCalls);
        assertEquals(Set.of(existingKey), repository.findByUserId(userId).orElseThrow().recipeKeys());
    }

    @Test
    void removingFromMissingCollectionIsSuccessfulNoOp() {
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new RemoveFavoriteInteractor(repository, presenter)
                .execute(new RemoveFavoriteInputData(userId(), key("204")));

        assertTrue(presenter.output.success());
        assertFalse(presenter.output.removed());
        assertEquals(0, repository.saveCalls);
    }

    @Test
    void reportsRepositoryReadAndWriteFailures() {
        InMemoryFavoriteRepository readFailingRepository = new InMemoryFavoriteRepository();
        readFailingRepository.failRead = true;
        RecordingPresenter readPresenter = new RecordingPresenter();

        new RemoveFavoriteInteractor(readFailingRepository, readPresenter)
                .execute(new RemoveFavoriteInputData(userId(), key("205")));

        assertFalse(readPresenter.output.success());
        assertEquals("Could not load favorites. Please try again.", readPresenter.output.message());

        UserId userId = userId();
        RecipeKey recipeKey = key("206");
        InMemoryFavoriteRepository writeFailingRepository = new InMemoryFavoriteRepository();
        writeFailingRepository.collections.put(userId, new FavoriteCollection(userId, Set.of(recipeKey)));
        writeFailingRepository.failWrite = true;
        RecordingPresenter writePresenter = new RecordingPresenter();

        new RemoveFavoriteInteractor(writeFailingRepository, writePresenter)
                .execute(new RemoveFavoriteInputData(userId, recipeKey));

        assertFalse(writePresenter.output.success());
        assertEquals("Could not remove the favorite. Please try again.", writePresenter.output.message());
        assertEquals(Set.of(recipeKey), writeFailingRepository.collections.get(userId).recipeKeys());
    }

    private static UserId userId() {
        return new UserId(UUID.randomUUID().toString());
    }

    private static RecipeKey key(String id) {
        return new RecipeKey("themealdb", id);
    }

    private static final class RecordingPresenter implements RemoveFavoriteOutputBoundary {
        private RemoveFavoriteOutputData output;

        @Override
        public void present(RemoveFavoriteOutputData outputData) {
            output = outputData;
        }
    }

    private static final class InMemoryFavoriteRepository implements FavoriteRepository {
        private final Map<UserId, FavoriteCollection> collections = new HashMap<>();
        private boolean failRead;
        private boolean failWrite;
        private int saveCalls;

        @Override
        public Optional<FavoriteCollection> findByUserId(UserId userId) {
            if (failRead) throw new IllegalStateException("Read failed");
            return Optional.ofNullable(collections.get(userId));
        }

        @Override
        public void save(FavoriteCollection favoriteCollection) {
            saveCalls++;
            if (failWrite) throw new IllegalStateException("Write failed");
            collections.put(favoriteCollection.userId(), favoriteCollection);
        }
    }
}
