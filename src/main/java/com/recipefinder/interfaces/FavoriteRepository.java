package com.recipefinder.interfaces;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.UserId;
import java.util.Optional;

/** Persistence operations for a user's saved recipes. */
public interface FavoriteRepository {
    Optional<FavoriteCollection> findByUserId(UserId userId);

    /** Creates or replaces the saved favorites for the given user. */
    void save(FavoriteCollection favoriteCollection);
}
