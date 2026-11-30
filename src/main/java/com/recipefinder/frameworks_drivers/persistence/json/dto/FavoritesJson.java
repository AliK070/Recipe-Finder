package com.recipefinder.frameworks_drivers.persistence.json.dto;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** JSON representation of one account's saved recipe keys. */
public record FavoritesJson(String userId, Set<RecipeKeyJson> recipeKeys) {
    public FavoritesJson {
        Objects.requireNonNull(userId, "userId");
        if (userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be blank");
        }
        recipeKeys = Set.copyOf(Objects.requireNonNull(recipeKeys, "recipeKeys"));
    }

    public static FavoritesJson fromDomain(FavoriteCollection collection) {
        Objects.requireNonNull(collection, "collection");
        Set<RecipeKeyJson> keys = collection.recipeKeys().stream()
                .map(key -> new RecipeKeyJson(key.getProvider(), key.getId()))
                .collect(Collectors.toSet());
        return new FavoritesJson(collection.userId().value(), keys);
    }

    public FavoriteCollection toDomain() {
        Set<RecipeKey> keys = recipeKeys.stream()
                .map(key -> new RecipeKey(key.provider(), key.id()))
                .collect(Collectors.toSet());
        return new FavoriteCollection(new UserId(userId), keys);
    }

    /** JSON-friendly representation of a provider-specific recipe key. */
    public record RecipeKeyJson(String provider, String id) {
        public RecipeKeyJson {
            Objects.requireNonNull(provider, "provider");
            Objects.requireNonNull(id, "id");
            if (provider.isBlank()) {
                throw new IllegalArgumentException("Recipe provider cannot be blank");
            }
            if (id.isBlank()) {
                throw new IllegalArgumentException("Recipe ID cannot be blank");
            }
            provider = provider.trim();
            id = id.trim();
        }
    }
}
