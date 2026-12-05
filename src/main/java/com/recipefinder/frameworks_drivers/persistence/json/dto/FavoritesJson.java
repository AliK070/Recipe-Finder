package com.recipefinder.frameworks_drivers.persistence.json.dto;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import java.util.Objects;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** JSON representation of one account's saved recipe keys and display summaries. */
public record FavoritesJson(String userId, Set<RecipeKeyJson> recipeKeys, List<SavedRecipeJson> recipes) {
    public FavoritesJson {
        Objects.requireNonNull(userId, "userId");
        if (userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be blank");
        }
        recipeKeys = Set.copyOf(Objects.requireNonNull(recipeKeys, "recipeKeys"));
        recipes = recipes == null ? List.of() : List.copyOf(recipes);
    }

    public static FavoritesJson fromDomain(FavoriteCollection collection) {
        return fromDomain(collection, List.of());
    }

    public static FavoritesJson fromDomain(
            FavoriteCollection collection, List<SavedRecipeJson> recipes) {
        Objects.requireNonNull(collection, "collection");
        Set<RecipeKeyJson> keys = collection.recipeKeys().stream()
                .map(key -> new RecipeKeyJson(key.getProvider(), key.getId()))
                .collect(Collectors.toSet());
        return new FavoritesJson(collection.userId().value(), keys, recipes);
    }

    public FavoriteCollection toDomain() {
        Set<RecipeKey> keys = recipeKeys.stream()
                .map(key -> new RecipeKey(key.provider(), key.id()))
                .collect(Collectors.toSet());
        return new FavoriteCollection(new UserId(userId), keys);
    }

    public List<RecipeSummary> toSummaries() {
        return recipes.stream().map(SavedRecipeJson::toDomain).collect(Collectors.toUnmodifiableList());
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

    /** Optional recipe-card data persisted with each favorite for offline display. */
    public record SavedRecipeJson(
            String provider, String id, String title, String category, String cuisine, String thumbnailUrl) {
        public SavedRecipeJson {
            Objects.requireNonNull(provider, "provider");
            Objects.requireNonNull(id, "id");
            if (provider.isBlank() || id.isBlank()) {
                throw new IllegalArgumentException("Recipe provider and ID cannot be blank");
            }
            provider = provider.trim();
            id = id.trim();
            title = title == null || title.isBlank() ? id : title.trim();
            category = category == null ? "" : category.trim();
            cuisine = cuisine == null ? "" : cuisine.trim();
            thumbnailUrl = thumbnailUrl == null ? "" : thumbnailUrl.trim();
        }

        public static SavedRecipeJson fromDomain(RecipeSummary recipe) {
            RecipeKey key = recipe.getKey();
            return new SavedRecipeJson(key.getProvider(), key.getId(), recipe.getName(),
                    recipe.getCategory(), recipe.getCuisine(), recipe.getThumbnailUrl());
        }

        public RecipeSummary toDomain() {
            return new RecipeSummary(new RecipeKey(provider, id), title, category, cuisine, thumbnailUrl);
        }
    }
}
