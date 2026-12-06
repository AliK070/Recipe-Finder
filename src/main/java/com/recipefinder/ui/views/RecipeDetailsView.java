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
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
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
                // Presenter updates may arrive from a worker thread; render on Swing's EDT.
                javax.swing.SwingUtilities.invokeLater(this::render);
            }
        });
        render();
    }

    public void setOnBack(Runnable onBack) { this.onBack = onBack; }

    /** Loads details in the background so the gateway does not block Swing's event thread. */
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

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        UiTheme.styleHeading(titleLabel);
        metaLabel.setForeground(UiTheme.MUTED);
        statusLabel.setForeground(UiTheme.ERROR);
        details.add(titleLabel);
        details.add(Box.createVerticalStrut(4));
        details.add(metaLabel);
        details.add(Box.createVerticalStrut(4));
        details.add(statusLabel);
        top.add(details, BorderLayout.CENTER);

        JButton back = new JButton("Back");
        UiTheme.styleSecondaryButton(back);
        back.addActionListener(event -> { if (onBack != null) onBack.run(); });

        imageLabel.setPreferredSize(new Dimension(132, 100));
        imageLabel.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        imageLabel.setBackground(UiTheme.SURFACE);
        imageLabel.setForeground(UiTheme.MUTED);

        JPanel actions = new JPanel(new BorderLayout(0, 8));
        actions.setOpaque(false);
        actions.add(back, BorderLayout.NORTH);
        actions.add(imageLabel, BorderLayout.CENTER);
        top.add(actions, BorderLayout.EAST);
        return top;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);

        JPanel ingredientSection = new JPanel(new BorderLayout(0, 8));
        UiTheme.styleCard(ingredientSection);
        JLabel ingredientsTitle = new JLabel("Ingredients");
        ingredientsTitle.setFont(ingredientsTitle.getFont().deriveFont(Font.BOLD, 12f));
        ingredientsTitle.setForeground(UiTheme.ACCENT);
        ingredientsPanel.setLayout(new GridLayout(0, 2, 10, 4));
        ingredientsPanel.setOpaque(false);
        JScrollPane ingredientsScroll = new JScrollPane(ingredientsPanel);
        ingredientsScroll.setBorder(BorderFactory.createEmptyBorder());
        ingredientsScroll.getViewport().setBackground(UiTheme.SURFACE);
        ingredientsScroll.getVerticalScrollBar().setUnitIncrement(16);
        ingredientSection.add(ingredientsTitle, BorderLayout.NORTH);
        ingredientSection.add(ingredientsScroll, BorderLayout.CENTER);

        JPanel instructionsSection = new JPanel(new BorderLayout(0, 8));
        UiTheme.styleCard(instructionsSection);
        JLabel instructionsTitle = new JLabel("Instructions");
        instructionsTitle.setFont(instructionsTitle.getFont().deriveFont(Font.BOLD, 12f));
        instructionsTitle.setForeground(UiTheme.ACCENT);
        instructions.setEditable(false);
        instructions.setLineWrap(true);
        instructions.setWrapStyleWord(true);
        instructions.setOpaque(false);
        instructions.setFont(UIManager.getFont("Label.font"));
        instructions.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        instructions.setMargin(new Insets(0, 0, 0, 0));
        JScrollPane instructionsScroll = new JScrollPane(instructions);
        instructionsScroll.setBorder(BorderFactory.createEmptyBorder());
        instructionsScroll.getViewport().setBackground(UiTheme.SURFACE);
        instructionsScroll.getVerticalScrollBar().setUnitIncrement(16);
        instructionsSection.add(instructionsTitle, BorderLayout.NORTH);
        instructionsSection.add(instructionsScroll, BorderLayout.CENTER);

        GridBagConstraints ingredientsConstraints = new GridBagConstraints();
        ingredientsConstraints.gridx = 0;
        ingredientsConstraints.gridy = 0;
        ingredientsConstraints.weightx = 0.48;
        ingredientsConstraints.weighty = 1;
        ingredientsConstraints.fill = GridBagConstraints.BOTH;
        ingredientsConstraints.insets = new Insets(0, 0, 0, 8);
        content.add(ingredientSection, ingredientsConstraints);

        GridBagConstraints instructionsConstraints = new GridBagConstraints();
        instructionsConstraints.gridx = 1;
        instructionsConstraints.gridy = 0;
        instructionsConstraints.weightx = 0.52;
        instructionsConstraints.weighty = 1;
        instructionsConstraints.fill = GridBagConstraints.BOTH;
        instructionsConstraints.insets = new Insets(0, 8, 0, 0);
        content.add(instructionsSection, instructionsConstraints);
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
                String itemText = measurement.isBlank()
                        ? "• " + ingredient.getName()
                        : "• " + ingredient.getName() + " — " + measurement;
                JTextArea item = new JTextArea(itemText);
                item.setEditable(false);
                item.setFocusable(false);
                item.setLineWrap(true);
                item.setWrapStyleWord(true);
                item.setRows(2);
                item.setColumns(15);
                item.setFont(UIManager.getFont("Label.font"));
                item.setForeground(UiTheme.INK);
                item.setOpaque(false);
                item.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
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
                    int width = 132;
                    int height = 100;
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
