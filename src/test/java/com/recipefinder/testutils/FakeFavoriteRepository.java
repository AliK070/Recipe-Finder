package com.recipefinder.testutils;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.FavoriteRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory favorites storage with configurable failures for use-case tests. */
public final class FakeFavoriteRepository implements FavoriteRepository {
    private final Map<UserId, FavoriteCollection> collections = new HashMap<>();
    private final Map<UserId, List<RecipeSummary>> summaries = new HashMap<>();
    private boolean failReads;
    private boolean failWrites;
    private int readCalls;
    private int saveCalls;

    public void seed(FavoriteCollection collection) {
        collections.put(collection.userId(), collection);
    }

    public void seed(FavoriteCollection collection, List<RecipeSummary> recipeSummaries) {
        seed(collection);
        summaries.put(collection.userId(), new ArrayList<>(recipeSummaries));
    }

    /** Inspects stored favorites without incrementing counters or triggering simulated failures. */
    public Optional<FavoriteCollection> storedCollection(UserId userId) {
        return Optional.ofNullable(collections.get(userId));
    }

    /** Inspects stored summaries without incrementing counters or triggering simulated failures. */
    public List<RecipeSummary> storedSummaries(UserId userId) {
        return List.copyOf(summaries.getOrDefault(userId, List.of()));
    }

    public void failReads() {
        failReads = true;
    }

    public void failWrites() {
        failWrites = true;
    }

    public int getReadCalls() {
        return readCalls;
    }

    public int getSaveCalls() {
        return saveCalls;
    }

    @Override
    public Optional<FavoriteCollection> findByUserId(UserId userId) {
        readCalls++;
        checkRead();
        return Optional.ofNullable(collections.get(userId));
    }

    @Override
    public void save(FavoriteCollection favoriteCollection) {
        saveCalls++;
        checkWrite();
        collections.put(favoriteCollection.userId(), favoriteCollection);
        List<RecipeSummary> retained = summaries.getOrDefault(favoriteCollection.userId(), List.of())
                .stream()
                .filter(summary -> favoriteCollection.contains(summary.getKey()))
                .toList();
        summaries.put(favoriteCollection.userId(), new ArrayList<>(retained));
    }

    @Override
    public List<RecipeSummary> findSavedRecipeSummariesByUserId(UserId userId) {
        readCalls++;
        checkRead();
        return List.copyOf(summaries.getOrDefault(userId, List.of()));
    }

    @Override
    public void saveRecipeSummary(UserId userId, RecipeSummary recipe) {
        readCalls++;
        checkRead();
        saveCalls++;
        checkWrite();

        FavoriteCollection current = collections.getOrDefault(
                userId, new FavoriteCollection(userId, java.util.Set.of()));
        collections.put(userId, current.add(recipe.getKey()));

        List<RecipeSummary> updated = new ArrayList<>(summaries.getOrDefault(userId, List.of()));
        RecipeKey recipeKey = recipe.getKey();
        updated.removeIf(existing -> existing.getKey().equals(recipeKey));
        updated.add(recipe);
        summaries.put(userId, updated);
    }

    private void checkRead() {
        if (failReads) {
            throw new IllegalStateException("Simulated favorites read failure.");
        }
    }

    private void checkWrite() {
        if (failWrites) {
            throw new IllegalStateException("Simulated favorites write failure.");
        }
    }
}
