package com.recipefinder.ui.views;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.interface_adapters.viewmodels.ForYouViewModel;
import com.recipefinder.ui.components.RecipeCardPanel;
import com.recipefinder.ui.UiTheme;
import com.recipefinder.usecases.recommendations.getforyou.RecommendedRecipe;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/** Displays personalized recommendations and their favorite controls. */
public final class ForYouView extends JPanel implements PropertyChangeListener, AutoCloseable {
    private final ForYouViewModel viewModel;
    private final Consumer<RecipeSummary> onOpenDetails;
    private final Consumer<RecipeSummary> onToggleFavorite;
    private final JPanel resultsPanel = new JPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final Map<RecipeKey, RecipeCardPanel> cards = new HashMap<>();
    private Set<RecipeKey> favoriteKeys = Set.of();
    private String favoriteLoadError = "";
    private String favoriteActionMessage = "";
    private boolean favoriteActionFailed;
    private boolean favoriteActionsEnabled = true;

    public ForYouView(ForYouViewModel viewModel,
                      Consumer<RecipeSummary> onOpenDetails,
                      Consumer<RecipeSummary> onToggleFavorite) {
        super(new BorderLayout(12, 12));
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.onOpenDetails = Objects.requireNonNull(onOpenDetails, "onOpenDetails");
        this.onToggleFavorite = Objects.requireNonNull(onToggleFavorite, "onToggleFavorite");
        UiTheme.stylePage(this);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel title = new JLabel("For You");
        UiTheme.styleHeading(title);
        JLabel subtitle = new JLabel("Personalized ideas based on your food preferences.");
        subtitle.setForeground(UiTheme.MUTED);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(title);
        heading.add(Box.createVerticalStrut(3));
        heading.add(subtitle);
        add(heading, BorderLayout.NORTH);
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setOpaque(false);
        JScrollPane scrollPane = new JScrollPane(resultsPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
        statusLabel.setForeground(UiTheme.MUTED);
        add(statusLabel, BorderLayout.SOUTH);
        viewModel.addPropertyChangeListener(this);
        render();
    }

    public void setFavoriteKeys(Set<RecipeKey> favoriteKeys) {
        this.favoriteKeys = Set.copyOf(Objects.requireNonNull(favoriteKeys, "favoriteKeys"));
        favoriteLoadError = "";
        favoriteActionMessage = "";
        favoriteActionFailed = false;
        onUiThread(() -> {
            cards.forEach((key, card) -> card.setFavorite(this.favoriteKeys.contains(key)));
            renderStatus();
        });
    }

    public boolean isFavorite(RecipeKey recipeKey) {
        return favoriteKeys.contains(recipeKey);
    }

    public void updateFavorite(RecipeKey recipeKey, boolean favorite) {
        Objects.requireNonNull(recipeKey, "recipeKey");
        java.util.HashSet<RecipeKey> updated = new java.util.HashSet<>(favoriteKeys);
        if (favorite) {
            updated.add(recipeKey);
        } else {
            updated.remove(recipeKey);
        }
        favoriteKeys = Set.copyOf(updated);
        onUiThread(() -> {
            RecipeCardPanel card = cards.get(recipeKey);
            if (card != null) {
                card.setFavorite(favorite);
            }
            renderStatus();
        });
    }

    public void showFavoriteLoadError(String message) {
        favoriteLoadError = message == null || message.isBlank()
                ? "Could not load saved status. Favorite controls are disabled."
                : message + " Favorite controls are disabled until saved status loads.";
        favoriteKeys = Set.of();
        favoriteActionsEnabled = false;
        onUiThread(() -> {
            cards.values().forEach(card -> card.setFavoriteActionEnabled(false));
            renderStatus();
        });
    }

    public void setFavoriteActionsEnabled(boolean enabled) {
        favoriteActionsEnabled = enabled;
        onUiThread(() -> cards.values()
                .forEach(card -> card.setFavoriteActionEnabled(enabled)));
    }

    public void showFavoriteActionMessage(String message, boolean error) {
        favoriteActionMessage = message == null ? "" : message;
        if (error) {
            favoriteActionMessage = favoriteActionMessage.isBlank()
                    ? "Could not update saved recipes. Please try again."
                    : favoriteActionMessage;
        }
        favoriteActionFailed = error;
        onUiThread(this::renderStatus);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        onUiThread(() -> {
            if (ForYouViewModel.RECOMMENDATIONS.equals(event.getPropertyName())) {
                renderRecommendations();
            }
            renderStatus();
        });
    }

    private void render() {
        renderRecommendations();
        renderStatus();
    }

    private void renderRecommendations() {
        resultsPanel.removeAll();
        cards.clear();
        for (RecommendedRecipe recommendation : viewModel.getRecommendations()) {
            RecipeSummary summary = new RecipeSummary(recommendation.key(), recommendation.name(),
                    recommendation.category(), recommendation.cuisine(), recommendation.thumbnailUrl());
            JLabel reason = new JLabel("Preference match: " + recommendation.reason());
            reason.setFont(reason.getFont().deriveFont(Font.BOLD, 12f));
            reason.setForeground(UiTheme.ACCENT_DARK);
            reason.setAlignmentX(LEFT_ALIGNMENT);
            resultsPanel.add(reason);
            resultsPanel.add(Box.createVerticalStrut(8));
            RecipeCardPanel card = new RecipeCardPanel(summary,
                    favoriteKeys.contains(recommendation.key()), onOpenDetails, onToggleFavorite);
            card.setFavoriteActionEnabled(favoriteActionsEnabled);
            cards.put(recommendation.key(), card);
            resultsPanel.add(card);
            resultsPanel.add(Box.createVerticalStrut(16));
        }
        resultsPanel.revalidate();
        resultsPanel.repaint();
    }

    private void renderStatus() {
        if (!viewModel.getErrorMessage().isBlank()) {
            showStatus(viewModel.getErrorMessage(), UiTheme.ERROR);
        } else if (!favoriteLoadError.isBlank()) {
            showStatus(favoriteLoadError, UiTheme.ERROR);
        } else if (favoriteActionFailed) {
            showStatus(favoriteActionMessage, UiTheme.ERROR);
        } else if (!favoriteActionMessage.isBlank()) {
            showStatus(favoriteActionMessage, UiTheme.MUTED);
        } else if (viewModel.getRecommendations().isEmpty()) {
            String message = viewModel.isLoading() ? "Loading recommendations..."
                    : viewModel.getMessage().isBlank() ? "No recommendations are available yet."
                    : viewModel.getMessage();
            showStatus(message, UiTheme.MUTED);
        } else if (viewModel.isLoading()) {
            showStatus("Refreshing recommendations...", UiTheme.MUTED);
        } else {
            showStatus(viewModel.getMessage(), UiTheme.MUTED);
        }
    }

    private void showStatus(String message, Color color) {
        statusLabel.setText(message == null || message.isBlank() ? " " : message);
        statusLabel.setForeground(color);
    }

    private static void onUiThread(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }

    @Override
    public void close() {
        viewModel.removePropertyChangeListener(this);
    }
}
