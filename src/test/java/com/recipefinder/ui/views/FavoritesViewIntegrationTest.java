package com.recipefinder.ui.views;

import com.recipefinder.entities.FavoriteCollection;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.frameworks_drivers.persistence.json.JsonFavoriteRepository;
import com.recipefinder.frameworks_drivers.session.InMemorySessionManager;
import com.recipefinder.interface_adapters.controllers.LoadFavoritesController;
import com.recipefinder.interface_adapters.controllers.RemoveFavoriteController;
import com.recipefinder.interface_adapters.presenters.LoadFavoritesPresenter;
import com.recipefinder.interface_adapters.presenters.RemoveFavoritePresenter;
import com.recipefinder.interface_adapters.viewmodels.FavoriteActionViewModel;
import com.recipefinder.interface_adapters.viewmodels.FavoritesViewModel;
import com.recipefinder.interfaces.RecipeGateway;
import com.recipefinder.usecases.favorites.loadfavorites.LoadFavoritesInteractor;
import com.recipefinder.usecases.favorites.removefavorite.RemoveFavoriteInteractor;
import com.recipefinder.ui.components.RecipeCardPanel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoritesViewIntegrationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void displaysSavedRecipeAndRemovesItThroughTheSwingCardAction() throws Exception {
        UserId userId = new UserId(UUID.randomUUID().toString());
        RecipeSummary recipe = new RecipeSummary(
                new RecipeKey("themealdb", "500"), "Chickpea stew", "Stew", "Moroccan", "");
        JsonFavoriteRepository repository = new JsonFavoriteRepository(
                temporaryDirectory.resolve("favorites.json"));
        repository.saveRecipeSummary(userId, recipe);

        InMemorySessionManager session = new InMemorySessionManager();
        session.startSession(userId);
        FavoritesViewModel favoritesViewModel = new FavoritesViewModel();
        FavoriteActionViewModel actionViewModel = new FavoriteActionViewModel();
        LoadFavoritesController loadController = new LoadFavoritesController(
                new LoadFavoritesInteractor(repository, new LoadFavoritesPresenter(favoritesViewModel)));
        RemoveFavoriteController removeController = new RemoveFavoriteController(
                new RemoveFavoriteInteractor(repository, new RemoveFavoritePresenter(actionViewModel)));
        AtomicInteger changedNotifications = new AtomicInteger();
        AtomicReference<FavoritesView> viewReference = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            FavoritesView view = new FavoritesView(
                    session,
                    loadController,
                    favoritesViewModel,
                    removeController,
                    actionViewModel,
                    new NoNetworkRecipeGateway(),
                    null);
            view.setOnFavoritesChanged(changedNotifications::incrementAndGet);
            viewReference.set(view);
        });

        FavoritesView view = viewReference.get();
        awaitOnEdt(() -> findComponent(view, RecipeCardPanel.class) != null);
        assertTrue(favoritesViewModel.isSuccess());
        assertEquals(Set.of(recipe.getKey()), favoritesViewModel.getRecipeKeys());
        assertNotNull(findButton(view, "♥ Saved"));

        SwingUtilities.invokeAndWait(() -> findButton(view, "♥ Saved").doClick());

        awaitOnEdt(() -> changedNotifications.get() == 1
                && findLabel(view, "You have no saved recipes yet. Save a recipe from Recipes to see it here.") != null);
        assertTrue(actionViewModel.isSuccess());
        assertTrue(actionViewModel.wasRemoved());
        assertTrue(repository.findByUserId(userId).orElseGet(
                () -> new FavoriteCollection(userId, Set.of())).recipeKeys().isEmpty());
    }

    private static void awaitOnEdt(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            AtomicReference<Boolean> satisfied = new AtomicReference<>(false);
            SwingUtilities.invokeAndWait(() -> satisfied.set(condition.getAsBoolean()));
            if (satisfied.get()) return;
            Thread.sleep(20);
        }
        throw new AssertionError("Swing view did not reach the expected state before timeout.");
    }

    private static <T extends Component> T findComponent(Container root, Class<T> type) {
        if (type.isInstance(root)) return type.cast(root);
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container nested) {
                T found = findComponent(nested, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JButton findButton(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton button && text.equals(button.getText())) return button;
            if (child instanceof Container nested) {
                JButton found = findButton(nested, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JLabel findLabel(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel label && text.equals(label.getText())) return label;
            if (child instanceof Container nested) {
                JLabel found = findLabel(nested, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static final class NoNetworkRecipeGateway implements RecipeGateway {
        @Override
        public List<RecipeSummary> searchRecipes(String query) {
            throw new AssertionError("The integration test should use the persisted recipe summary.");
        }

        @Override
        public Recipe getRecipeDetails(RecipeKey key) throws IOException {
            throw new AssertionError("The integration test should use the persisted recipe summary.");
        }
    }
}
