package com.recipefinder.ui.components;

import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.ui.UiTheme;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.net.URI;
import java.util.Objects;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

/** Reusable recipe card with a favorite toggle and details action. */
public final class RecipeCardPanel extends JPanel {
    private final RecipeSummary recipe;
    private final JButton favoriteButton;

    public RecipeCardPanel(
            RecipeSummary recipe,
            boolean favorite,
            Consumer<RecipeSummary> onOpenDetails,
            Consumer<RecipeSummary> onToggleFavorite) {
        super(new BorderLayout(10, 4));
        this.recipe = Objects.requireNonNull(recipe, "recipe");
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        UiTheme.styleCard(this);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        JLabel name = new JLabel(recipe.getName());
        name.setFont(name.getFont().deriveFont(Font.BOLD, 14f));
        String subtitle = String.join(" / ",
                recipe.getCategory().isBlank() ? "Recipe" : recipe.getCategory(),
                recipe.getCuisine().isBlank() ? "Unknown cuisine" : recipe.getCuisine());
        JLabel meta = new JLabel(subtitle);
        meta.setForeground(UiTheme.MUTED);
        text.add(name);
        text.add(meta);
        add(text, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        JLabel photo = new JLabel("Photo", SwingConstants.CENTER);
        photo.setPreferredSize(new Dimension(72, 54));
        photo.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        photo.setBackground(UiTheme.PAGE);
        photo.setForeground(UiTheme.MUTED);
        actions.add(photo);

        if (onToggleFavorite == null) {
            favoriteButton = null;
        } else {
            favoriteButton = new JButton();
            UiTheme.stylePrimaryButton(favoriteButton);
            setFavorite(favorite);
            favoriteButton.addActionListener(event -> onToggleFavorite.accept(this.recipe));
            actions.add(favoriteButton);
        }

        if (onOpenDetails != null) {
            JButton open = new JButton("See details");
            UiTheme.stylePrimaryButton(open);
            open.addActionListener(event -> onOpenDetails.accept(this.recipe));
            actions.add(open);
        }
        add(actions, BorderLayout.EAST);
        loadImage(photo, recipe.getThumbnailUrl());
    }

    public void setFavorite(boolean favorite) {
        if (favoriteButton == null) return;
        favoriteButton.setText(favorite ? "♥ Saved" : "♡ Save");
        favoriteButton.setToolTipText(favorite ? "Remove from Favorites" : "Save to Favorites");
    }

    public void setFavoriteActionEnabled(boolean enabled) {
        if (favoriteButton != null) favoriteButton.setEnabled(enabled);
    }

    private static void loadImage(JLabel target, String url) {
        if (url == null || url.isBlank()) {
            target.setText("No photo");
            return;
        }
        new SwingWorker<Image, Void>() {
            @Override
            protected Image doInBackground() {
                try {
                    return ImageIO.read(URI.create(url).toURL());
                } catch (Exception exception) {
                    return null;
                }
            }

            @Override
            protected void done() {
                try {
                    Image image = get();
                    if (image == null) {
                        target.setText("No photo");
                    } else {
                        target.setText("");
                        target.setIcon(new javax.swing.ImageIcon(
                                image.getScaledInstance(72, 54, Image.SCALE_SMOOTH)));
                    }
                } catch (Exception exception) {
                    target.setText("No photo");
                }
            }
        }.execute();
    }
}
