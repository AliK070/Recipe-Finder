package com.recipefinder.ui.weekly;

import com.recipefinder.entities.DinnerSlot;
import com.recipefinder.entities.MealPlan;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.entities.UserId;
import com.recipefinder.entities.WeekKey;
import com.recipefinder.frameworks_drivers.images.RecipeDisplayLoader;
import com.recipefinder.interface_adapters.UiDispatcher;
import com.recipefinder.interface_adapters.viewmodels.MealPlanViewModel;
import com.recipefinder.interfaces.MealPlanSession;
import com.recipefinder.interfaces.MealPlanSnapshot;
import com.recipefinder.interfaces.RecipeGateway;
import com.recipefinder.testutils.FakeMealPlanRepository;
import com.recipefinder.ui.views.WeeklyPlannerView;
import com.recipefinder.ui.views.WeeklyPlannerView.SavedRecipeOption;
import com.recipefinder.usecases.mealplan.common.MealPlanData;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Exercises weekly lifecycle and favorites using real Swing components. */
class WeeklyPlannerFeatureTest {

    private static final UserId USER =
            new UserId("user-a");

    private static final LocalDate MONDAY =
            LocalDate.of(2026, 11, 30);

    private static final RecipeKey SOUP =
            new RecipeKey("themealdb", "52795");

    private static final RecipeKey CURRY =
            new RecipeKey("themealdb", "52772");

    private static final RecipeKey RICE =
            new RecipeKey("themealdb", "52804");

    private FakeMealPlanRepository repository;
    private MealPlanViewModel viewModel;
    private WeeklyPlannerView view;
    private WeeklyPlannerFeature feature;

    private AtomicReference<UserId> currentUser;
    private Queue<Runnable> uiUpdates;

    private ControlledExecutor worker;
    private ControlledExecutor displayWorker;

    private List<RecipeKey> requestedRecipes;

    @BeforeEach
    void setUp() throws Exception {
        repository = new FakeMealPlanRepository();
        viewModel = new MealPlanViewModel();

        currentUser = new AtomicReference<>(USER);
        uiUpdates = new ConcurrentLinkedQueue<>();

        worker = new ControlledExecutor();
        displayWorker = new ControlledExecutor();

        requestedRecipes = new ArrayList<>();

        MealPlanSession session =
                () -> Optional.ofNullable(currentUser.get());

        UiDispatcher dispatcher =
                action -> uiUpdates.add(action);

        RecipeGateway gateway = new RecipeGateway() {
            @Override
            public List<RecipeSummary> searchRecipes(String query) {
                throw new UnsupportedOperationException(
                        "Search is not used here");
            }

            @Override
            public Recipe getRecipeDetails(RecipeKey key) {
                requestedRecipes.add(key);

                String title = key.equals(SOUP)
                        ? "Zesty soup"
                        : key.equals(CURRY)
                        ? "apple curry"
                        : "Mint rice";

                // A blank image URL prevents any network requests.
                return new Recipe(
                        key,
                        title,
                        "Instructions",
                        List.of(),
                        "",
                        "",
                        "");
            }
        };

        RecipeDisplayLoader loader =
                new RecipeDisplayLoader(
                        gateway,
                        dispatcher,
                        displayWorker);

        WeeklyPlannerCoordinator coordinator =
                new WeeklyPlannerCoordinator(
                        repository,
                        session,
                        viewModel,
                        dispatcher,
                        worker,
                        (user, key) -> true);

        onUiThread(() -> {
            view = new WeeklyPlannerView(
                    viewModel,
                    MONDAY,
                    coordinator::loadWeek,
                    coordinator::removeDinner,
                    coordinator::assignDinner);

            view.setRecipeDisplayLoader(loader);

            feature = new WeeklyPlannerFeature(
                    session,
                    viewModel,
                    coordinator,
                    view,
                    loader,
                    dispatcher,
                    worker,
                    displayWorker);
        });
    }

    @AfterEach
    void closeFeature() throws Exception {
        if (feature != null) {
            onUiThread(feature::close);
        }
    }

