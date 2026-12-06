package com.recipefinder.testutils;

import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.interfaces.RecipeGateway;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Configurable offline gateway shared by search, detail, and Swing tests. */
public final class FakeRecipeGateway implements RecipeGateway {
    private List<RecipeSummary> searchResults = List.of();
    private final Map<RecipeKey, Recipe> recipes = new HashMap<>();
    private IOException searchFailure;
    private RuntimeException searchRuntimeFailure;
    private IOException detailsFailure;
    private RuntimeException detailsRuntimeFailure;
    private int searchCalls;
    private int detailsCalls;
    private String lastSearchQuery;
    private RecipeKey lastDetailsKey;

    public void setSearchResults(List<RecipeSummary> searchResults) {
        this.searchResults = searchResults == null
                ? List.of()
                : new ArrayList<>(searchResults);
    }

    public void addRecipe(Recipe recipe) {
        recipes.put(recipe.getKey(), recipe);
    }

    public void failSearchWith(IOException failure) {
        searchFailure = failure;
    }

    public void failSearchWith(RuntimeException failure) {
        searchRuntimeFailure = failure;
    }

    public void failDetailsWith(IOException failure) {
        detailsFailure = failure;
    }

    public void failDetailsWith(RuntimeException failure) {
        detailsRuntimeFailure = failure;
    }

    public int getSearchCalls() {
        return searchCalls;
    }

    public int getDetailsCalls() {
        return detailsCalls;
    }

    public String getLastSearchQuery() {
        return lastSearchQuery;
    }

    public RecipeKey getLastDetailsKey() {
        return lastDetailsKey;
    }

    @Override
    public List<RecipeSummary> searchRecipes(String query) throws IOException {
        searchCalls++;
        lastSearchQuery = query;
        if (searchFailure != null) {
            throw searchFailure;
        }
        if (searchRuntimeFailure != null) {
            throw searchRuntimeFailure;
        }
        return new ArrayList<>(searchResults);
    }

    @Override
    public Recipe getRecipeDetails(RecipeKey key) throws IOException {
        detailsCalls++;
        lastDetailsKey = key;
        if (detailsFailure != null) {
            throw detailsFailure;
        }
        if (detailsRuntimeFailure != null) {
            throw detailsRuntimeFailure;
        }
        Recipe recipe = recipes.get(key);
        if (recipe == null) {
            // Match the production gateway's not-found failure behavior.
            throw new IOException("Recipe not found: " + key);
        }
        return recipe;
    }
}
