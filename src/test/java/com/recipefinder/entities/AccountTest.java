package com.recipefinder.entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountTest {

    private static final UserId USER_ID = new UserId("user-1");

    @Test
    void trimsUsernameAndKeepsProvidedAccountData() {
        FoodPreferences preferences = FoodPreferences.defaults();

        Account account = new Account(USER_ID, "  recipeFan  ", "password123", preferences);

        assertEquals(USER_ID, account.userId());
        assertEquals("recipeFan", account.username());
        assertEquals("password123", account.password());
        assertEquals(preferences, account.foodPreferences());
    }

    @Test
    void rejectsNullRequiredFields() {
        assertThrows(NullPointerException.class,
                () -> new Account(null, "recipeFan", "password123", FoodPreferences.defaults()));
        assertThrows(NullPointerException.class,
                () -> new Account(USER_ID, null, "password123", FoodPreferences.defaults()));
        assertThrows(NullPointerException.class,
                () -> new Account(USER_ID, "recipeFan", null, FoodPreferences.defaults()));
        assertThrows(NullPointerException.class,
                () -> new Account(USER_ID, "recipeFan", "password123", null));
    }

    @Test
    void rejectsBlankUsernameAndPassword() {
        assertThrows(IllegalArgumentException.class,
                () -> new Account(USER_ID, "  ", "password123", FoodPreferences.defaults()));
        assertThrows(IllegalArgumentException.class,
                () -> new Account(USER_ID, "recipeFan", "  ", FoodPreferences.defaults()));
    }
}
