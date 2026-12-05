package com.recipefinder.ui.views;

import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.controllers.LoadFavoritesController;
import com.recipefinder.interface_adapters.controllers.RemoveFavoriteController;
import com.recipefinder.interface_adapters.viewmodels.FavoriteActionViewModel;
import com.recipefinder.interface_adapters.viewmodels.FavoritesViewModel;
import com.recipefinder.interfaces.RecipeGateway;
import com.recipefinder.interfaces.SessionManager;
import com.recipefinder.ui.components.RecipeCardPanel;
import com.recipefinder.ui.UiTheme;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Displays and manages the current account's saved recipes. */
public final class FavoritesView extends JPanel {
    private static final String ALL_CATEGORIES = "All categories";
    private static final String ALL_CUISINES = "All cuisines";
    private static final String NAME_ASCENDING = "Name A-Z";
    private static final String NAME_DESCENDING = "Name Z-A";

    private final SessionManager sessionManager;
    private final LoadFavoritesController loadController;
    private final FavoritesViewModel favoritesViewModel;
    private final RemoveFavoriteController removeController;
    private final FavoriteActionViewModel actionViewModel;
    private final RecipeGateway recipeGateway;
    private final Consumer<RecipeSummary> onOpenDetails;
    private final JPanel recipeList = new JPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JTextField searchField = new JTextField(22);
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JComboBox<String> cuisineFilter = new JComboBox<>();
    private final JComboBox<String> sortOrder = new JComboBox<>(
            new String[]{NAME_ASCENDING, NAME_DESCENDING});
    private List<RecipeSummary> allRecipes = List.of();
    private boolean updatingFilters;
    private boolean loadFailed;
    private Runnable onFavoritesChanged = () -> { };

