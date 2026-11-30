package com.recipefinder.frameworks_drivers.persistence.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.persistence.json.dto.FavoritesJson;
import com.recipefinder.interfaces.FavoriteRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Stores each account's saved recipe keys in a JSON file. */
public final class JsonFavoriteRepository implements FavoriteRepository {
    private static final TypeReference<List<FavoritesJson>> FAVORITES_LIST_TYPE =
            new TypeReference<>() {};

    private final Path file;
    private final ObjectMapper mapper;
    private final AtomicJsonWriter writer;

    public JsonFavoriteRepository(Path file) {
        this(file, new ObjectMapper(), new AtomicJsonWriter());
    }

    JsonFavoriteRepository(Path file, ObjectMapper mapper, AtomicJsonWriter writer) {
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
    public synchronized void save(FavoriteCollection favoriteCollection) {
        Objects.requireNonNull(favoriteCollection, "favoriteCollection");

        FavoritesJson savedFavorites = FavoritesJson.fromDomain(favoriteCollection);
        List<FavoritesJson> favorites = readFavorites();
        favorites.removeIf(existing -> existing.userId().equals(savedFavorites.userId()));
        favorites.add(savedFavorites);
        writeFavorites(favorites);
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
