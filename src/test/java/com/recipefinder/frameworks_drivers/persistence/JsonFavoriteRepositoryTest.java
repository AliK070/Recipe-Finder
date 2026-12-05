package com.recipefinder.frameworks_drivers.persistence;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.persistence.json.JsonFavoriteRepository;
import com.recipefinder.interfaces.MealPlanStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonFavoriteRepositoryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void persistsFavoritesAndRecipeSummariesAcrossRepositoryInstances() throws MealPlanStorageException {
        Path file = temporaryDirectory.resolve("favorites.json");
        JsonFavoriteRepository firstRepository = new JsonFavoriteRepository(file);
        UserId userId = userId();
        RecipeSummary summary = recipe("401", "Lentil soup");

        firstRepository.saveRecipeSummary(userId, summary);

        JsonFavoriteRepository reopenedRepository = new JsonFavoriteRepository(file);
        assertEquals(Set.of(summary.getKey()),
                reopenedRepository.findByUserId(userId).orElseThrow().recipeKeys());
        List<RecipeSummary> loadedSummaries = reopenedRepository.findSavedRecipeSummariesByUserId(userId);
        assertEquals(1, loadedSummaries.size());
        assertEquals(summary.getKey(), loadedSummaries.get(0).getKey());
        assertEquals(summary.getName(), loadedSummaries.get(0).getName());
        assertTrue(reopenedRepository.isSaved(userId, summary.getKey()));
    }

    @Test
    void keepsFavoritesSeparateForDifferentUsers() throws MealPlanStorageException {
        JsonFavoriteRepository repository = new JsonFavoriteRepository(
                temporaryDirectory.resolve("favorites.json"));
        UserId firstUser = userId();
        UserId secondUser = userId();
        RecipeKey firstRecipe = key("402");
        RecipeKey secondRecipe = key("403");

        repository.save(new FavoriteCollection(firstUser, Set.of(firstRecipe)));
        repository.save(new FavoriteCollection(secondUser, Set.of(secondRecipe)));

        assertEquals(Set.of(firstRecipe), repository.findByUserId(firstUser).orElseThrow().recipeKeys());
        assertEquals(Set.of(secondRecipe), repository.findByUserId(secondUser).orElseThrow().recipeKeys());
        assertFalse(repository.isSaved(firstUser, secondRecipe));
    }

    @Test
    void savesDuplicateSummaryOnlyOnceAndKeepsItsLatestDetails() {
        JsonFavoriteRepository repository = new JsonFavoriteRepository(
                temporaryDirectory.resolve("favorites.json"));
        UserId userId = userId();
        RecipeKey key = key("404");
        repository.saveRecipeSummary(userId, new RecipeSummary(key, "Old title", "", "", ""));
        repository.saveRecipeSummary(userId, new RecipeSummary(key, "New title", "Dinner", "Greek", ""));

        assertEquals(Set.of(key), repository.findByUserId(userId).orElseThrow().recipeKeys());
        assertEquals(1, repository.findSavedRecipeSummariesByUserId(userId).size());
        assertEquals("New title", repository.findSavedRecipeSummariesByUserId(userId).get(0).getName());
    }

    @Test
    void removesFavoritesAndTheirSummaryFromStorage() {
        JsonFavoriteRepository repository = new JsonFavoriteRepository(
                temporaryDirectory.resolve("favorites.json"));
        UserId userId = userId();
        RecipeSummary retained = recipe("405", "Retained recipe");
        RecipeSummary removed = recipe("406", "Removed recipe");
        repository.saveRecipeSummary(userId, retained);
        repository.saveRecipeSummary(userId, removed);

        repository.save(new FavoriteCollection(userId, Set.of(retained.getKey())));

        assertEquals(Set.of(retained.getKey()), repository.findByUserId(userId).orElseThrow().recipeKeys());
        List<RecipeSummary> savedSummaries = repository.findSavedRecipeSummariesByUserId(userId);
        assertEquals(1, savedSummaries.size());
        assertEquals(retained.getKey(), savedSummaries.get(0).getKey());
        assertEquals(retained.getName(), savedSummaries.get(0).getName());
    }

    @Test
    void preservesExistingFavoritesWhenWriteFails() throws Exception {
        Path file = temporaryDirectory.resolve("favorites.json");
        JsonFavoriteRepository repository = new JsonFavoriteRepository(file);
        UserId userId = userId();
        RecipeKey existingKey = key("407");
        repository.save(new FavoriteCollection(userId, Set.of(existingKey)));
        byte[] originalContents = Files.readAllBytes(file);

        Set<PosixFilePermission> originalPermissions = Files.getPosixFilePermissions(temporaryDirectory);
        Set<PosixFilePermission> readOnlyPermissions = EnumSet.copyOf(originalPermissions);
        readOnlyPermissions.remove(PosixFilePermission.OWNER_WRITE);
        readOnlyPermissions.remove(PosixFilePermission.GROUP_WRITE);
        readOnlyPermissions.remove(PosixFilePermission.OTHERS_WRITE);
        try {
            Files.setPosixFilePermissions(temporaryDirectory, readOnlyPermissions);
            assertThrows(UncheckedIOException.class,
                    () -> repository.save(new FavoriteCollection(userId, Set.of(existingKey, key("408")))));
        } finally {
            Files.setPosixFilePermissions(temporaryDirectory, originalPermissions);
        }

        assertTrue(java.util.Arrays.equals(originalContents, Files.readAllBytes(file)));
        assertEquals(Set.of(existingKey),
                new JsonFavoriteRepository(file).findByUserId(userId).orElseThrow().recipeKeys());
    }

    @Test
    void reportsMalformedJsonAsStorageFailure() {
        Path file = temporaryDirectory.resolve("favorites.json");
        try {
            Files.writeString(file, "not valid JSON");
        } catch (java.io.IOException exception) {
            throw new UncheckedIOException(exception);
        }
        JsonFavoriteRepository repository = new JsonFavoriteRepository(file);

        assertThrows(UncheckedIOException.class, () -> repository.findByUserId(userId()));
        assertThrows(MealPlanStorageException.class, () -> repository.isSaved(userId(), key("409")));
    }

    @Test
    void treatsMissingFileAsEmptyFavorites() {
        JsonFavoriteRepository repository = new JsonFavoriteRepository(
                temporaryDirectory.resolve("not-created.json"));

        assertTrue(repository.findByUserId(userId()).isEmpty());
        assertTrue(repository.findSavedRecipeSummariesByUserId(userId()).isEmpty());
    }

    private static UserId userId() {
        return new UserId(UUID.randomUUID().toString());
    }

    private static RecipeKey key(String id) {
        return new RecipeKey("themealdb", id);
    }

    private static RecipeSummary recipe(String id, String title) {
        return new RecipeSummary(key(id), title, "Soup", "Turkish", "");
    }
}
