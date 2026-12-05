package com.recipefinder.ui.views;

import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.interface_adapters.controllers.SearchRecipesController;
import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.ImageIcon;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Image;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

public final class SearchView extends JPanel {
    private static final String ALL_CATEGORIES = "All categories";
    private static final String ALL_CUISINES = "All cuisines";
    private static final String RELEVANCE = "Relevance";
    private static final String NAME_ASCENDING = "Name A-Z";
    private static final String NAME_DESCENDING = "Name Z-A";
    private static final int LIVE_SEARCH_DELAY_MS = 350;

    private final SearchViewModel viewModel;
    private final SearchRecipesController controller;
    private final Consumer<RecipeSummary> onOpenDetails;
    private final Consumer<RecipeSummary> onToggleFavorite;
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JComboBox<String> cuisineFilter = new JComboBox<>();
    private final JComboBox<String> sortOrder = new JComboBox<>(
            new String[]{RELEVANCE, NAME_ASCENDING, NAME_DESCENDING});
    private final JPanel resultsPanel = new JPanel();
    private final JLabel statusLabel = new JLabel("Enter a recipe name or part of a name to search.");
    private final Map<String, ImageIcon> thumbnailCache = new HashMap<>();
    private final Set<String> unavailableThumbnails = new HashSet<>();
    private final Map<String, List<JLabel>> pendingThumbnailLabels = new HashMap<>();
    private final Map<RecipeKey, JButton> favoriteButtons = new HashMap<>();
    private Set<RecipeKey> favoriteKeys = Set.of();
    private String favoriteActionMessage = "";
    private boolean favoriteActionFailed;
    private boolean favoriteActionsEnabled = true;
    private final Timer liveSearchTimer = new Timer(
            LIVE_SEARCH_DELAY_MS, event -> submitLatestQuery());
    private String latestQuery = "";
    private String activeQuery = "";
    private String pendingQuery;
    private boolean searchRunning;
    private boolean updatingFilters;
    private boolean filterOptionsUpdatePending;

    public SearchView(SearchRecipesController controller, SearchViewModel viewModel) {
        this(controller, viewModel, null, null);
    }

    public SearchView(SearchRecipesController controller, SearchViewModel viewModel,
                      Consumer<RecipeSummary> onOpenDetails) {
        this(controller, viewModel, onOpenDetails, null);
    }

