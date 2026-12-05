package com.recipefinder.frameworks_drivers.persistence;

import com.recipefinder.entities.Account;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.persistence.json.JsonAccountRepository;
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

class JsonAccountRepositoryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void persistsAccountsAcrossRepositoryInstances() {
        Path file = temporaryDirectory.resolve("accounts.json");
        JsonAccountRepository writer = new JsonAccountRepository(file);
        Account account = account("RecipeFan");

        writer.save(account);

        JsonAccountRepository reader = new JsonAccountRepository(file);
        assertEquals(account, reader.findByUserId(account.userId()).orElseThrow());
        assertEquals(account, reader.findByUsername("  recipefan ").orElseThrow());
    }

    @Test
    void treatsMissingFileAsEmptyStorage() {
        JsonAccountRepository repository = new JsonAccountRepository(
                temporaryDirectory.resolve("not-created.json"));

        assertTrue(repository.findByUsername("recipeFan").isEmpty());
    }

    @Test
    void rejectsDuplicateUsernameIgnoringCase() {
        JsonAccountRepository repository = new JsonAccountRepository(
                temporaryDirectory.resolve("accounts.json"));
        repository.save(account("RecipeFan"));

        assertThrows(IllegalArgumentException.class, () -> repository.save(account("recipefan")));
    }

    @Test
    void rejectsDuplicateUserId() {
        JsonAccountRepository repository = new JsonAccountRepository(
                temporaryDirectory.resolve("accounts.json"));
        UserId userId = new UserId(UUID.randomUUID().toString());
        repository.save(account(userId, "firstUser"));

        assertThrows(IllegalArgumentException.class,
                () -> repository.save(account(userId, "secondUser")));
    }

    @Test
    void preservesExistingJsonWhenWriteFails() throws Exception {
        Path file = temporaryDirectory.resolve("accounts.json");
        JsonAccountRepository workingRepository = new JsonAccountRepository(file);
        Account existingAccount = account("existingUser");
        workingRepository.save(existingAccount);
        byte[] originalContents = Files.readAllBytes(file);

        Set<PosixFilePermission> originalPermissions = Files.getPosixFilePermissions(temporaryDirectory);
        Set<PosixFilePermission> readOnlyPermissions = EnumSet.copyOf(originalPermissions);
        readOnlyPermissions.remove(PosixFilePermission.OWNER_WRITE);
        readOnlyPermissions.remove(PosixFilePermission.GROUP_WRITE);
        readOnlyPermissions.remove(PosixFilePermission.OTHERS_WRITE);
        try {
            Files.setPosixFilePermissions(temporaryDirectory, readOnlyPermissions);
            assertThrows(UncheckedIOException.class,
                    () -> workingRepository.save(account("anotherUser")));
        } finally {
            Files.setPosixFilePermissions(temporaryDirectory, originalPermissions);
        }

        assertTrue(java.util.Arrays.equals(originalContents, Files.readAllBytes(file)));
        assertEquals(existingAccount,
                new JsonAccountRepository(file).findByUserId(existingAccount.userId()).orElseThrow());
    }

    private static Account account(String username) {
        return account(new UserId(UUID.randomUUID().toString()), username);
    }

    private static Account account(UserId userId, String username) {
        return new Account(userId, username, "password123", FoodPreferences.defaults());
    }
}
