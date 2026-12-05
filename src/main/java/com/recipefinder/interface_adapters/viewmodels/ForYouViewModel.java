package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.usecases.recommendations.getforyou.RecommendedRecipe;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/** Observable display state for the For You recommendations screen. */
public final class ForYouViewModel {
    public static final String RECOMMENDATIONS = "recommendations";
    public static final String MESSAGE = "message";
    public static final String ERROR_MESSAGE = "errorMessage";
    public static final String LOADING = "loading";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private List<RecommendedRecipe> recommendations = List.of();
    private String message = "";
    private String errorMessage = "";
    private boolean loading;

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    public List<RecommendedRecipe> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<RecommendedRecipe> recommendations) {
        List<RecommendedRecipe> next = recommendations == null
                ? List.of()
                : List.copyOf(recommendations);
        List<RecommendedRecipe> old = this.recommendations;
        this.recommendations = next;
        changes.firePropertyChange(RECOMMENDATIONS, old, next);
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        String next = message == null ? "" : message;
        String old = this.message;
        this.message = next;
        changes.firePropertyChange(MESSAGE, old, next);
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        String next = errorMessage == null ? "" : errorMessage;
        String old = this.errorMessage;
        this.errorMessage = next;
        changes.firePropertyChange(ERROR_MESSAGE, old, next);
    }

    public boolean isLoading() {
        return loading;
    }

    public void setLoading(boolean loading) {
        boolean old = this.loading;
        this.loading = loading;
        changes.firePropertyChange(LOADING, old, loading);
    }
}
