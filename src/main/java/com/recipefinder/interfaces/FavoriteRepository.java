package com.recipefinder.interfaces;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import java.util.List;
import java.util.Optional;

/** Persistence operations for a user's saved recipes. */
public interface FavoriteRepository {
    Optional<FavoriteCollection> findByUserId(UserId userId);

    /** Creates or replaces the saved favorites for the given user. */
    void save(FavoriteCollection favoriteCollection);

    /** Saved recipe details needed by the UI and weekly planner; empty means none are stored yet. */
    default List<RecipeSummary> findSavedRecipeSummariesByUserId(UserId userId) {
        return List.of();
    }

    /** Stores recipe title and optional display metadata alongside its key. */
    default void saveRecipeSummary(UserId userId, RecipeSummary recipe) {
        FavoriteCollection current = findByUserId(userId)
                .orElseGet(() -> new FavoriteCollection(userId, java.util.Set.of()));
        save(current.add(recipe.getKey()));
    }
}
