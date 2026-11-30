package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.entities.Recipe;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public final class RecipeDetailsViewModel {
    public static final String RECIPE = "recipe";
    public static final String ERROR_MESSAGE = "errorMessage";
    public static final String LOADING = "loading";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private Recipe recipe;
    private String errorMessage = "";
    private boolean loading;

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    public Recipe getRecipe() { return recipe; }

    public void setRecipe(Recipe recipe) {
        Recipe old = this.recipe;
        this.recipe = recipe;
        changes.firePropertyChange(RECIPE, old, recipe);
    }

    public String getErrorMessage() { return errorMessage; }
    public String getError() { return errorMessage; }

    public void setErrorMessage(String errorMessage) {
        String next = errorMessage == null ? "" : errorMessage;
        String old = this.errorMessage;
        this.errorMessage = next;
        changes.firePropertyChange(ERROR_MESSAGE, old, next);
    }

    public boolean isLoading() { return loading; }

    public void setLoading(boolean loading) {
        boolean old = this.loading;
        this.loading = loading;
        changes.firePropertyChange(LOADING, old, loading);
    }
}
