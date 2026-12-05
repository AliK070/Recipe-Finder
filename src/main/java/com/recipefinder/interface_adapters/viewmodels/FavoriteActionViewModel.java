package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.entities.RecipeKey;

public final class FavoriteActionViewModel {
    private RecipeKey recipeKey;
    private boolean success;
    private boolean alreadySaved;
    private boolean removed;
    private String message = "";

    public RecipeKey getRecipeKey() { return recipeKey; }
    public boolean isSuccess() { return success; }
    public boolean isAlreadySaved() { return alreadySaved; }
    public boolean wasRemoved() { return removed; }
    public String getMessage() { return message; }

    public void setResult(RecipeKey recipeKey, boolean success, boolean alreadySaved,
                          boolean removed, String message) {
        this.recipeKey = recipeKey;
        this.success = success;
        this.alreadySaved = alreadySaved;
        this.removed = removed;
        this.message = message == null ? "" : message;
    }
}
