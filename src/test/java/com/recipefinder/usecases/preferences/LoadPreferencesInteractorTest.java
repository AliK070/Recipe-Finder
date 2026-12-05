package com.recipefinder.usecases.preferences;

import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.PreferencesRepository;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesInputData;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesInteractor;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesOutputBoundary;
import com.recipefinder.usecases.preferences.loadpreferences.LoadPreferencesOutputData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadPreferencesInteractorTest {

    @Test
    void loadsPreferencesForRequestedUser() {
        UserId userId = new UserId(UUID.randomUUID().toString());
        FoodPreferences preferences = new FoodPreferences(
                DietaryType.VEGETARIAN,
                Set.of(),
                Set.of(),
                Set.of("Italian"),
                Set.of("Pasta"));
        InMemoryPreferencesRepository repository = new InMemoryPreferencesRepository();
        repository.values.put(userId, preferences);
        RecordingPresenter presenter = new RecordingPresenter();

        new LoadPreferencesInteractor(repository, presenter)
                .execute(new LoadPreferencesInputData(userId));

        assertTrue(presenter.output.success());
        assertEquals("Preferences loaded successfully.", presenter.output.message());
        assertEquals(userId, presenter.output.userId());
        assertEquals(preferences, presenter.output.preferences());
        assertEquals(userId, repository.lastRequestedUserId);
    }

    @Test
    void reportsMissingInputOrUserId() {
        for (LoadPreferencesInputData input : new LoadPreferencesInputData[]{
                null,
                new LoadPreferencesInputData(null)}) {
            InMemoryPreferencesRepository repository = new InMemoryPreferencesRepository();
            RecordingPresenter presenter = new RecordingPresenter();

            new LoadPreferencesInteractor(repository, presenter).execute(input);

            assertFailure(presenter, null, "A user ID is required to load preferences.");
            assertNull(repository.lastRequestedUserId);
        }
    }

    @Test
    void reportsWhenPreferencesDoNotExist() {
        UserId userId = new UserId(UUID.randomUUID().toString());
        RecordingPresenter presenter = new RecordingPresenter();

        new LoadPreferencesInteractor(new InMemoryPreferencesRepository(), presenter)
                .execute(new LoadPreferencesInputData(userId));

        assertFailure(presenter, userId, "No saved preferences were found for this account.");
    }

    @Test
    void reportsPreferencesStorageFailure() {
        UserId userId = new UserId(UUID.randomUUID().toString());
        InMemoryPreferencesRepository repository = new InMemoryPreferencesRepository();
        repository.failLookup = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new LoadPreferencesInteractor(repository, presenter)
                .execute(new LoadPreferencesInputData(userId));

        assertFailure(presenter, userId, "Could not load preferences. Please try again.");
    }

    private static void assertFailure(
            RecordingPresenter presenter, UserId userId, String message) {
        assertFalse(presenter.output.success());
        assertEquals(userId, presenter.output.userId());
        assertNull(presenter.output.preferences());
        assertEquals(message, presenter.output.message());
    }

    private static final class RecordingPresenter implements LoadPreferencesOutputBoundary {
        private LoadPreferencesOutputData output;

        @Override
        public void present(LoadPreferencesOutputData outputData) {
            output = outputData;
        }
    }

    private static final class InMemoryPreferencesRepository implements PreferencesRepository {
        private final Map<UserId, FoodPreferences> values = new HashMap<>();
        private boolean failLookup;
        private UserId lastRequestedUserId;

        @Override
        public Optional<FoodPreferences> findByUserId(UserId userId) {
            lastRequestedUserId = userId;
            if (failLookup) {
                throw new IllegalStateException("Storage lookup failed.");
            }
            return Optional.ofNullable(values.get(userId));
        }

        @Override
        public void save(UserId userId, FoodPreferences preferences) {
            values.put(userId, preferences);
        }
    }
}
