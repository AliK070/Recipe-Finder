package com.recipefinder.ui.views;

import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.interface_adapters.controllers.GetRecipeDetailsController;
import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.Insets;
import java.net.URI;

public final class RecipeDetailsView extends JPanel {
    private final GetRecipeDetailsController controller;
    private final RecipeDetailsViewModel viewModel;
    private final JLabel titleLabel = new JLabel("Recipe details");
    private final JLabel metaLabel = new JLabel();
    private final JLabel imageLabel = new JLabel("Photo", SwingConstants.CENTER);
    private final JPanel ingredientsPanel = new JPanel();
    private final JTextArea instructions = new JTextArea();
    private final JLabel statusLabel = new JLabel();
    private Runnable onBack;

    public RecipeDetailsView(GetRecipeDetailsController controller, RecipeDetailsViewModel viewModel) {
        this(controller, viewModel, null);
    }

    public RecipeDetailsView(GetRecipeDetailsController controller, RecipeDetailsViewModel viewModel,
                             Runnable onBack) {
        super(new BorderLayout(12, 12));
        this.controller = controller;
        this.viewModel = viewModel;
        this.onBack = onBack;

        UiTheme.stylePage(this);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        add(buildTop(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        viewModel.addPropertyChangeListener(event -> {
            if (RecipeDetailsViewModel.RECIPE.equals(event.getPropertyName())
                    || RecipeDetailsViewModel.ERROR_MESSAGE.equals(event.getPropertyName())
                    || RecipeDetailsViewModel.LOADING.equals(event.getPropertyName())) {
                javax.swing.SwingUtilities.invokeLater(this::render);
            }
        });
        render();
    }

    public void setOnBack(Runnable onBack) { this.onBack = onBack; }

    public void load(RecipeKey key) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute(key);
                return null;
            }
        }.execute();
    }

    public void load(String provider, String id) {
        load(new RecipeKey(provider, id));
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout(10, 4));
        top.setOpaque(false);
        UiTheme.styleHeading(titleLabel);
        metaLabel.setForeground(UiTheme.MUTED);
        top.add(titleLabel, BorderLayout.NORTH);
        top.add(metaLabel, BorderLayout.CENTER);
        statusLabel.setForeground(UiTheme.ERROR);
        top.add(statusLabel, BorderLayout.SOUTH);

        JButton back = new JButton("Back");
        UiTheme.styleSecondaryButton(back);
        back.addActionListener(event -> { if (onBack != null) onBack.run(); });
        top.add(back, BorderLayout.EAST);
        return top;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setOpaque(false);

        imageLabel.setPreferredSize(new Dimension(180, 180));
        imageLabel.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        imageLabel.setBackground(UiTheme.SURFACE);
        imageLabel.setForeground(UiTheme.MUTED);
        content.add(imageLabel, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);

        JLabel ingredientsTitle = new JLabel("INGREDIENTS");
        ingredientsTitle.setFont(ingredientsTitle.getFont().deriveFont(Font.BOLD, 12f));
        ingredientsTitle.setForeground(UiTheme.ACCENT);
        ingredientsPanel.setLayout(new BoxLayout(ingredientsPanel, BoxLayout.Y_AXIS));
        ingredientsPanel.setOpaque(false);
        ingredientsPanel.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));

        JLabel instructionsTitle = new JLabel("INSTRUCTIONS");
        instructionsTitle.setFont(instructionsTitle.getFont().deriveFont(Font.BOLD, 12f));
        instructionsTitle.setForeground(UiTheme.ACCENT);
        instructions.setEditable(false);
        instructions.setLineWrap(true);
        instructions.setWrapStyleWord(true);
        instructions.setBackground(UiTheme.SURFACE);
        instructions.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        instructions.setMargin(new Insets(0, 0, 0, 0));

        text.add(ingredientsTitle);
        text.add(Box.createVerticalStrut(5));
        text.add(ingredientsPanel);
        text.add(Box.createVerticalStrut(12));
        text.add(instructionsTitle);
        text.add(Box.createVerticalStrut(5));
        text.add(instructions);

        JScrollPane scroll = new JScrollPane(text);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.PAGE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        content.add(scroll, BorderLayout.CENTER);
        return content;
    }

    private void render() {
        if (viewModel.isLoading()) {
            statusLabel.setText("Loading recipe details...");
            return;
        }
        if (!viewModel.getErrorMessage().isBlank()) {
            statusLabel.setText(viewModel.getErrorMessage());
        } else {
            statusLabel.setText("");
        }

        Recipe recipe = viewModel.getRecipe();
        if (recipe == null) {
            titleLabel.setText("Recipe details");
            metaLabel.setText("");
            imageLabel.setIcon(null);
            imageLabel.setText("Photo unavailable");
            ingredientsPanel.removeAll();
            instructions.setText("");
            revalidate();
            repaint();
            return;
        }

        titleLabel.setText(recipe.getName());
        String category = recipe.getCategory();
        String cuisine = recipe.getCuisine();
        metaLabel.setText(String.join(" / ",
                category.isBlank() ? "Recipe" : category,
                cuisine.isBlank() ? "Unknown cuisine" : cuisine));

        ingredientsPanel.removeAll();
        if (recipe.getIngredients().isEmpty()) {
            JLabel none = new JLabel("No ingredient list available.");
            none.setForeground(UiTheme.MUTED);
            ingredientsPanel.add(none);
        } else {
            for (Ingredient ingredient : recipe.getIngredients()) {
                String measurement = ingredient.getMeasurement();
                JLabel item = new JLabel(measurement.isBlank()
                        ? "• " + ingredient.getName()
                        : "• " + ingredient.getName() + " — " + measurement);
                item.setForeground(UiTheme.INK);
                item.setBorder(BorderFactory.createEmptyBorder(3, 0, 5, 0));
                ingredientsPanel.add(item);
            }
        }
        instructions.setText(recipe.getInstructions().isBlank()
                ? "No instructions available."
                : recipe.getInstructions());
        loadImage(recipe.getThumbnailUrl());

        ingredientsPanel.revalidate();
        ingredientsPanel.repaint();
        revalidate();
        repaint();
    }

    private void loadImage(String url) {
        imageLabel.setIcon(null);
        if (url == null || url.isBlank()) {
            imageLabel.setText("Photo unavailable");
            return;
        }
        imageLabel.setText("Loading photo...");
        new SwingWorker<Image, Void>() {
            @Override
            protected Image doInBackground() {
                try {
                    return javax.imageio.ImageIO.read(URI.create(url).toURL());
                } catch (Exception exception) {
                    return null;
                }
            }

            @Override
            protected void done() {
                try {
                    Image image = get();
                    if (image == null) {
                        imageLabel.setText("Photo unavailable");
                        return;
                    }
                    int width = 180;
                    int height = 180;
                    Image scaled = image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
                    imageLabel.setIcon(new ImageIcon(scaled));
                    imageLabel.setText("");
                } catch (Exception exception) {
                    imageLabel.setText("Photo unavailable");
                }
            }
        }.execute();
    }
}