    @Test
    void openingLoadsTheSelectedWeekForTheSignedInUser()
            throws Exception {

        openFeature();

        assertEquals(
                USER.value(),
                viewModel.getState().userId());

        assertEquals(
                MONDAY,
                viewModel.getState().plan().weekStart());

        assertTrue(viewModel.getState().visibleDinners().isEmpty());
        assertTrue(viewModel.getState().canEdit());

        assertEquals(1, repository.getLoadCalls());
    }

    @Test
    void signedOutScreenDoesNotLoadPlansOrStartFavoritesRequests()
            throws Exception {

        currentUser.set(null);
        openFeature();

        assertEquals(
                WeeklyPlannerFeature.NO_FAVORITES_REQUEST,
                beginFavorites());

        assertNull(viewModel.getState().userId());
        assertNull(viewModel.getState().plan());

        assertEquals(0, repository.getLoadCalls());
        assertOptions();
    }

    @Test
    void favoritesAreDeduplicatedAndSortedByTitle()
            throws Exception {

        openFeature();
        long request = beginFavorites();

        feature.acceptSavedRecipeKeys(
                request,
                List.of(SOUP, CURRY, SOUP));

        finishWork();

        assertOptions("apple curry", "Zesty soup");
        assertEquals(2, requestedRecipes.size());

        onUiThread(() -> {
            SavedRecipeOption first =
                    (SavedRecipeOption) recipePicker().getItemAt(0);

            assertEquals(CURRY.getProvider(), first.provider());
            assertEquals(CURRY.getId(), first.id());
        });
    }

    @Test
    void anEmptyFavoritesResultRemovesPreviouslyDisplayedChoices()
            throws Exception {

        openFeature();
        showFavorites(SOUP);

        long request = beginFavorites();

        feature.acceptSavedRecipeKeys(
                request,
                List.of());

        finishWork();

        assertOptions();
        assertLabel("No saved recipes. Save a recipe first.");
    }

    @Test
    void favoritesFailureClearsChoicesButPreservesScheduledDinners()
            throws Exception {

        MealPlan plan = new MealPlan(new WeekKey(USER, MONDAY))
                .withDinner(
                        MONDAY,
                        new DinnerSlot(SOUP, 2));

        MealPlanSnapshot stored =
                new MealPlanSnapshot(plan, 1L);

        repository.seed(stored);

        openFeature();

        MealPlanData displayed =
                viewModel.getState().plan();

        showFavorites(SOUP);

        long request = beginFavorites();

        feature.showSavedRecipesError(
                request,
                "Could not load favorites.");

        finishWork();

        assertOptions();
        assertLabel("Could not load favorites.");

        assertSame(
                displayed,
                viewModel.getState().plan());

        assertSame(
                stored,
                repository.snapshot(plan.getWeekKey()));

        assertTrue(viewModel.getState().canEdit());

        onUiThread(() ->
                assertFalse(recipePicker().isEnabled()));
    }

    @Test
    void refreshRemovesOldChoicesAndPreservesASelectionThatStillExists()
            throws Exception {

        openFeature();
        showFavorites(SOUP, CURRY);

        // Sorted choices are curry, then soup. Select soup.
        onUiThread(() ->
                recipePicker().setSelectedIndex(1));

        // Curry was removed from favorites; rice was added.
        showFavorites(SOUP, RICE);

        assertOptions("Mint rice", "Zesty soup");

        onUiThread(() -> {
            SavedRecipeOption selected =
                    (SavedRecipeOption)
                            recipePicker().getSelectedItem();

            assertEquals(SOUP.getId(), selected.id());
        });
    }

