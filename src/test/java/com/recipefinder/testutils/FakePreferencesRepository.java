package com.recipefinder.testutils;

import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.PreferencesRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** In-memory preferences storage with configurable failures for use-case tests. */
public final class FakePreferencesRepository implements PreferencesRepository {
    private final Map<UserId, FoodPreferences> preferences = new HashMap<>();
    private boolean failReads;
    private boolean failWrites;
    private int findCalls;
    private int saveCalls;

    public void seed(UserId userId, FoodPreferences foodPreferences) {
        preferences.put(userId, foodPreferences);
    }

    /** Inspects stored preferences without incrementing counters or triggering simulated failures. */
    public Optional<FoodPreferences> storedPreferences(UserId userId) {
        return Optional.ofNullable(preferences.get(userId));
    }

    public void failReads() {
        failReads = true;
    }

    public void failWrites() {
        failWrites = true;
    }

    public int getFindCalls() {
        return findCalls;
    }

    public int getSaveCalls() {
        return saveCalls;
    }

    @Override
    public Optional<FoodPreferences> findByUserId(UserId userId) {
        findCalls++;
        if (failReads) {
            throw new IllegalStateException("Simulated preferences read failure.");
        }
        return Optional.ofNullable(preferences.get(userId));
    }

    @Override
    public void save(UserId userId, FoodPreferences foodPreferences) {
        saveCalls++;
        if (failWrites) {
            throw new IllegalStateException("Simulated preferences write failure.");
        }
        preferences.put(userId, foodPreferences);
    }
}
