package com.recipefinder.ui.windows;

import com.recipefinder.ui.AppBuilder;
import com.recipefinder.ui.navigation.ViewNavigator;
import com.recipefinder.ui.views.RecipeDetailsView;
import com.recipefinder.ui.views.SearchView;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;

public final class MainWindow extends JFrame {
    public static final String SEARCH_VIEW = "search";
    public static final String DETAILS_VIEW = "details";

    private final CardLayout layout = new CardLayout();
    private final JPanel container = new JPanel(layout);

    public MainWindow() {
        super("Recipe Finder");
        AppBuilder.AppComponents components = AppBuilder.build();

        ViewNavigator navigator = new ViewNavigator(container, layout);
        RecipeDetailsView detailsView = new RecipeDetailsView(
                components.detailsController, components.detailsViewModel);
        detailsView.setOnBack(() -> navigator.show(SEARCH_VIEW));

        SearchView searchView = new SearchView(
                components.searchController, components.searchViewModel,
                recipe -> {
                    navigator.show(DETAILS_VIEW);
                    detailsView.load(recipe.getKey());
                });

        container.add(searchView, SEARCH_VIEW);
        container.add(detailsView, DETAILS_VIEW);
        setContentPane(container);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(720, 620);
        setLocationRelativeTo(null);
        navigator.show(SEARCH_VIEW);
    }
}
