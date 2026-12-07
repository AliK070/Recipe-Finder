package com.recipefinder.testutils;

import com.recipefinder.entities.Account;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.AccountRepository;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** In-memory account storage with configurable failures for use-case tests. */
public final class FakeAccountRepository implements AccountRepository {
    private final Map<UserId, Account> accounts = new HashMap<>();
    private boolean failReads;
    private boolean failWrites;
    private int findByUserIdCalls;
    private int findByUsernameCalls;
    private int saveCalls;

    public void seed(Account account) {
        accounts.put(account.userId(), account);
    }

    /** Reads stored state without incrementing counters or triggering simulated failures. */
    public Optional<Account> storedAccount(UserId userId) {
        return Optional.ofNullable(accounts.get(userId));
    }

    public void failReads() {
        failReads = true;
    }

    public void failWrites() {
        failWrites = true;
    }

    public int getFindByUserIdCalls() {
        return findByUserIdCalls;
    }

    public int getFindByUsernameCalls() {
        return findByUsernameCalls;
    }

    public int getSaveCalls() {
        return saveCalls;
    }

    @Override
    public Optional<Account> findByUserId(UserId userId) {
        findByUserIdCalls++;
        checkRead();
        return Optional.ofNullable(accounts.get(userId));
    }

    @Override
    public Optional<Account> findByUsername(String username) {
        findByUsernameCalls++;
        checkRead();
        String normalized = normalize(username);
        return accounts.values().stream()
                .filter(account -> normalize(account.username()).equals(normalized))
                .findFirst();
    }

    @Override
    public void save(Account account) {
        saveCalls++;
        if (failWrites) {
            throw new IllegalStateException("Simulated account write failure.");
        }
        boolean duplicateUsername = accounts.values().stream()
                .anyMatch(existing -> normalize(existing.username()).equals(normalize(account.username())));
        if (duplicateUsername) {
            throw new IllegalArgumentException("An account with that username already exists.");
        }
        if (accounts.containsKey(account.userId())) {
            throw new IllegalArgumentException("An account with that user ID already exists.");
        }
        accounts.put(account.userId(), account);
    }

    private void checkRead() {
        if (failReads) {
            throw new IllegalStateException("Simulated account read failure.");
        }
    }

    private static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
