package com.recipefinder.ui.views;

import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.interface_adapters.controllers.GetRecipeDetailsController;
import com.recipefinder.interface_adapters.controllers.SearchRecipesController;
import com.recipefinder.interface_adapters.presenters.GetRecipeDetailsPresenter;
import com.recipefinder.interface_adapters.presenters.SearchRecipesPresenter;
import com.recipefinder.interface_adapters.viewmodels.RecipeDetailsViewModel;
import com.recipefinder.interface_adapters.viewmodels.SearchViewModel;
import com.recipefinder.testutils.FakeRecipeGateway;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInteractor;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInteractor;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchViewIntegrationTest {

    @Test
    void filtersSortsOpensRecipeDetailsAndReturnsToSearch() throws Exception {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        RecipeSummary appleTart = summary("1", "Apple tart", "Dessert", "French");
        RecipeSummary brownies = summary("2", "Brownies", "Dessert", "American");
        RecipeSummary ratatouille = summary("3", "Ratatouille", "Main", "French");
        gateway.setSearchResults(List.of(appleTart, brownies, ratatouille));
        Recipe brownieDetails = new Recipe(
                brownies.getKey(),
                "Brownies",
                "Bake until set.",
                List.of(new Ingredient("cocoa", "2 tbsp")),
                "",
                "Dessert",
                "American");
        gateway.addRecipe(brownieDetails);

        SearchViewModel searchModel = new SearchViewModel();
        SearchRecipesController searchController = new SearchRecipesController(
                new SearchRecipesInteractor(gateway, new SearchRecipesPresenter(searchModel)),
                searchModel);
        RecipeDetailsViewModel detailsModel = new RecipeDetailsViewModel();
        GetRecipeDetailsController detailsController = new GetRecipeDetailsController(
                new GetRecipeDetailsInteractor(gateway, new GetRecipeDetailsPresenter(detailsModel)),
                detailsModel);
        AtomicReference<SearchView> searchViewReference = new AtomicReference<>();
        AtomicReference<RecipeDetailsView> detailsViewReference = new AtomicReference<>();
        AtomicReference<RecipeSummary> openedRecipe = new AtomicReference<>();
        AtomicReference<Boolean> showingSearch = new AtomicReference<>(true);

        SwingUtilities.invokeAndWait(() -> {
            // Mirror the app's card-to-details flow without creating a top-level window.
            SearchView searchView = new SearchView(searchController, searchModel, recipe -> {
                openedRecipe.set(recipe);
                showingSearch.set(false);
                RecipeDetailsView detailsView = new RecipeDetailsView(
                        detailsController, detailsModel, () -> showingSearch.set(true));
                detailsViewReference.set(detailsView);
                detailsView.load(recipe.getKey());
            });
            searchViewReference.set(searchView);

            findComponent(searchView, JTextField.class).setText("dessert");
            findButton(searchView, "Search").doClick();
        });

        SearchView searchView = searchViewReference.get();
        awaitOnEdt(() -> searchModel.getResults().size() == 3
                && findLabel(searchView, "Apple tart") != null
                && findLabel(searchView, "Brownies") != null);

        SwingUtilities.invokeAndWait(() -> {
            findCombo(searchView, "All categories").setSelectedItem("Dessert");
            findCombo(searchView, "All cuisines").setSelectedItem("American");
        });
        awaitOnEdt(() -> visibleRecipeNames(searchView,
                Set.of("Apple tart", "Brownies", "Ratatouille")).equals(List.of("Brownies")));

        SwingUtilities.invokeAndWait(() -> {
            findCombo(searchView, "All cuisines").setSelectedItem("All cuisines");
            findCombo(searchView, "Relevance").setSelectedItem("Name Z-A");
        });
        awaitOnEdt(() -> visibleRecipeNames(searchView,
                Set.of("Apple tart", "Brownies", "Ratatouille"))
                .equals(List.of("Brownies", "Apple tart")));

        SwingUtilities.invokeAndWait(() -> findButton(searchView, "See details").doClick());
        RecipeDetailsView detailsView = detailsViewReference.get();
        awaitOnEdt(() -> detailsModel.getRecipe() == brownieDetails
                && findLabel(detailsView, "Brownies") != null);

        assertSame(brownies, openedRecipe.get());
        assertEquals(brownies.getKey(), gateway.getLastDetailsKey());
        JTextArea instructions = findTextArea(detailsView, "Bake until set.");
        assertNotNull(instructions);
        assertEquals("Bake until set.", instructions.getText());
        assertFalse(showingSearch.get());

        SwingUtilities.invokeAndWait(() -> findButton(detailsView, "Back").doClick());

        awaitOnEdt(() -> showingSearch.get() && findLabel(searchView, "Brownies") != null);
        assertTrue(showingSearch.get());
        assertEquals(3, searchModel.getResults().size());
        assertNotNull(detailsModel.getRecipe());
    }

    private static RecipeSummary summary(String id, String name, String category, String cuisine) {
        return new RecipeSummary(new RecipeKey("test", id), name, category, cuisine, "");
    }

    // Pump the EDT while polling for asynchronous Swing updates.
    private static void awaitOnEdt(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            AtomicReference<Boolean> satisfied = new AtomicReference<>(false);
            SwingUtilities.invokeAndWait(() -> satisfied.set(condition.getAsBoolean()));
            if (satisfied.get()) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Swing view did not reach the expected state before timeout.");
    }

    private static <T extends Component> T findComponent(Container root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container nested) {
                T found = findComponent(nested, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JButton findButton(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton button && text.equals(button.getText())) {
                return button;
            }
            if (child instanceof Container nested) {
                JButton found = findButton(nested, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JComboBox<?> findCombo(Container root, String firstOption) {
        for (Component child : root.getComponents()) {
            if (child instanceof JComboBox<?> combo
                    && combo.getItemCount() > 0
                    && firstOption.equals(combo.getItemAt(0))) {
                return combo;
            }
            if (child instanceof Container nested) {
                JComboBox<?> found = findCombo(nested, firstOption);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JLabel findLabel(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel label && text.equals(label.getText())) {
                return label;
            }
            if (child instanceof Container nested) {
                JLabel found = findLabel(nested, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JTextArea findTextArea(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JTextArea textArea && text.equals(textArea.getText())) {
                return textArea;
            }
            if (child instanceof Container nested) {
                JTextArea found = findTextArea(nested, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static List<String> visibleRecipeNames(Container root, Set<String> names) {
        List<String> visible = new ArrayList<>();
        collectRecipeNames(root, names, visible);
        return visible;
    }

    private static void collectRecipeNames(Container root, Set<String> names, List<String> found) {
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel label && names.contains(label.getText())) {
                found.add(label.getText());
            }
            if (child instanceof Container nested) {
                collectRecipeNames(nested, names, found);
            }
        }
    }
}
