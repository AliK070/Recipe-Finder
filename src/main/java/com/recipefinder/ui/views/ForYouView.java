package com.recipefinder.ui.views;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.interface_adapters.viewmodels.ForYouViewModel;
import com.recipefinder.ui.components.RecipeCardPanel;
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
import java.util.List;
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
    private Set<RecipeKey> favoriteKeys = Set.of();

    public ForYouView(ForYouViewModel viewModel,
                      Consumer<RecipeSummary> onOpenDetails,
                      Consumer<RecipeSummary> onToggleFavorite) {
        super(new BorderLayout(12, 12));
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.onOpenDetails = Objects.requireNonNull(onOpenDetails, "onOpenDetails");
        this.onToggleFavorite = Objects.requireNonNull(onToggleFavorite, "onToggleFavorite");
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel title = new JLabel("For You");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        add(title, BorderLayout.NORTH);
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(resultsPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
        statusLabel.setForeground(new Color(95, 110, 120));
        add(statusLabel, BorderLayout.SOUTH);
        viewModel.addPropertyChangeListener(this);
        render();
    }

    public void setFavoriteKeys(Set<RecipeKey> favoriteKeys) {
        this.favoriteKeys = Set.copyOf(Objects.requireNonNull(favoriteKeys, "favoriteKeys"));
        onUiThread(this::render);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        onUiThread(this::render);
    }

    private void render() {
        resultsPanel.removeAll();
        if (!viewModel.getErrorMessage().isBlank()) {
            showStatus(viewModel.getErrorMessage(), new Color(170, 78, 55));
        } else if (viewModel.getRecommendations().isEmpty()) {
            String message = viewModel.isLoading() ? "Loading recommendations..."
                    : viewModel.getMessage().isBlank() ? "No recommendations are available yet."
                    : viewModel.getMessage();
            showStatus(message, new Color(95, 110, 120));
        } else {
            List<RecommendedRecipe> recommendations = viewModel.getRecommendations();
            showStatus(viewModel.isLoading() ? "Refreshing recommendations..." : viewModel.getMessage(),
                    new Color(95, 110, 120));
            for (RecommendedRecipe recommendation : recommendations) {
                RecipeSummary summary = new RecipeSummary(recommendation.key(), recommendation.name(),
                        recommendation.category(), recommendation.cuisine(), recommendation.thumbnailUrl());
                JLabel reason = new JLabel(recommendation.reason());
                reason.setForeground(new Color(95, 110, 120));
                reason.setAlignmentX(LEFT_ALIGNMENT);
                resultsPanel.add(reason);
                resultsPanel.add(Box.createVerticalStrut(4));
                resultsPanel.add(new RecipeCardPanel(summary,
                        favoriteKeys.contains(recommendation.key()), onOpenDetails, onToggleFavorite));
                resultsPanel.add(Box.createVerticalStrut(10));
            }
        }
        resultsPanel.revalidate();
        resultsPanel.repaint();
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