    public SearchView(SearchRecipesController controller, SearchViewModel viewModel,
                      Consumer<RecipeSummary> onOpenDetails,
                      Consumer<RecipeSummary> onToggleFavorite) {
        super(new BorderLayout(12, 12));
        this.controller = controller;
        this.viewModel = viewModel;
        this.onOpenDetails = onOpenDetails;
        this.onToggleFavorite = onToggleFavorite;

        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        add(buildSearchPanel(), BorderLayout.NORTH);

        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setOpaque(false);
        JScrollPane scrollPane = new JScrollPane(resultsPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        categoryFilter.addActionListener(event -> {
            if (!updatingFilters) renderResults();
        });
        cuisineFilter.addActionListener(event -> {
            if (!updatingFilters) renderResults();
        });
        sortOrder.addActionListener(event -> renderResults());
        PopupMenuListener filterPopupListener = new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent event) {
                // Keep the current option model stable while the user is choosing.
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent event) {
                refreshDeferredFilterOptions();
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent event) {
                refreshDeferredFilterOptions();
            }
        };
        categoryFilter.addPopupMenuListener(filterPopupListener);
        cuisineFilter.addPopupMenuListener(filterPopupListener);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                scheduleLiveSearch();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                scheduleLiveSearch();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                scheduleLiveSearch();
            }
        });
        viewModel.addPropertyChangeListener(event -> {
            Runnable update = () -> {
                String property = event.getPropertyName();
                if (SearchViewModel.RESULTS.equals(property)) {
                    if (Objects.equals(viewModel.getQuery(), latestQuery)) {
                        updateFilterOptions();
                    }
                    renderResults();
                }
                if (SearchViewModel.ERROR_MESSAGE.equals(property)) renderStatus();
                if (SearchViewModel.LOADING.equals(property)) renderStatus();
            };
            if (SwingUtilities.isEventDispatchThread()) update.run();
            else SwingUtilities.invokeLater(update);
        });
        categoryFilter.setEnabled(false);
        cuisineFilter.setEnabled(false);
        sortOrder.setEnabled(false);
        updateFilterOptions();
        renderResults();
        renderStatus();
    }

    private JPanel buildSearchPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        JLabel title = new JLabel("Search recipes");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));

        JLabel inputLabel = new JLabel("Recipe name");
        inputLabel.setFont(inputLabel.getFont().deriveFont(Font.BOLD, 12f));
        JButton searchButton = new JButton("Search");
        searchButton.setBackground(new Color(53, 123, 112));
        searchButton.setForeground(Color.WHITE);
        searchButton.setOpaque(true);
        searchButton.setContentAreaFilled(true);
        searchButton.setBorderPainted(false);
        searchButton.setFocusPainted(false);

        searchButton.addActionListener(event -> search());
        searchField.addActionListener(event -> search());

        GridBagConstraints titleConstraints = new GridBagConstraints();
        titleConstraints.gridx = 0; titleConstraints.gridy = 0;
        titleConstraints.gridwidth = 2; titleConstraints.anchor = GridBagConstraints.WEST;
        titleConstraints.insets = new Insets(0, 0, 10, 0);
        panel.add(title, titleConstraints);

        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0; labelConstraints.gridy = 1;
        labelConstraints.gridwidth = 2; labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(0, 0, 4, 0);
        panel.add(inputLabel, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 0; fieldConstraints.gridy = 2;
        fieldConstraints.weightx = 1; fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(0, 0, 7, 8);
        panel.add(searchField, fieldConstraints);

        GridBagConstraints buttonConstraints = new GridBagConstraints();
        buttonConstraints.gridx = 1; buttonConstraints.gridy = 2;
        buttonConstraints.insets = new Insets(0, 0, 7, 0);
        panel.add(searchButton, buttonConstraints);

        GridBagConstraints statusConstraints = new GridBagConstraints();
        statusConstraints.gridx = 0; statusConstraints.gridy = 3;
        statusConstraints.gridwidth = 2; statusConstraints.anchor = GridBagConstraints.WEST;
        statusLabel.setForeground(new Color(95, 110, 120));
        panel.add(statusLabel, statusConstraints);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Category"));
        filters.add(categoryFilter);
        filters.add(new JLabel("Cuisine"));
        filters.add(cuisineFilter);
        filters.add(new JLabel("Sort"));
        filters.add(sortOrder);
        GridBagConstraints filterConstraints = new GridBagConstraints();
        filterConstraints.gridx = 0;
        filterConstraints.gridy = 4;
        filterConstraints.gridwidth = 2;
        filterConstraints.anchor = GridBagConstraints.WEST;
        filterConstraints.insets = new Insets(8, 0, 0, 0);
        panel.add(filters, filterConstraints);
        return panel;
    }

    public void search() {
        latestQuery = searchField.getText().trim();
        liveSearchTimer.stop();
        if (searchRunning) {
            pendingQuery = latestQuery;
            renderResults();
            renderStatus();
            return;
        }
        if (latestQuery.isEmpty()) {
            clearSearchState();
            return;
        }
        pendingQuery = null;
        startSearch(latestQuery);
    }

    /** Sets the current account's saved recipe keys and refreshes visible controls. */
    public void setFavoriteKeys(Set<RecipeKey> favoriteKeys) {
        this.favoriteKeys = Set.copyOf(Objects.requireNonNull(favoriteKeys, "favoriteKeys"));
        favoriteActionMessage = "";
        favoriteActionFailed = false;
        onUiThread(() -> {
            if (Objects.equals(viewModel.getQuery(), latestQuery)) {
                renderResults();
            }
            setFavoriteActionsEnabled(favoriteActionsEnabled);
            renderStatus();
        });
    }

    public boolean isFavorite(RecipeKey recipeKey) {
        return favoriteKeys.contains(recipeKey);
    }

    public void updateFavorite(RecipeKey recipeKey, boolean favorite) {
        Objects.requireNonNull(recipeKey, "recipeKey");
        Set<RecipeKey> updated = new HashSet<>(favoriteKeys);
        if (favorite) {
            updated.add(recipeKey);
        } else {
            updated.remove(recipeKey);
        }
        favoriteKeys = Set.copyOf(updated);
        onUiThread(() -> {
            JButton button = favoriteButtons.get(recipeKey);
            if (button != null) {
                setFavoriteButtonText(button, favorite);
            }
        });
    }

    public void setFavoriteActionsEnabled(boolean enabled) {
        favoriteActionsEnabled = enabled;
        onUiThread(() -> favoriteButtons.values().forEach(button -> button.setEnabled(enabled)));
    }

    public void showFavoriteLoadError(String message) {
        favoriteActionsEnabled = false;
        favoriteActionFailed = true;
        favoriteActionMessage = message == null || message.isBlank()
                ? "Could not load saved status. Favorite controls are disabled."
                : message + " Favorite controls are disabled until saved status loads.";
        onUiThread(() -> {
            favoriteButtons.values().forEach(button -> button.setEnabled(false));
            renderStatus();
        });
    }

    public void showFavoriteActionMessage(String message, boolean error) {
        favoriteActionMessage = message == null || message.isBlank()
                ? "Could not update saved recipes. Please try again."
                : message;
        favoriteActionFailed = error;
        onUiThread(this::renderStatus);
    }

    private static void onUiThread(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }

    private void scheduleLiveSearch() {
        latestQuery = searchField.getText().trim();
        viewModel.setErrorMessage("");

        if (searchRunning) {
            pendingQuery = latestQuery;
        }

        if (latestQuery.isEmpty()) {
            liveSearchTimer.stop();
            if (!searchRunning) {
                clearSearchState();
            } else {
                renderResults();
                renderStatus();
            }
            return;
        }

        liveSearchTimer.restart();
        renderResults();
        renderStatus();
    }

    private void submitLatestQuery() {
        if (latestQuery.isEmpty()) {
            if (!searchRunning) {
                clearSearchState();
            } else {
                pendingQuery = "";
            }
            return;
        }
        if (searchRunning) {
            pendingQuery = latestQuery;
            return;
        }
        pendingQuery = null;
        startSearch(latestQuery);
    }

    private void startSearch(String query) {
        activeQuery = query;
        searchRunning = true;
        viewModel.setLoading(true);
        viewModel.setErrorMessage("");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(query);
                return null;
            }

            @Override
            protected void done() {
                searchRunning = false;

                if (pendingQuery != null) {
                    String nextQuery = pendingQuery;
                    pendingQuery = null;
                    if (!nextQuery.equals(activeQuery)) {
                        if (liveSearchTimer.isRunning()) {
                            pendingQuery = nextQuery;
                        } else if (nextQuery.isEmpty()) {
                            clearSearchState();
                        } else {
                            startSearch(nextQuery);
                        }
                        return;
                    }
                }

                if (!Objects.equals(activeQuery, latestQuery)) {
                    if (latestQuery.isEmpty()) {
                        clearSearchState();
                    } else if (!liveSearchTimer.isRunning()) {
                        startSearch(latestQuery);
                    }
                    return;
                }
                renderResults();
                renderStatus();
            }
        }.execute();
    }

    private void clearSearchState() {
        latestQuery = "";
        pendingQuery = null;
        viewModel.setQuery("");
        viewModel.setResults(List.of());
        viewModel.setErrorMessage("");
        viewModel.setLoading(false);
        updateFilterOptions();
        renderResults();
        renderStatus();
    }

    private void renderStatus() {
        if (!favoriteActionMessage.isBlank()) {
            statusLabel.setText(favoriteActionMessage);
            statusLabel.setForeground(favoriteActionFailed
                    ? new Color(170, 78, 55)
                    : new Color(95, 110, 120));
        } else if (latestQuery.isEmpty()) {
            statusLabel.setText("Enter a recipe name or part of a name to search.");
            statusLabel.setForeground(new Color(95, 110, 120));
        } else if (searchRunning || liveSearchTimer.isRunning()
                || !Objects.equals(viewModel.getQuery(), latestQuery)
                || viewModel.isLoading()) {
            statusLabel.setText("Searching...");
            statusLabel.setForeground(new Color(95, 110, 120));
        } else if (!viewModel.getErrorMessage().isBlank()) {
            statusLabel.setText(viewModel.getErrorMessage());
            statusLabel.setForeground(new Color(170, 78, 55));
        } else if (viewModel.getResults().isEmpty() && !viewModel.getQuery().isBlank()) {
            statusLabel.setText("No matches found. Try a different recipe name.");
            statusLabel.setForeground(new Color(95, 110, 120));
        } else {
            statusLabel.setText("Enter a recipe name or part of a name to search.");
            statusLabel.setForeground(new Color(95, 110, 120));
        }
    }

    private void renderResults() {
        resultsPanel.removeAll();
        favoriteButtons.clear();
        if (latestQuery.isEmpty() || !Objects.equals(viewModel.getQuery(), latestQuery)) {
            resultsPanel.revalidate();
            resultsPanel.repaint();
            return;
        }
        List<RecipeSummary> allRecipes = viewModel.getResults();
        List<RecipeSummary> recipes = getFilteredResults(allRecipes);
        if (!recipes.isEmpty()) {
            JLabel heading = new JLabel("RESULTS (" + recipes.size() + " of " + allRecipes.size() + ")");
            heading.setFont(heading.getFont().deriveFont(Font.BOLD, 12f));
            heading.setForeground(new Color(53, 123, 112));
            heading.setAlignmentX(LEFT_ALIGNMENT);
            resultsPanel.add(heading);
            resultsPanel.add(Box.createVerticalStrut(7));
        } else if (!allRecipes.isEmpty()) {
            JLabel emptyState = new JLabel("No recipes match these filters.");
            emptyState.setForeground(new Color(95, 110, 120));
            emptyState.setAlignmentX(LEFT_ALIGNMENT);
            resultsPanel.add(emptyState);
        }
        for (RecipeSummary recipe : recipes) {
            resultsPanel.add(buildResultRow(recipe));
            resultsPanel.add(Box.createVerticalStrut(7));
        }
        resultsPanel.revalidate();
        resultsPanel.repaint();
    }

    private List<RecipeSummary> getFilteredResults(List<RecipeSummary> recipes) {
        String category = (String) categoryFilter.getSelectedItem();
        String cuisine = (String) cuisineFilter.getSelectedItem();
        List<RecipeSummary> filtered = new ArrayList<>();
        for (RecipeSummary recipe : recipes) {
            if (category != null && !ALL_CATEGORIES.equals(category)
                    && !category.equalsIgnoreCase(recipe.getCategory())) continue;
            if (cuisine != null && !ALL_CUISINES.equals(cuisine)
                    && !cuisine.equalsIgnoreCase(recipe.getCuisine())) continue;
            filtered.add(recipe);
        }

        String selectedSort = (String) sortOrder.getSelectedItem();
        if (NAME_ASCENDING.equals(selectedSort)) {
            filtered.sort(Comparator.comparing(RecipeSummary::getName, String.CASE_INSENSITIVE_ORDER));
        } else if (NAME_DESCENDING.equals(selectedSort)) {
            filtered.sort(Comparator.comparing(RecipeSummary::getName,
                    String.CASE_INSENSITIVE_ORDER).reversed());
        }
        return filtered;
    }

    private void updateFilterOptions() {
        if (categoryFilter.isPopupVisible() || cuisineFilter.isPopupVisible()) {
            filterOptionsUpdatePending = true;
            return;
        }

        filterOptionsUpdatePending = false;
        updatingFilters = true;
        try {
            String selectedCategory = (String) categoryFilter.getSelectedItem();
            String selectedCuisine = (String) cuisineFilter.getSelectedItem();
            Set<String> categories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            Set<String> cuisines = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (RecipeSummary recipe : viewModel.getResults()) {
                if (!recipe.getCategory().isBlank()) categories.add(recipe.getCategory());
                if (!recipe.getCuisine().isBlank()) cuisines.add(recipe.getCuisine());
            }
            categoryFilter.setModel(createFilterModel(ALL_CATEGORIES, categories, selectedCategory));
            cuisineFilter.setModel(createFilterModel(ALL_CUISINES, cuisines, selectedCuisine));
            boolean hasResults = !viewModel.getResults().isEmpty();
            categoryFilter.setEnabled(hasResults);
            cuisineFilter.setEnabled(hasResults);
            sortOrder.setEnabled(hasResults);
        } finally {
            updatingFilters = false;
        }
    }

    private void refreshDeferredFilterOptions() {
        SwingUtilities.invokeLater(() -> {
            if (filterOptionsUpdatePending
                    && !categoryFilter.isPopupVisible()
                    && !cuisineFilter.isPopupVisible()) {
                updateFilterOptions();
                renderResults();
            }
        });
    }

    private DefaultComboBoxModel<String> createFilterModel(String allLabel, Set<String> options,
                                                            String selectedOption) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement(allLabel);
        for (String option : options) model.addElement(option);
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

    private JPanel buildResultRow(RecipeSummary recipe) {
        JPanel row = new JPanel(new BorderLayout(10, 4));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 222, 218)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        JLabel name = new JLabel(recipe.getName());
        name.setFont(name.getFont().deriveFont(Font.BOLD, 14f));
        String category = recipe.getCategory();
        String cuisine = recipe.getCuisine();
        String subtitle = String.join(" / ",
                category.isBlank() ? "Recipe" : category,
                cuisine.isBlank() ? "Unknown cuisine" : cuisine);
        JLabel meta = new JLabel(subtitle);
        meta.setForeground(new Color(95, 110, 120));
        text.add(name);
        text.add(meta);
        row.add(text, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        JLabel photo = new JLabel("Photo", SwingConstants.CENTER);
        photo.setPreferredSize(new Dimension(72, 54));
        photo.setBorder(BorderFactory.createLineBorder(new Color(220, 222, 218)));
        photo.setForeground(new Color(95, 110, 120));
        actions.add(photo);

        if (onToggleFavorite != null) {
            JButton favorite = new JButton();
            favorite.setBackground(new Color(53, 123, 112));
            favorite.setForeground(Color.WHITE);
            favorite.setOpaque(true);
            favorite.setContentAreaFilled(true);
            favorite.setBorderPainted(false);
            favorite.setFocusPainted(false);
            setFavoriteButtonText(favorite, favoriteKeys.contains(recipe.getKey()));
            favorite.setEnabled(favoriteActionsEnabled);
            favorite.addActionListener(event -> onToggleFavorite.accept(recipe));
            favoriteButtons.put(recipe.getKey(), favorite);
            actions.add(favorite);
        }

        JButton open = new JButton("Open details");
        open.setBackground(new Color(53, 123, 112));
        open.setForeground(Color.WHITE);
        open.setOpaque(true);
        open.setContentAreaFilled(true);
        open.setBorderPainted(false);
        open.setFocusPainted(false);
        open.addActionListener(event -> {
            if (onOpenDetails != null) onOpenDetails.accept(recipe);
        });
        actions.add(open);
        row.add(actions, BorderLayout.EAST);

        loadImage(photo, recipe.getThumbnailUrl());
        return row;
    }

    private static void setFavoriteButtonText(JButton button, boolean favorite) {
        button.setText(favorite ? "♥ Saved" : "♡ Save");
        button.setToolTipText(favorite ? "Remove from Favorites" : "Save to Favorites");
    }

    private void loadImage(JLabel target, String url) {
        if (url == null || url.isBlank()) {
            target.setText("No photo");
            return;
        }
        String imageUrl = url.trim();
        ImageIcon cachedImage = thumbnailCache.get(imageUrl);
        if (cachedImage != null) {
            showThumbnail(target, cachedImage);
            return;
        }
        if (unavailableThumbnails.contains(imageUrl)) {
            target.setText("No photo");
            return;
        }

        List<JLabel> waitingLabels = pendingThumbnailLabels.get(imageUrl);
        if (waitingLabels != null) {
            waitingLabels.add(target);
            return;
        }

        List<JLabel> labelsForRequest = new ArrayList<>();
        labelsForRequest.add(target);
        pendingThumbnailLabels.put(imageUrl, labelsForRequest);

        new SwingWorker<ImageIcon, Void>() {
            @Override
            protected ImageIcon doInBackground() {
                try {
                    Image image = javax.imageio.ImageIO.read(URI.create(imageUrl).toURL());
                    if (image == null) {
                        return null;
                    }
                    Image scaled = image.getScaledInstance(72, 54, Image.SCALE_SMOOTH);
                    return new ImageIcon(scaled);
                } catch (Exception exception) {
                    return null;
                }
            }

            @Override
            protected void done() {
                ImageIcon loadedImage = null;
                try {
                    loadedImage = get();
                } catch (Exception exception) {
                    // A failed thumbnail is remembered for this screen session.
                }

                List<JLabel> labels = pendingThumbnailLabels.remove(imageUrl);
                if (loadedImage == null) {
                    unavailableThumbnails.add(imageUrl);
                } else {
                    thumbnailCache.put(imageUrl, loadedImage);
                }
                if (labels != null) {
                    for (JLabel label : labels) {
                        showThumbnail(label, loadedImage);
                    }
                }
            }
        }.execute();
    }

    private static void showThumbnail(JLabel target, ImageIcon image) {
        target.setIcon(image);
        target.setText(image == null ? "No photo" : "");
    }
}