    @Test
    void newerFavoritesRequestDiscardsAnOlderRequestsResult()
            throws Exception {

        openFeature();

        long older = beginFavorites();
        long newer = beginFavorites();

        feature.acceptSavedRecipeKeys(
                older,
                List.of(SOUP));

        feature.acceptSavedRecipeKeys(
                newer,
                List.of(CURRY));

        finishWork();

        assertOptions("apple curry");

        assertEquals(
                List.of(CURRY),
                requestedRecipes);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void onlyTheFirstResponseForAFavoritesRequestIsAccepted(
            boolean firstResponseIsError) throws Exception {

        openFeature();
        long request = beginFavorites();

        if (firstResponseIsError) {
            feature.showSavedRecipesError(
                    request,
                    "Favorites unavailable.");

            feature.acceptSavedRecipeKeys(
                    request,
                    List.of(SOUP));
        } else {
            feature.acceptSavedRecipeKeys(
                    request,
                    List.of(SOUP));

            feature.showSavedRecipesError(
                    request,
                    "Late error");
        }

        finishWork();

        if (firstResponseIsError) {
            assertOptions();
            assertLabel("Favorites unavailable.");
            assertTrue(requestedRecipes.isEmpty());
        } else {
            assertOptions("Zesty soup");
            assertLabel("1 saved recipes available.");
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aSessionNotificationInvalidatesAnAlreadyQueuedRecipeDisplayResult(
            boolean sameAccount) throws Exception {

        openFeature();
        long request = beginFavorites();

        feature.acceptSavedRecipeKeys(
                request,
                List.of(SOUP));

        dispatchOneUiUpdate();
        displayWorker.runNext();

        // The display result is now waiting to reach the UI.
        currentUser.set(
                sameAccount
                        ? USER
                        : new UserId("user-b"));

        onUiThread(feature::sessionChanged);

        finishWork();

        assertOptions();

        assertEquals(
                currentUser.get().value(),
                viewModel.getState().userId());

        assertTrue(viewModel.getState().canEdit());
    }

    @Test
    void closingInvalidatesPendingDisplayResultsAndStopsBothWorkers()
            throws Exception {

        openFeature();
        long request = beginFavorites();

        feature.acceptSavedRecipeKeys(
                request,
                List.of(SOUP));

        dispatchOneUiUpdate();
        displayWorker.runNext();

        onUiThread(feature::close);
        onUiThread(feature::close);

        finishWork();

        assertNull(viewModel.getState().userId());
        assertNull(viewModel.getState().plan());

        assertOptions();

        assertTrue(worker.isShutdown());
        assertTrue(displayWorker.isShutdown());

        assertEquals(1, worker.shutdownNowCalls);
        assertEquals(1, displayWorker.shutdownNowCalls);
    }

    @Test
    void aClosedFeatureDoesNotRestartOrAcceptNewFavoritesResults()
            throws Exception {

        openFeature();
        long request = beginFavorites();

        onUiThread(feature::close);

        int readsBefore = repository.getLoadCalls();

        onUiThread(feature::open);
        onUiThread(feature::sessionChanged);

        assertEquals(
                WeeklyPlannerFeature.NO_FAVORITES_REQUEST,
                beginFavorites());

        feature.acceptSavedRecipeKeys(
                request,
                List.of(SOUP));

        feature.showSavedRecipesError(
                request,
                "Late error");

        finishWork();

        assertEquals(
                readsBefore,
                repository.getLoadCalls());

        assertTrue(requestedRecipes.isEmpty());
        assertNull(viewModel.getState().userId());

        assertOptions();
    }

    @Test
    void lifecycleOperationsRequireSwingsEventDispatchThread() {
        assertFalse(SwingUtilities.isEventDispatchThread());

        assertThrows(
                IllegalStateException.class,
                feature::open);

        assertThrows(
                IllegalStateException.class,
                feature::sessionChanged);

        assertThrows(
                IllegalStateException.class,
                feature::beginSavedRecipesLoad);

        assertThrows(
                IllegalStateException.class,
                feature::close);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void recipeNavigationRejectsASessionThatChangedBeforeTheScreenWasNotified(
            boolean signedOut) throws Exception {

        MealPlan plan = new MealPlan(new WeekKey(USER, MONDAY))
                .withDinner(
                        MONDAY,
                        new DinnerSlot(SOUP, 2));

        repository.seed(new MealPlanSnapshot(plan, 1L));

        List<RecipeKey> opened = new ArrayList<>();

        onUiThread(() ->
                feature.setOnRecipeRequested(opened::add));

        openFeature();

        onUiThread(() -> {
            JButton openButton = componentsIn(view).stream()
                    .filter(component ->
                            component instanceof JButton button
                                    && "View recipe".equals(button.getText())
                                    && button.isEnabled())
                    .map(component -> (JButton) component)
                    .findFirst()
                    .orElseThrow();

            openButton.doClick(0);

            assertEquals(List.of(SOUP), opened);

            // The live session changes before the view is notified.
            currentUser.set(
                    signedOut
                            ? null
                            : new UserId("user-b"));

            openButton.doClick(0);

            // The second click must not navigate.
            assertEquals(List.of(SOUP), opened);
        });
    }

    private void openFeature() throws Exception {
        onUiThread(feature::open);
        finishWork();
    }

    private long beginFavorites() throws Exception {
        AtomicLong request = new AtomicLong();

        onUiThread(() ->
                request.set(feature.beginSavedRecipesLoad()));

        return request.get();
    }

    private void showFavorites(RecipeKey... keys)
            throws Exception {

        long request = beginFavorites();

        assertTrue(
                request != WeeklyPlannerFeature.NO_FAVORITES_REQUEST);

        feature.acceptSavedRecipeKeys(
                request,
                List.of(keys));

        finishWork();
    }

    private void dispatchOneUiUpdate() throws Exception {
        Runnable action = uiUpdates.poll();

        assertTrue(
                action != null,
                "Expected a queued UI update");

        onUiThread(action);
    }

    /**
     * Executes queued UI and worker tasks in a controlled order.
     * No sleeps or live network requests are needed.
     */
    private void finishWork() throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            boolean progressed = false;

            Runnable update = uiUpdates.poll();

            if (update != null) {
                onUiThread(update);
                progressed = true;
            }

            if (!worker.tasks.isEmpty()) {
                worker.runNext();
                progressed = true;
            }

            if (!displayWorker.tasks.isEmpty()) {
                displayWorker.runNext();
                progressed = true;
            }

            if (!progressed) {
                return;
            }
        }

        fail("Weekly work did not settle");
    }

    private void assertOptions(String... expectedTitles)
            throws Exception {

        onUiThread(() -> {
            JComboBox<?> picker = recipePicker();
            List<String> titles = new ArrayList<>();

            for (int index = 0;
                 index < picker.getItemCount();
                 index++) {

                SavedRecipeOption option =
                        (SavedRecipeOption) picker.getItemAt(index);

                titles.add(option.title());
            }

            assertEquals(
                    List.of(expectedTitles),
                    titles);
        });
    }

    private JComboBox<?> recipePicker() {
        for (Component component : componentsIn(view)) {
            if (component instanceof JComboBox<?> picker) {
                return picker;
            }
        }

        throw new AssertionError(
                "Saved-recipe dropdown was not found");
    }

    private void assertLabel(String expected)
            throws Exception {

        onUiThread(() ->
                assertTrue(
                        componentsIn(view).stream()
                                .anyMatch(component ->
                                        component instanceof JLabel label
                                                && expected.equals(
                                                label.getText())),
                        "Expected visible label: " + expected));
    }

    private static List<Component> componentsIn(
            Container container) {

        List<Component> result = new ArrayList<>();

        for (Component child : container.getComponents()) {
            result.add(child);

            if (child instanceof Container nested) {
                result.addAll(componentsIn(nested));
            }
        }

        return result;
    }

    private static void onUiThread(Runnable action)
            throws Exception {

        SwingUtilities.invokeAndWait(action);
    }

    /** Runs queued tasks only when requested by a test. */
    private static final class ControlledExecutor
            extends AbstractExecutorService {

        private final Queue<Runnable> tasks =
                new ConcurrentLinkedQueue<>();

        private boolean shutdown;
        private int shutdownNowCalls;

        @Override
        public void execute(Runnable action) {
            if (shutdown) {
                throw new RejectedExecutionException(
                        "Test worker is closed");
            }

            tasks.add(action);
        }

        private void runNext() {
            assertFalse(SwingUtilities.isEventDispatchThread());

            tasks.remove().run();
        }

        @Override
        public void shutdown() {
            shutdown = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            shutdownNowCalls++;
            shutdown = true;

            List<Runnable> cancelled =
                    new ArrayList<>(tasks);

            tasks.clear();

            return cancelled;
        }

        @Override
        public boolean isShutdown() {
            return shutdown;
        }

        @Override
        public boolean isTerminated() {
            return shutdown && tasks.isEmpty();
        }

        @Override
        public boolean awaitTermination(
                long timeout,
                TimeUnit unit) {

            return isTerminated();
        }
    }
}