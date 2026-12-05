package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Set;

public final class FavoritesViewModel {
    public static final String FAVORITES = "favorites";
    public static final String MESSAGE = "message";
    public static final String SUCCESS = "success";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private UserId userId;
    private Set<RecipeKey> recipeKeys = Set.of();
    private List<RecipeSummary> recipes = List.of();
    private boolean success = true;
    private String message = "";

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public UserId getUserId() { return userId; }
    public Set<RecipeKey> getRecipeKeys() { return recipeKeys; }
    public List<RecipeSummary> getRecipes() { return recipes; }
    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }

    public void setState(UserId userId, Set<RecipeKey> recipeKeys,
                         List<RecipeSummary> recipes, boolean success, String message) {
        this.userId = userId;
        Set<RecipeKey> nextKeys = recipeKeys == null ? Set.of() : Set.copyOf(recipeKeys);
        List<RecipeSummary> nextRecipes = recipes == null ? List.of() : List.copyOf(recipes);
        Set<RecipeKey> oldKeys = this.recipeKeys;
        this.recipeKeys = nextKeys;
        this.recipes = nextRecipes;
        changes.firePropertyChange(FAVORITES, oldKeys, nextKeys);
        boolean oldSuccess = this.success;
        this.success = success;
        changes.firePropertyChange(SUCCESS, oldSuccess, success);
        String oldMessage = this.message;
        this.message = message == null ? "" : message;
        changes.firePropertyChange(MESSAGE, oldMessage, this.message);
    }
}
