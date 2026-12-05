package com.recipefinder.frameworks_drivers.persistence;

import com.recipefinder.entities.Account;
import com.recipefinder.entities.Allergen;
import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.persistence.json.JsonAccountRepository;
import com.recipefinder.frameworks_drivers.persistence.json.JsonPreferencesRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonPreferencesRepositoryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void persistsPreferencesAcrossRepositoryInstances() {
        Path accountsFile = temporaryDirectory.resolve("accounts.json");
        Account account = account("recipeFan");
        new JsonAccountRepository(accountsFile).save(account);
        FoodPreferences preferences = preferences();

        new JsonPreferencesRepository(accountsFile).save(account.userId(), preferences);

        assertEquals(preferences,
                new JsonPreferencesRepository(accountsFile)
                        .findByUserId(account.userId()).orElseThrow());
        Account persistedAccount = new JsonAccountRepository(accountsFile)
                .findByUserId(account.userId()).orElseThrow();
        assertEquals(account.username(), persistedAccount.username());
        assertEquals(account.password(), persistedAccount.password());
    }

    @Test
    void keepsPreferencesAssociatedWithTheCorrectAccount() {
        Path accountsFile = temporaryDirectory.resolve("accounts.json");
        Account firstAccount = account("firstUser");
        Account secondAccount = account("secondUser");
        JsonAccountRepository accounts = new JsonAccountRepository(accountsFile);
        accounts.save(firstAccount);
        accounts.save(secondAccount);
        FoodPreferences firstPreferences = preferences();

        new JsonPreferencesRepository(accountsFile).save(firstAccount.userId(), firstPreferences);

        JsonPreferencesRepository reader = new JsonPreferencesRepository(accountsFile);
        assertEquals(firstPreferences, reader.findByUserId(firstAccount.userId()).orElseThrow());
        assertEquals(FoodPreferences.defaults(), reader.findByUserId(secondAccount.userId()).orElseThrow());
    }

    @Test
    void rejectsSavingPreferencesForUnknownAccount() {
        Path accountsFile = temporaryDirectory.resolve("accounts.json");
        Account existingAccount = account("existingUser");
        new JsonAccountRepository(accountsFile).save(existingAccount);
        byte[] originalContents = readBytes(accountsFile);

        assertThrows(IllegalArgumentException.class,
                () -> new JsonPreferencesRepository(accountsFile)
                        .save(new UserId(UUID.randomUUID().toString()), preferences()));

        assertTrue(java.util.Arrays.equals(originalContents, readBytes(accountsFile)));
    }

    @Test
    void reportsMalformedAccountJson() throws Exception {
        Path accountsFile = temporaryDirectory.resolve("accounts.json");
        Files.writeString(accountsFile, "not valid JSON");

        assertThrows(UncheckedIOException.class,
                () -> new JsonPreferencesRepository(accountsFile)
                        .findByUserId(new UserId(UUID.randomUUID().toString())));
    }

    @Test
    void preservesExistingAccountAndPreferencesWhenWriteFails() throws Exception {
        Path accountsFile = temporaryDirectory.resolve("accounts.json");
        Account account = account("recipeFan");
        JsonAccountRepository accounts = new JsonAccountRepository(accountsFile);
        accounts.save(account);
        FoodPreferences savedPreferences = preferences();
        JsonPreferencesRepository preferencesRepository = new JsonPreferencesRepository(accountsFile);
        preferencesRepository.save(account.userId(), savedPreferences);
        byte[] originalContents = readBytes(accountsFile);

        Set<PosixFilePermission> originalPermissions = Files.getPosixFilePermissions(temporaryDirectory);
        Set<PosixFilePermission> readOnlyPermissions = EnumSet.copyOf(originalPermissions);
        readOnlyPermissions.remove(PosixFilePermission.OWNER_WRITE);
        readOnlyPermissions.remove(PosixFilePermission.GROUP_WRITE);
        readOnlyPermissions.remove(PosixFilePermission.OTHERS_WRITE);
        try {
            Files.setPosixFilePermissions(temporaryDirectory, readOnlyPermissions);
            assertThrows(UncheckedIOException.class,
                    () -> preferencesRepository.save(account.userId(), FoodPreferences.defaults()));
        } finally {
            Files.setPosixFilePermissions(temporaryDirectory, originalPermissions);
        }

        assertTrue(java.util.Arrays.equals(originalContents, readBytes(accountsFile)));
        assertEquals(savedPreferences,
                new JsonPreferencesRepository(accountsFile).findByUserId(account.userId()).orElseThrow());
    }

    private static Account account(String username) {
        return new Account(
                new UserId(UUID.randomUUID().toString()),
                username,
                "password123",
                FoodPreferences.defaults());
    }

    private static FoodPreferences preferences() {
        return new FoodPreferences(
                DietaryType.VEGETARIAN,
                Set.of(Allergen.PEANUTS),
                Set.of(new Ingredient("mushroom", "1 cup")),
                Set.of("Italian", "Thai"),
                Set.of("Pasta", "Curry"));
    }

    private static byte[] readBytes(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (java.io.IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
