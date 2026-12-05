package com.recipefinder.usecases.account;

import com.recipefinder.entities.Account;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.AccountRepository;
import com.recipefinder.usecases.account.createaccount.CreateAccountInputData;
import com.recipefinder.usecases.account.createaccount.CreateAccountInteractor;
import com.recipefinder.usecases.account.createaccount.CreateAccountOutputData;
import com.recipefinder.usecases.account.createaccount.CreateAccountOutputBoundary;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateAccountInteractorTest {

    @Test
    void createsAccountWithTrimmedUsernameAndDefaultPreferences() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("  recipeFan  ", "longpassword"));

        assertTrue(presenter.output.success());
        assertEquals("Account created successfully.", presenter.output.message());
        assertNotNull(presenter.output.userId());
        assertDoesGenerateUuid(presenter.output.userId());

        Account stored = repository.findByUserId(presenter.output.userId()).orElseThrow();
        assertEquals("recipeFan", stored.username());
        assertEquals("longpassword", stored.password());
        assertEquals(FoodPreferences.defaults(), stored.foodPreferences());
    }

    @Test
    void rejectsMissingInput() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter).execute(null);

        assertFailure(presenter, "Account information is required.");
        assertTrue(repository.accounts.isEmpty());
    }

    @Test
    void rejectsBlankUsername() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("  ", "longpassword"));

        assertFailure(presenter, "Username and password are required.");
        assertEquals(0, repository.findCalls);
        assertTrue(repository.accounts.isEmpty());
    }

    @Test
    void rejectsMissingOrBlankPassword() {
        for (String password : new String[]{null, "   "}) {
            InMemoryAccountRepository repository = new InMemoryAccountRepository();
            RecordingPresenter presenter = new RecordingPresenter();

            new CreateAccountInteractor(repository, presenter)
                    .execute(new CreateAccountInputData("recipeFan", password));

            assertFailure(presenter, "Username and password are required.");
            assertEquals(0, repository.findCalls);
            assertTrue(repository.accounts.isEmpty());
        }
    }

    @Test
    void rejectsPasswordShorterThanEightCharacters() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("recipeFan", "short7!"));

        assertFailure(presenter, "Password must be at least 8 characters long.");
        assertEquals(0, repository.findCalls);
        assertTrue(repository.accounts.isEmpty());
    }

    @Test
    void allowsPasswordOfExactlyEightCharacters() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("recipeFan", "12345678"));

        assertTrue(presenter.output.success());
        assertEquals(1, repository.accounts.size());
    }

    @Test
    void rejectsDuplicateUsernameIgnoringCaseAndSurroundingSpaces() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        repository.addExisting("RecipeFan");
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("  recipefan  ", "longpassword"));

        assertFailure(presenter, "That username is already in use.");
        assertEquals(1, repository.accounts.size());
        assertEquals(0, repository.saveCalls);
    }

    @Test
    void reportsAccountStorageLookupFailure() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        repository.failLookup = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("recipeFan", "longpassword"));

        assertFailure(presenter,
                "Could not check account storage. Please try again.");
        assertTrue(repository.accounts.isEmpty());
        assertEquals(0, repository.saveCalls);
    }

    @Test
    void reportsAccountStorageSaveFailure() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        repository.failSave = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new CreateAccountInteractor(repository, presenter)
                .execute(new CreateAccountInputData("recipeFan", "longpassword"));

        assertFailure(presenter, "Could not save the account. Please try again.");
        assertTrue(repository.accounts.isEmpty());
        assertEquals(1, repository.saveCalls);
    }

    private static void assertFailure(RecordingPresenter presenter, String message) {
        assertNotNull(presenter.output);
        assertFalse(presenter.output.success());
        assertNull(presenter.output.userId());
        assertEquals(message, presenter.output.message());
    }

    private static void assertDoesGenerateUuid(UserId userId) {
        assertEquals(userId.value(), UUID.fromString(userId.value()).toString());
    }

    private static final class RecordingPresenter implements CreateAccountOutputBoundary {
        private CreateAccountOutputData output;

        @Override
        public void present(CreateAccountOutputData outputData) {
            output = outputData;
        }
    }

    private static final class InMemoryAccountRepository implements AccountRepository {
        private final List<Account> accounts = new ArrayList<>();
        private boolean failLookup;
        private boolean failSave;
        private int findCalls;
        private int saveCalls;

        @Override
        public Optional<Account> findByUserId(UserId userId) {
            return accounts.stream()
                    .filter(account -> account.userId().equals(userId))
                    .findFirst();
        }

        @Override
        public Optional<Account> findByUsername(String username) {
            findCalls++;
            if (failLookup) {
                throw new IllegalStateException("Storage lookup failed.");
            }
            String normalizedUsername = normalize(username);
            return accounts.stream()
                    .filter(account -> normalize(account.username()).equals(normalizedUsername))
                    .findFirst();
        }

        @Override
        public void save(Account account) {
            saveCalls++;
            if (failSave) {
                throw new IllegalStateException("Storage write failed.");
            }
            accounts.add(account);
        }

        private void addExisting(String username) {
            accounts.add(new Account(
                    new UserId(UUID.randomUUID().toString()),
                    username,
                    "existingpass",
                    FoodPreferences.defaults()));
        }

        private static String normalize(String username) {
            return username.trim().toLowerCase(Locale.ROOT);
        }
    }
}
