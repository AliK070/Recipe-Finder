package com.recipefinder.usecases.account;

import com.recipefinder.entities.Account;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.AccountRepository;
import com.recipefinder.interfaces.SessionManager;
import com.recipefinder.usecases.account.login.LoginInputData;
import com.recipefinder.usecases.account.login.LoginInteractor;
import com.recipefinder.usecases.account.login.LoginOutputBoundary;
import com.recipefinder.usecases.account.login.LoginOutputData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginInteractorTest {

    @Test
    void startsSessionForValidCredentials() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        Account account = accounts.add("recipeFan", "correct-password");
        RecordingSessionManager session = new RecordingSessionManager();
        RecordingPresenter presenter = new RecordingPresenter();

        new LoginInteractor(accounts, session, presenter)
                .execute(new LoginInputData("  recipeFan  ", "correct-password"));

        assertTrue(presenter.output.success());
        assertEquals("Login successful.", presenter.output.message());
        assertEquals(account.userId(), presenter.output.userId());
        assertEquals(account.userId(), session.currentUserId);
        assertEquals(1, session.startCalls);
    }

    @Test
    void rejectsMissingOrBlankCredentialsWithoutStartingSession() {
        for (LoginInputData input : new LoginInputData[]{
                null,
                new LoginInputData(null, "password"),
                new LoginInputData("  ", "password"),
                new LoginInputData("recipeFan", null),
                new LoginInputData("recipeFan", "  ")}) {
            InMemoryAccountRepository accounts = new InMemoryAccountRepository();
            RecordingSessionManager session = new RecordingSessionManager();
            RecordingPresenter presenter = new RecordingPresenter();

            new LoginInteractor(accounts, session, presenter).execute(input);

            assertFailure(presenter, "Username and password are required.");
            assertEquals(0, accounts.findCalls);
            assertEquals(0, session.startCalls);
        }
    }

    @Test
    void rejectsUnknownUsernameAndIncorrectPassword() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        accounts.add("recipeFan", "correct-password");

        for (LoginInputData input : new LoginInputData[]{
                new LoginInputData("missing", "correct-password"),
                new LoginInputData("recipeFan", "incorrect-password")}) {
            RecordingSessionManager session = new RecordingSessionManager();
            RecordingPresenter presenter = new RecordingPresenter();

            new LoginInteractor(accounts, session, presenter).execute(input);

            assertFailure(presenter, "Username or password is incorrect.");
            assertEquals(0, session.startCalls);
        }
    }

    @Test
    void reportsAccountStorageLookupFailure() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        accounts.failLookup = true;
        RecordingSessionManager session = new RecordingSessionManager();
        RecordingPresenter presenter = new RecordingPresenter();

        new LoginInteractor(accounts, session, presenter)
                .execute(new LoginInputData("recipeFan", "correct-password"));

        assertFailure(presenter, "Could not access account storage. Please try again.");
        assertEquals(0, session.startCalls);
    }

    @Test
    void reportsSessionStartFailure() {
        InMemoryAccountRepository accounts = new InMemoryAccountRepository();
        accounts.add("recipeFan", "correct-password");
        RecordingSessionManager session = new RecordingSessionManager();
        session.failStart = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new LoginInteractor(accounts, session, presenter)
                .execute(new LoginInputData("recipeFan", "correct-password"));

        assertFailure(presenter, "Could not start a session. Please try again.");
        assertEquals(1, session.startCalls);
        assertNull(session.currentUserId);
    }

    private static void assertFailure(RecordingPresenter presenter, String message) {
        assertFalse(presenter.output.success());
        assertNull(presenter.output.userId());
        assertEquals(message, presenter.output.message());
    }

    private static final class RecordingPresenter implements LoginOutputBoundary {
        private LoginOutputData output;

        @Override
        public void present(LoginOutputData outputData) {
            output = outputData;
        }
    }

    private static final class InMemoryAccountRepository implements AccountRepository {
        private final List<Account> accounts = new ArrayList<>();
        private boolean failLookup;
        private int findCalls;

        private Account add(String username, String password) {
            Account account = new Account(
                    new UserId(UUID.randomUUID().toString()),
                    username,
                    password,
                    FoodPreferences.defaults());
            accounts.add(account);
            return account;
        }

        @Override
        public Optional<Account> findByUserId(UserId userId) {
            return accounts.stream().filter(account -> account.userId().equals(userId)).findFirst();
        }

        @Override
        public Optional<Account> findByUsername(String username) {
            findCalls++;
            if (failLookup) {
                throw new IllegalStateException("Storage lookup failed.");
            }
            String normalized = normalize(username);
            return accounts.stream()
                    .filter(account -> normalize(account.username()).equals(normalized))
                    .findFirst();
        }

        @Override
        public void save(Account account) {
            accounts.add(account);
        }

        private static String normalize(String username) {
            return username.trim().toLowerCase(Locale.ROOT);
        }
    }

    private static final class RecordingSessionManager implements SessionManager {
        private UserId currentUserId;
        private boolean failStart;
        private int startCalls;

        @Override
        public void startSession(UserId userId) {
            startCalls++;
            if (failStart) {
                throw new IllegalStateException("Session start failed.");
            }
            currentUserId = userId;
        }

        @Override
        public Optional<UserId> getCurrentUserId() {
            return Optional.ofNullable(currentUserId);
        }

        @Override
        public void endSession() {
            currentUserId = null;
        }
    }
}
