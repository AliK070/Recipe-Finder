package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.entities.RecipeSummary;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SearchViewModel {
    public static final String QUERY = "query";
    public static final String RESULTS = "results";
    public static final String ERROR_MESSAGE = "errorMessage";
    public static final String LOADING = "loading";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private String query = "";
    private List<RecipeSummary> results = Collections.emptyList();
    private String errorMessage = "";
    private boolean loading;

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    public String getQuery() { return query; }

    public void setQuery(String query) {
        String next = query == null ? "" : query;
        String old = this.query;
        this.query = next;
        changes.firePropertyChange(QUERY, old, next);
    }

    public List<RecipeSummary> getResults() { return results; }
    public List<RecipeSummary> getSearchResults() { return results; }

    public void setResults(List<RecipeSummary> results) {
        List<RecipeSummary> next = results == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(results));
        List<RecipeSummary> old = this.results;
        this.results = next;
        changes.firePropertyChange(RESULTS, old, next);
    }

    public String getErrorMessage() { return errorMessage; }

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
