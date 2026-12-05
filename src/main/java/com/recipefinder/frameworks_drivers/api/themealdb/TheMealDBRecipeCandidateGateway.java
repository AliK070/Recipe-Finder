package com.recipefinder.frameworks_drivers.api.themealdb;

import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.frameworks_drivers.api.themealdb.dto.TheMealDBRecipeDto;
import com.recipefinder.interfaces.RecipeCandidateGateway;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Loads a bounded set of full recipes from TheMealDB for recommendation ranking. */
public final class TheMealDBRecipeCandidateGateway implements RecipeCandidateGateway {
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz";

    private final TheMealDBClient client;
    private final TheMealDBMapper mapper;

    public TheMealDBRecipeCandidateGateway() {
        this(new TheMealDBClient(), new TheMealDBMapper());
    }

    public TheMealDBRecipeCandidateGateway(TheMealDBClient client, TheMealDBMapper mapper) {
        if (client == null) {
            throw new IllegalArgumentException("client must not be null");
        }
        if (mapper == null) {
            throw new IllegalArgumentException("mapper must not be null");
        }
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public List<Recipe> findCandidates(int limit) throws IOException {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        if (limit == 0) {
            return List.of();
        }

        Map<RecipeKey, Recipe> recipes = new LinkedHashMap<>();
        int start = ThreadLocalRandom.current().nextInt(ALPHABET.length());

        for (int offset = 0; offset < ALPHABET.length() && recipes.size() < limit; offset++) {
            char letter = ALPHABET.charAt((start + offset) % ALPHABET.length());
            for (TheMealDBRecipeDto dto : client.searchByFirstLetter(letter)) {
                Recipe recipe = mapper.toRecipe(dto);
                recipes.putIfAbsent(recipe.getKey(), recipe);
                if (recipes.size() == limit) {
                    break;
                }
            }
        }

        return List.copyOf(new ArrayList<>(recipes.values()));
    }
}
