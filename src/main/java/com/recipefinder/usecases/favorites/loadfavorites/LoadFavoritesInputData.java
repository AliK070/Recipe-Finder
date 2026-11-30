package com.recipefinder.usecases.favorites.loadfavorites;

import com.recipefinder.entities.UserId;

/** Input required to load an account's saved recipes. */
public record LoadFavoritesInputData(UserId userId) {
}
