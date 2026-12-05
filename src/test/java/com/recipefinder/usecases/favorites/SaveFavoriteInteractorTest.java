package com.recipefinder.usecases.favorites;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.FavoriteRepository;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteInputData;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteInteractor;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteOutputBoundary;
import com.recipefinder.usecases.favorites.savefavorite.SaveFavoriteOutputData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveFavoriteInteractorTest {

    @Test
    void savesRecipeForTheSpecifiedUser() {
        UserId userId = userId();
        RecipeKey recipeKey = key("101");
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new SaveFavoriteInteractor(repository, presenter)
                .execute(new SaveFavoriteInputData(userId, recipeKey));

        assertTrue(presenter.output.success());
        assertFalse(presenter.output.alreadySaved());
        assertEquals(userId, presenter.output.userId());
        assertEquals(recipeKey, presenter.output.recipeKey());
        assertEquals(Set.of(recipeKey), repository.findByUserId(userId).orElseThrow().recipeKeys());
    }

    @Test
    void savingDuplicateDoesNotWriteAnotherFavorite() {
        UserId userId = userId();
        RecipeKey recipeKey = key("102");
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.collections.put(userId, new FavoriteCollection(userId, Set.of(recipeKey)));
        RecordingPresenter presenter = new RecordingPresenter();

        new SaveFavoriteInteractor(repository, presenter)
                .execute(new SaveFavoriteInputData(userId, recipeKey));

        assertTrue(presenter.output.success());
        assertTrue(presenter.output.alreadySaved());
        assertEquals(0, repository.saveCalls);
        assertEquals(Set.of(recipeKey), repository.findByUserId(userId).orElseThrow().recipeKeys());
    }

    @Test
    void reportsRepositoryReadFailure() {
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.failRead = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new SaveFavoriteInteractor(repository, presenter)
                .execute(new SaveFavoriteInputData(userId(), key("103")));

        assertFalse(presenter.output.success());
        assertEquals("Could not load favorites. Please try again.", presenter.output.message());
        assertEquals(0, repository.saveCalls);
    }

    @Test
    void reportsRepositoryWriteFailure() {
        InMemoryFavoriteRepository repository = new InMemoryFavoriteRepository();
        repository.failWrite = true;
        RecordingPresenter presenter = new RecordingPresenter();
        UserId userId = userId();

        new SaveFavoriteInteractor(repository, presenter)
                .execute(new SaveFavoriteInputData(userId, key("104")));

        assertFalse(presenter.output.success());
        assertEquals("Could not save the favorite. Please try again.", presenter.output.message());
        assertTrue(repository.findByUserId(userId).isEmpty());
    }

    private static UserId userId() {
        return new UserId(UUID.randomUUID().toString());
    }

    private static RecipeKey key(String id) {
        return new RecipeKey("themealdb", id);
    }

    private static final class RecordingPresenter implements SaveFavoriteOutputBoundary {
        private SaveFavoriteOutputData output;

        @Override
        public void present(SaveFavoriteOutputData outputData) {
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
