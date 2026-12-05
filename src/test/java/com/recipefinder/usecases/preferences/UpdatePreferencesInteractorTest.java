package com.recipefinder.usecases.preferences;

import com.recipefinder.entities.Account;
import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.AccountRepository;
import com.recipefinder.interfaces.PreferencesRepository;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesInputData;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesInteractor;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesOutputBoundary;
import com.recipefinder.usecases.preferences.updatepreferences.UpdatePreferencesOutputData;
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

class UpdatePreferencesInteractorTest {

    @Test
    void savesPreferencesForExistingAccount() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        UserId userId = accounts.addAccount();
        InMemoryPreferencesRepository preferences = new InMemoryPreferencesRepository();
        RecordingPresenter presenter = new RecordingPresenter();
        FoodPreferences requested = new FoodPreferences(
                DietaryType.VEGAN,
                Set.of(),
                Set.of(),
                Set.of("Thai"),
                Set.of("Curry"));

        new UpdatePreferencesInteractor(accounts, preferences, presenter)
                .execute(new UpdatePreferencesInputData(userId, requested));

        assertTrue(presenter.output.success());
        assertEquals("Preferences updated successfully.", presenter.output.message());
        assertEquals(userId, presenter.output.userId());
        assertEquals(requested, presenter.output.preferences());
        assertEquals(requested, preferences.saved.get(userId));
    }

    @Test
    void rejectsMissingInputUserIdOrPreferences() {
        FoodPreferences validPreferences = FoodPreferences.defaults();
        for (UpdatePreferencesInputData input : new UpdatePreferencesInputData[]{
                null,
                new UpdatePreferencesInputData(null, validPreferences),
                new UpdatePreferencesInputData(new UserId(UUID.randomUUID().toString()), null)}) {
            InMemoryAccountRepository accounts = new InMemoryAccountRepository();
            InMemoryPreferencesRepository preferences = new InMemoryPreferencesRepository();
            RecordingPresenter presenter = new RecordingPresenter();

            new UpdatePreferencesInteractor(accounts, preferences, presenter).execute(input);

            assertFalse(presenter.output.success());
            assertEquals("A user ID and preferences are required.", presenter.output.message());
            assertNull(presenter.output.preferences());
            assertTrue(preferences.saved.isEmpty());
        }
    }

    @Test
    void reportsWhenAccountDoesNotExist() {
        UserId userId = new UserId(UUID.randomUUID().toString());
        InMemoryPreferencesRepository preferences = new InMemoryPreferencesRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new UpdatePreferencesInteractor(new InMemoryAccountRepository(), preferences, presenter)
                .execute(new UpdatePreferencesInputData(userId, FoodPreferences.defaults()));

        assertFailure(presenter, userId, "Account was not found.");
        assertTrue(preferences.saved.isEmpty());
    }

    @Test
    void reportsAccountStorageLookupFailure() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        accounts.failLookup = true;
        UserId userId = new UserId(UUID.randomUUID().toString());
        InMemoryPreferencesRepository preferences = new InMemoryPreferencesRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new UpdatePreferencesInteractor(accounts, preferences, presenter)
                .execute(new UpdatePreferencesInputData(userId, FoodPreferences.defaults()));

        assertFailure(presenter, userId,
                "Could not check account storage. Please try again.");
        assertTrue(preferences.saved.isEmpty());
    }

    @Test
    void reportsPreferenceStorageFailure() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        UserId userId = accounts.addAccount();
        InMemoryPreferencesRepository preferences = new InMemoryPreferencesRepository();
        preferences.failSave = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new UpdatePreferencesInteractor(accounts, preferences, presenter)
                .execute(new UpdatePreferencesInputData(userId, FoodPreferences.defaults()));

        assertFailure(presenter, userId, "Could not save preferences. Please try again.");
        assertTrue(preferences.saved.isEmpty());
    }

    private static void assertFailure(
            RecordingPresenter presenter, UserId userId, String message) {
        assertFalse(presenter.output.success());
        assertEquals(userId, presenter.output.userId());
        assertNull(presenter.output.preferences());
        assertEquals(message, presenter.output.message());
    }

    private static final class RecordingPresenter implements UpdatePreferencesOutputBoundary {
        private UpdatePreferencesOutputData output;

        @Override
        public void present(UpdatePreferencesOutputData outputData) {
            output = outputData;
        }
    }

    private static final class InMemoryAccountRepository implements AccountRepository {
        private final Map<UserId, Account> accounts = new HashMap<>();
        private boolean failLookup;

        private UserId addAccount() {
            UserId userId = new UserId(UUID.randomUUID().toString());
            accounts.put(userId, new Account(
                    userId, "recipeFan", "password123", FoodPreferences.defaults()));
            return userId;
        }

        @Override
        public Optional<Account> findByUserId(UserId userId) {
            if (failLookup) {
                throw new IllegalStateException("Storage lookup failed.");
            }
            return Optional.ofNullable(accounts.get(userId));
        }

        @Override
        public Optional<Account> findByUsername(String username) {
            return accounts.values().stream()
                    .filter(account -> account.username().equalsIgnoreCase(username))
                    .findFirst();
        }

        @Override
        public void save(Account account) {
            accounts.put(account.userId(), account);
        }
    }

    private static final class InMemoryPreferencesRepository implements PreferencesRepository {
        private final Map<UserId, FoodPreferences> saved = new HashMap<>();
        private boolean failSave;

        @Override
        public Optional<FoodPreferences> findByUserId(UserId userId) {
            return Optional.ofNullable(saved.get(userId));
        }

        @Override
        public void save(UserId userId, FoodPreferences preferences) {
            if (failSave) {
                throw new IllegalStateException("Storage write failed.");
            }
            saved.put(userId, preferences);
        }
    }
}
