package com.recipefinder.frameworks_drivers.persistence.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.persistence.json.dto.FavoritesJson;
import com.recipefinder.frameworks_drivers.persistence.json.dto.FavoritesJson.SavedRecipeJson;
import com.recipefinder.interfaces.FavoriteRepository;
import com.recipefinder.interfaces.MealPlanStorageException;
import com.recipefinder.interfaces.SavedRecipeLookup;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Stores each account's saved recipe keys in a JSON file. */
public final class JsonFavoriteRepository implements FavoriteRepository, SavedRecipeLookup {
    private static final TypeReference<List<FavoritesJson>> FAVORITES_LIST_TYPE =
            new TypeReference<>() {};

    private final Path file;
    private final ObjectMapper mapper;
    private final JsonFileWriter writer;

    public JsonFavoriteRepository(Path file) {
        this(file, new ObjectMapper(), new AtomicJsonWriter());
    }

    /** Allows supplying a writer implementation, such as a failing writer in persistence tests. */
    public JsonFavoriteRepository(Path file, JsonFileWriter writer) {
        this(file, new ObjectMapper(), writer);
    }

    JsonFavoriteRepository(Path file, ObjectMapper mapper, JsonFileWriter writer) {
        this.file = Objects.requireNonNull(file, "file");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.writer = Objects.requireNonNull(writer, "writer");
    }

    @Override
    public synchronized Optional<FavoriteCollection> findByUserId(UserId userId) {
        Objects.requireNonNull(userId, "userId");
        return readFavorites().stream()
                .filter(favorites -> favorites.userId().equals(userId.value()))
                .findFirst()
                .map(FavoritesJson::toDomain);
    }

    @Override
    public boolean isSaved(UserId userId, RecipeKey recipeKey) throws MealPlanStorageException {
        try {
            return findByUserId(userId).map(collection -> collection.contains(recipeKey)).orElse(false);
        } catch (RuntimeException exception) {
            throw new MealPlanStorageException("Could not read saved recipes.", exception);
        }
    }

    @Override
    public synchronized void save(FavoriteCollection favoriteCollection) {
        Objects.requireNonNull(favoriteCollection, "favoriteCollection");

        List<FavoritesJson> favorites = readFavorites();
        Optional<FavoritesJson> previous = findForUser(favorites, favoriteCollection.userId());
        Set<RecipeKey> remainingKeys = favoriteCollection.recipeKeys();
        List<SavedRecipeJson> retainedSummaries = previous.map(FavoritesJson::recipes)
                .orElseGet(List::of)
                .stream()
                .filter(summary -> remainingKeys.contains(new RecipeKey(summary.provider(), summary.id())))
                .collect(Collectors.toList());
        FavoritesJson savedFavorites = FavoritesJson.fromDomain(favoriteCollection, retainedSummaries);
        favorites.removeIf(existing -> existing.userId().equals(savedFavorites.userId()));
        favorites.add(savedFavorites);
        writeFavorites(favorites);
    }

    @Override
    public synchronized List<RecipeSummary> findSavedRecipeSummariesByUserId(UserId userId) {
        Objects.requireNonNull(userId, "userId");
        return findForUser(readFavorites(), userId)
                .map(FavoritesJson::toSummaries)
                .orElseGet(List::of);
    }

    @Override
    public synchronized void saveRecipeSummary(UserId userId, RecipeSummary recipe) {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(recipe, "recipe");
        List<FavoritesJson> favorites = readFavorites();
        Optional<FavoritesJson> previous = findForUser(favorites, userId);
        FavoriteCollection collection = previous.map(FavoritesJson::toDomain)
                .orElseGet(() -> new FavoriteCollection(userId, Set.of()));
        List<SavedRecipeJson> summaries = previous.map(FavoritesJson::recipes)
                .orElseGet(List::of)
                .stream()
                .filter(summary -> !matches(summary, recipe.getKey()))
                .collect(Collectors.toCollection(java.util.ArrayList::new));
        summaries.add(SavedRecipeJson.fromDomain(recipe));
        FavoriteCollection updated = collection.add(recipe.getKey());
        FavoritesJson savedFavorites = FavoritesJson.fromDomain(updated, summaries);
        favorites.removeIf(existing -> existing.userId().equals(userId.value()));
        favorites.add(savedFavorites);
        writeFavorites(favorites);
    }

    private static Optional<FavoritesJson> findForUser(List<FavoritesJson> favorites, UserId userId) {
        return favorites.stream().filter(saved -> saved.userId().equals(userId.value())).findFirst();
    }

    private static boolean matches(SavedRecipeJson saved, RecipeKey key) {
        return saved.provider().equals(key.getProvider()) && saved.id().equals(key.getId());
    }

    private List<FavoritesJson> readFavorites() {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try {
            if (Files.size(file) == 0) {
                return new ArrayList<>();
            }
            List<FavoritesJson> favorites = mapper.readValue(file.toFile(), FAVORITES_LIST_TYPE);
            return favorites == null ? new ArrayList<>() : new ArrayList<>(favorites);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read favorites from " + file, exception);
        }
    }

    private void writeFavorites(List<FavoritesJson> favorites) {
        try {
            String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(favorites);
            writer.write(file, json + System.lineSeparator());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not convert favorites to JSON.", exception);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not save favorites to " + file, exception);
        }
    }
}