    public FavoritesView(
            SessionManager sessionManager,
            LoadFavoritesController loadController,
            FavoritesViewModel favoritesViewModel,
            RemoveFavoriteController removeController,
            FavoriteActionViewModel actionViewModel,
            RecipeGateway recipeGateway,
            Consumer<RecipeSummary> onOpenDetails) {
        super(new BorderLayout(12, 12));
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
        this.loadController = Objects.requireNonNull(loadController, "loadController");
        this.favoritesViewModel = Objects.requireNonNull(favoritesViewModel, "favoritesViewModel");
        this.removeController = Objects.requireNonNull(removeController, "removeController");
        this.actionViewModel = Objects.requireNonNull(actionViewModel, "actionViewModel");
        this.recipeGateway = Objects.requireNonNull(recipeGateway, "recipeGateway");
        this.onOpenDetails = onOpenDetails;

        UiTheme.stylePage(this);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        UiTheme.styleInput(searchField);
        categoryFilter.setBackground(UiTheme.SURFACE);
        cuisineFilter.setBackground(UiTheme.SURFACE);
        sortOrder.setBackground(UiTheme.SURFACE);
        JLabel title = new JLabel("Saved recipes");
        UiTheme.styleHeading(title);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("Browse and manage recipes you have saved.");
        subtitle.setForeground(UiTheme.MUTED);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        JPanel searchRow = new JPanel(new BorderLayout(6, 4));
        searchRow.add(new JLabel("Search saved recipes"), BorderLayout.NORTH);
        searchRow.add(searchField, BorderLayout.CENTER);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.add(new JLabel("Category"));
        filters.add(categoryFilter);
        filters.add(new JLabel("Cuisine"));
        filters.add(cuisineFilter);
        filters.add(new JLabel("Sort"));
        filters.add(sortOrder);
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(title);
        top.add(Box.createVerticalStrut(3));
        top.add(subtitle);
        top.add(Box.createVerticalStrut(8));
        top.add(searchRow);
        top.add(Box.createVerticalStrut(8));
        top.add(filters);
        add(top, BorderLayout.NORTH);

        recipeList.setLayout(new BoxLayout(recipeList, BoxLayout.Y_AXIS));
        recipeList.setOpaque(false);
        JScrollPane scrollPane = new JScrollPane(recipeList);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
        statusLabel.setForeground(UiTheme.MUTED);
        add(statusLabel, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { renderFilteredRecipes(); }
            @Override public void removeUpdate(DocumentEvent event) { renderFilteredRecipes(); }
            @Override public void changedUpdate(DocumentEvent event) { renderFilteredRecipes(); }
        });
        categoryFilter.addActionListener(event -> {
            if (!updatingFilters) renderFilteredRecipes();
        });
        cuisineFilter.addActionListener(event -> {
            if (!updatingFilters) renderFilteredRecipes();
        });
        sortOrder.addActionListener(event -> renderFilteredRecipes());
        categoryFilter.setModel(new DefaultComboBoxModel<>(new String[]{ALL_CATEGORIES}));
        cuisineFilter.setModel(new DefaultComboBoxModel<>(new String[]{ALL_CUISINES}));
        refresh();
    }

    public void refresh() {
        UserId userId = sessionManager.getCurrentUserId().orElse(null);
        if (userId == null) {
            renderFailure("Log in to view your saved recipes.");
            return;
        }
        loadFailed = false;
        statusLabel.setText("Loading Favorites...");
        new SwingWorker<LoadResult, Void>() {
            @Override
            protected LoadResult doInBackground() {
                loadController.load(userId);
                if (!favoritesViewModel.isSuccess()) {
                    return new LoadResult(List.of(), false, favoritesViewModel.getMessage());
                }
                List<RecipeSummary> displayRecipes = resolveSavedRecipes(
                        favoritesViewModel.getRecipeKeys(), favoritesViewModel.getRecipes());
                return new LoadResult(displayRecipes, true, "");
            }

            @Override
            protected void done() {
                try {
                    LoadResult result = get();
                    if (!result.success()) {
                        renderFailure(result.message());
                    } else {
                        renderRecipes(result.recipes());
                    }
                } catch (Exception exception) {
                    renderFailure("Could not load Favorites. Please try again.");
                }
            }
        }.execute();
    }

    /** Registers a callback so other screens can refresh favorite status after a removal. */
    public void setOnFavoritesChanged(Runnable onFavoritesChanged) {
        this.onFavoritesChanged = Objects.requireNonNull(onFavoritesChanged, "onFavoritesChanged");
    }

    private List<RecipeSummary> resolveSavedRecipes(Set<RecipeKey> keys, List<RecipeSummary> summaries) {
        Map<RecipeKey, RecipeSummary> byKey = new HashMap<>();
        summaries.forEach(summary -> byKey.put(summary.getKey(), summary));
        List<RecipeSummary> result = new ArrayList<>();
        for (RecipeKey key : keys) {
            RecipeSummary summary = byKey.get(key);
            if (summary == null) {
                try {
                    Recipe recipe = recipeGateway.getRecipeDetails(key);
                    summary = new RecipeSummary(recipe.getKey(), recipe.getName(), recipe.getCategory(),
                            recipe.getCuisine(), recipe.getThumbnailUrl());
                } catch (Exception ignored) {
                    summary = new RecipeSummary(key, key.getId(), "", "", "");
                }
            }
            result.add(summary);
        }
        result.sort((left, right) -> String.CASE_INSENSITIVE_ORDER.compare(left.getName(), right.getName()));
        return result;
    }

    private void renderRecipes(List<RecipeSummary> recipes) {
        loadFailed = false;
        allRecipes = List.copyOf(recipes);
        updateFilterOptions();
        renderFilteredRecipes();
    }

    private void updateFilterOptions() {
        updatingFilters = true;
        try {
            String selectedCategory = (String) categoryFilter.getSelectedItem();
            String selectedCuisine = (String) cuisineFilter.getSelectedItem();
            java.util.TreeSet<String> categories = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            java.util.TreeSet<String> cuisines = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            allRecipes.stream().map(RecipeSummary::getCategory).filter(value -> !value.isBlank())
                    .forEach(categories::add);
            allRecipes.stream().map(RecipeSummary::getCuisine).filter(value -> !value.isBlank())
                    .forEach(cuisines::add);
            categoryFilter.setModel(createFilterModel(ALL_CATEGORIES, categories, selectedCategory));
            cuisineFilter.setModel(createFilterModel(ALL_CUISINES, cuisines, selectedCuisine));
        } finally {
            updatingFilters = false;
        }
    }

    private static DefaultComboBoxModel<String> createFilterModel(
            String allLabel, Set<String> options, String selectedOption) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement(allLabel);
        options.forEach(model::addElement);
        if (selectedOption != null) {
            for (int index = 0; index < model.getSize(); index++) {
                if (selectedOption.equalsIgnoreCase(model.getElementAt(index))) {
                    model.setSelectedItem(model.getElementAt(index));
                    break;
                }
            }
        }
        return model;
    }

    private void renderFilteredRecipes() {
        if (loadFailed) return;
        recipeList.removeAll();
        statusLabel.setForeground(UiTheme.MUTED);
        if (allRecipes.isEmpty()) {
            statusLabel.setText("You have no saved recipes yet. Save a recipe from Recipes to see it here.");
            updateRecipeList();
            return;
        }

        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String category = (String) categoryFilter.getSelectedItem();
        String cuisine = (String) cuisineFilter.getSelectedItem();
        List<RecipeSummary> filtered = allRecipes.stream()
                .filter(recipe -> query.isEmpty()
                        || recipe.getName().toLowerCase(Locale.ROOT).contains(query)
                        || recipe.getCategory().toLowerCase(Locale.ROOT).contains(query)
                        || recipe.getCuisine().toLowerCase(Locale.ROOT).contains(query))
                .filter(recipe -> category == null || ALL_CATEGORIES.equals(category)
                        || category.equalsIgnoreCase(recipe.getCategory()))
                .filter(recipe -> cuisine == null || ALL_CUISINES.equals(cuisine)
                        || cuisine.equalsIgnoreCase(recipe.getCuisine()))
                .sorted(NAME_DESCENDING.equals(sortOrder.getSelectedItem())
                        ? Comparator.comparing(RecipeSummary::getName, String.CASE_INSENSITIVE_ORDER).reversed()
                        : Comparator.comparing(RecipeSummary::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        if (filtered.isEmpty()) {
            statusLabel.setText("No saved recipes match your search or filters.");
        } else {
            statusLabel.setText(filtered.size() + " of " + allRecipes.size() + " saved recipes");
            for (RecipeSummary recipe : filtered) {
                recipeList.add(new RecipeCardPanel(recipe, true, onOpenDetails, this::removeFavorite));
                recipeList.add(Box.createVerticalStrut(7));
            }
        }
        updateRecipeList();
    }

    private void updateRecipeList() {
        recipeList.revalidate();
        recipeList.repaint();
    }

    private void removeFavorite(RecipeSummary recipe) {
        UserId userId = sessionManager.getCurrentUserId().orElse(null);
        if (userId == null) {
            renderFailure("Log in to update your Favorites.");
            return;
        }
        statusLabel.setText("Updating Favorites...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                removeController.remove(userId, recipe.getKey());
                return null;
            }

            @Override
            protected void done() {
                if (actionViewModel.isSuccess()) {
                    refresh();
                    onFavoritesChanged.run();
                } else {
                    renderFailure(actionViewModel.getMessage());
                }
            }
        }.execute();
    }

    private void renderFailure(String message) {
        loadFailed = true;
        allRecipes = List.of();
        recipeList.removeAll();
        recipeList.revalidate();
        recipeList.repaint();
        statusLabel.setForeground(UiTheme.ERROR);
        statusLabel.setText(message == null || message.isBlank()
                ? "Could not load Favorites. Please try again." : message);
    }

    private record LoadResult(List<RecipeSummary> recipes, boolean success, String message) {}
}
