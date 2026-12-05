package com.recipefinder.ui.weekly;

import com.recipefinder.entities.DinnerSlot;
import com.recipefinder.entities.MealPlan;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.entities.WeekKey;
import com.recipefinder.interface_adapters.UiDispatcher;
import com.recipefinder.interface_adapters.controllers.DinnerAssignmentRequest;
import com.recipefinder.interface_adapters.viewmodels.MealPlanState;
import com.recipefinder.interface_adapters.viewmodels.MealPlanViewModel;
import com.recipefinder.interfaces.MealPlanSession;
import com.recipefinder.interfaces.MealPlanSnapshot;
import com.recipefinder.interfaces.SavedRecipeLookup;
import com.recipefinder.testutils.FakeMealPlanRepository;
import com.recipefinder.usecases.mealplan.common.MealPlanData;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure.Code;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests weekly coordination without opening a window or using sleeps. */
class WeeklyPlannerCoordinatorTest {

    private static final UserId USER = new UserId("user-a");

    private static final LocalDate MONDAY =
            LocalDate.of(2026, 11, 30);

    private static final LocalDate TUESDAY =
            MONDAY.plusDays(1);

    private static final LocalDate WEDNESDAY =
            MONDAY.plusDays(2);

    private static final WeekKey KEY =
            new WeekKey(USER, MONDAY);

    private static final DinnerSlot FIRST =
            new DinnerSlot(
                    new RecipeKey("themealdb", "52795"),
                    2);

    private static final DinnerSlot SECOND =
            new DinnerSlot(
                    new RecipeKey("themealdb", "52772"),
                    4);

    private static final DinnerSlot NEW_DINNER =
            new DinnerSlot(
                    new RecipeKey("themealdb", "52804"),
                    5);

    private FakeMealPlanRepository repository;
    private MealPlanSnapshot original;
    private MealPlanViewModel viewModel;
    private WeeklyPlannerCoordinator coordinator;

    private Queue<Runnable> uiUpdates;
    private QueuedExecutor worker;

    private AtomicReference<UserId> currentUser;
    private AtomicBoolean recipeIsSaved;
    private AtomicBoolean sessionThrows;

    private AtomicReference<UserId> lookupUser;
    private AtomicReference<RecipeKey> lookupRecipe;

    @BeforeEach
    void setUp() throws Exception {
        repository = new FakeMealPlanRepository();

        MealPlan plan = new MealPlan(KEY)
                .withDinner(MONDAY, FIRST)
                .withDinner(TUESDAY, SECOND);

        original = new MealPlanSnapshot(plan, 3L);
        repository.seed(original);

        viewModel = new MealPlanViewModel();
        uiUpdates = new ConcurrentLinkedQueue<>();
        worker = new QueuedExecutor();

        currentUser = new AtomicReference<>(USER);
        recipeIsSaved = new AtomicBoolean(true);
        sessionThrows = new AtomicBoolean(false);

        lookupUser = new AtomicReference<>();
        lookupRecipe = new AtomicReference<>();

        MealPlanSession session = () -> {
            if (sessionThrows.get()) {
                throw new IllegalStateException(
                        "Simulated session failure");
            }

            return Optional.ofNullable(currentUser.get());
        };

        SavedRecipeLookup savedRecipes = (user, recipe) -> {
            lookupUser.set(user);
            lookupRecipe.set(recipe);

            return recipeIsSaved.get();
        };

        UiDispatcher dispatcher =
                action -> uiUpdates.add(action);

        coordinator = new WeeklyPlannerCoordinator(
                repository,
                session,
                viewModel,
                dispatcher,
                worker,
                savedRecipes);

        onUiThread(() -> viewModel.bindUser(USER.value()));
    }

    @Test
    void loadingQueuesStorageWorkAndAppliesItsResultThroughUiDispatch()
            throws Exception {

        coordinator.loadWeek(MONDAY);

        assertFalse(viewModel.getState().busy());
        assertEquals(0, worker.tasks.size());

        dispatchOneUiUpdate();

        assertTrue(viewModel.getState().busy());
        assertEquals(0, repository.getLoadCalls());
        assertEquals(1, worker.tasks.size());

        worker.runNext();

        assertEquals(1, repository.getLoadCalls());
        assertTrue(viewModel.getState().busy());
        assertNull(viewModel.getState().plan());

        dispatchOneUiUpdate();

        assertEquals(
                MealPlanData.from(original),
                viewModel.getState().plan());

        assertTrue(viewModel.getState().canEdit());
        assertQueuesEmpty();
    }

    @Test
    void assigningASavedRecipePreservesOtherDatesAndUsesTheCurrentAccount()
            throws Exception {

        loadSavedWeek();
        MealPlanData displayed = viewModel.getState().plan();

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        dispatchOneUiUpdate();

        assertSame(original, repository.snapshot(KEY));

        worker.runNext();

        // Saving has completed, but its UI update is still queued.
        assertSame(displayed, viewModel.getState().plan());
        assertTrue(viewModel.getState().busy());

        dispatchOneUiUpdate();

        MealPlanSnapshot stored = repository.snapshot(KEY);

        assertEquals(4L, stored.revision());

        assertEquals(
                FIRST,
                stored.plan().getDinner(MONDAY).orElseThrow());

        assertEquals(
                SECOND,
                stored.plan().getDinner(TUESDAY).orElseThrow());

        assertEquals(
                NEW_DINNER,
                stored.plan().getDinner(WEDNESDAY).orElseThrow());

        assertEquals(USER, lookupUser.get());
        assertEquals(NEW_DINNER.recipeKey(), lookupRecipe.get());

        assertEquals(
                MealPlanData.from(stored),
                viewModel.getState().plan());

        assertTrue(viewModel.getState().canEdit());
        assertQueuesEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void occupiedDinnerIsReplacedOnlyWhenConfirmationIsProvided(
            boolean confirmed) throws Exception {

        loadSavedWeek();

        coordinator.assignDinner(
                assignment(MONDAY, confirmed));

        completeRequest();

        if (confirmed) {
            MealPlanSnapshot stored = repository.snapshot(KEY);

            assertEquals(
                    NEW_DINNER,
                    stored.plan().getDinner(MONDAY).orElseThrow());

            assertEquals(
                    SECOND,
                    stored.plan().getDinner(TUESDAY).orElseThrow());

            assertEquals(4L, stored.revision());

            assertEquals(
                    "Dinner replaced.",
                    viewModel.getState().message());
        } else {
            assertSame(original, repository.snapshot(KEY));
            assertEquals(0, repository.getSaveCalls());
            assertFailure(Code.REPLACEMENT_REQUIRED);
        }

        assertTrue(viewModel.getState().canEdit());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void removalPreservesOtherDatesAndDoesNotWriteForAnEmptyDate(
            boolean occupied) throws Exception {

        loadSavedWeek();

        coordinator.removeDinner(
                occupied ? MONDAY : WEDNESDAY);

        completeRequest();

        MealPlanSnapshot stored = repository.snapshot(KEY);

        assertEquals(
                SECOND,
                stored.plan().getDinner(TUESDAY).orElseThrow());

        if (occupied) {
            assertTrue(stored.plan().getDinner(MONDAY).isEmpty());
            assertEquals(4L, stored.revision());
            assertEquals(1, repository.getSaveCalls());
        } else {
            assertSame(original, stored);
            assertEquals(0, repository.getSaveCalls());
        }

        assertEquals(
                MealPlanData.from(stored),
                viewModel.getState().plan());

        assertTrue(viewModel.getState().canEdit());
    }

    @Test
    void failedSavePreservesBothStoredAndDisplayedAssignments()
            throws Exception {

        loadSavedWeek();
        MealPlanData displayed = viewModel.getState().plan();

        repository.failSaves();

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        completeRequest();

        assertSame(original, repository.snapshot(KEY));
        assertSame(displayed, viewModel.getState().plan());

        assertFailure(Code.STORAGE_ERROR);
        assertTrue(viewModel.getState().canEdit());
    }

    @Test
    void unsavedRecipeCannotBeAssignedThroughTheCoordinator()
            throws Exception {

        loadSavedWeek();
        recipeIsSaved.set(false);

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        completeRequest();

        assertSame(original, repository.snapshot(KEY));
        assertEquals(0, repository.getSaveCalls());

        assertFailure(Code.RECIPE_NOT_SAVED);
    }

    @Test
    void saveConflictPreservesAssignmentsAndRequiresReload()
            throws Exception {

        loadSavedWeek();
        MealPlanData displayed = viewModel.getState().plan();

        repository.conflictOnSave();

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        completeRequest();

        assertSame(original, repository.snapshot(KEY));
        assertSame(displayed, viewModel.getState().plan());

        assertFailure(Code.CONFLICT);
        assertTrue(viewModel.getState().reloadRequired());
        assertFalse(viewModel.getState().canEdit());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void assignmentFromAnotherAccountOrWeekIsDiscardedBeforeStorageWork(
            boolean wrongUser) throws Exception {

        loadSavedWeek();

        MealPlanState before = viewModel.getState();
        int readsBefore = repository.getLoadCalls();

        LocalDate requestWeek = wrongUser
                ? MONDAY
                : MONDAY.plusWeeks(1);

        DinnerAssignmentRequest outdated =
                new DinnerAssignmentRequest(
                        wrongUser ? "user-b" : USER.value(),
                        requestWeek,
                        requestWeek.plusDays(2),
                        "themealdb",
                        "52804",
                        5,
                        3L,
                        false);

        coordinator.assignDinner(outdated);
        dispatchOneUiUpdate();

        assertSame(before, viewModel.getState());

        assertEquals(
                readsBefore,
                repository.getLoadCalls());

        assertEquals(0, repository.getSaveCalls());
        assertQueuesEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void signingOutOrChangingAccountsCancelsAnObsoleteQueuedChange(
            boolean signOut) throws Exception {

        loadSavedWeek();

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        dispatchOneUiUpdate();

        int readsBefore = repository.getLoadCalls();

        UserId nextUser = signOut
                ? null
                : new UserId("user-b");

        currentUser.set(nextUser);

        onUiThread(() -> viewModel.bindUser(
                nextUser == null ? null : nextUser.value()));

        MealPlanState changedAccount = viewModel.getState();

        // The old request has not started its storage work yet.
        worker.runNext();

        assertSame(changedAccount, viewModel.getState());
        assertSame(original, repository.snapshot(KEY));

        assertEquals(
                readsBefore,
                repository.getLoadCalls());

        assertEquals(0, repository.getSaveCalls());
        assertNull(lookupUser.get());

        assertQueuesEmpty();
    }

    @Test
    void liveSessionMismatchCannotWriteToEitherAccountsPlan()
            throws Exception {

        loadSavedWeek();

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        dispatchOneUiUpdate();

        int readsBefore = repository.getLoadCalls();

        // The session changes before the screen receives that notification.
        currentUser.set(new UserId("user-b"));

        worker.runNext();
        dispatchOneUiUpdate();

        assertSame(original, repository.snapshot(KEY));

        assertEquals(
                readsBefore,
                repository.getLoadCalls());

        assertEquals(0, repository.getSaveCalls());

        assertFailure(Code.NOT_SIGNED_IN);
        assertNull(viewModel.getState().userId());
        assertNull(viewModel.getState().plan());
    }

    @Test
    void completedOldAccountLoadCannotPopulateTheNewAccountsScreen()
            throws Exception {

        coordinator.loadWeek(MONDAY);

        dispatchOneUiUpdate();
        worker.runNext();

        // Loading finished, but its result has not reached the UI.
        currentUser.set(new UserId("user-b"));

        onUiThread(() -> viewModel.bindUser("user-b"));

        MealPlanState newAccount = viewModel.getState();

        dispatchOneUiUpdate();

        assertSame(newAccount, viewModel.getState());
        assertEquals("user-b", viewModel.getState().userId());
        assertNull(viewModel.getState().plan());

        assertQueuesEmpty();
    }

    @Test
    void aSecondLoadIsNotStartedWhileTheFirstRequestIsBusy()
            throws Exception {

        coordinator.loadWeek(MONDAY);
        coordinator.loadWeek(MONDAY.plusWeeks(1));

        dispatchOneUiUpdate();
        dispatchOneUiUpdate();

        assertEquals(1, worker.tasks.size());
        assertEquals(MONDAY, viewModel.getState().weekStart());

        worker.runNext();
        dispatchOneUiUpdate();

        assertEquals(1, repository.getLoadCalls());

        assertEquals(
                MONDAY,
                viewModel.getState().plan().weekStart());

        assertQueuesEmpty();
    }

    @Test
    void rejectedWorkerReportsFailureWithoutLeavingTheScreenBusy()
            throws Exception {

        loadSavedWeek();
        MealPlanData displayed = viewModel.getState().plan();

        worker.reject = true;

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        dispatchOneUiUpdate();
        dispatchOneUiUpdate();

        assertFailure(Code.STORAGE_ERROR);

        assertSame(displayed, viewModel.getState().plan());
        assertSame(original, repository.snapshot(KEY));
        assertEquals(0, repository.getSaveCalls());

        assertTrue(viewModel.getState().canEdit());
        assertQueuesEmpty();
    }

    @Test
    void unexpectedWorkerExceptionBecomesARecoverableDisplayFailure()
            throws Exception {

        loadSavedWeek();
        MealPlanData displayed = viewModel.getState().plan();

        sessionThrows.set(true);

        coordinator.assignDinner(
                assignment(WEDNESDAY, false));

        completeRequest();

        assertFailure(Code.STORAGE_ERROR);

        assertSame(displayed, viewModel.getState().plan());
        assertSame(original, repository.snapshot(KEY));
        assertEquals(0, repository.getSaveCalls());

        assertTrue(viewModel.getState().canEdit());
    }

    private DinnerAssignmentRequest assignment(
            LocalDate date,
            boolean confirmed) {

        return new DinnerAssignmentRequest(
                USER.value(),
                MONDAY,
                date,
                NEW_DINNER.recipeKey().getProvider(),
                NEW_DINNER.recipeKey().getId(),
                NEW_DINNER.numServings(),
                3L,
                confirmed);
    }

    private void loadSavedWeek() throws Exception {
        coordinator.loadWeek(MONDAY);
        completeRequest();

        assertTrue(viewModel.getState().canEdit());
    }

    private void completeRequest() throws Exception {
        dispatchOneUiUpdate();
        worker.runNext();
        dispatchOneUiUpdate();

        assertQueuesEmpty();
    }

    private void dispatchOneUiUpdate() throws Exception {
        Runnable update = uiUpdates.poll();

        assertTrue(
                update != null,
                "Expected a queued UI update");

        onUiThread(update);
    }

    private void assertFailure(Code code) {
        assertTrue(viewModel.getState().failure() != null);

        assertEquals(
                code,
                viewModel.getState().failure().code());

        assertFalse(viewModel.getState().busy());
    }

    private void assertQueuesEmpty() {
        assertTrue(
                uiUpdates.isEmpty(),
                "Unexpected remaining UI work");

        assertTrue(
                worker.tasks.isEmpty(),
                "Unexpected remaining worker task");
    }

    private static void onUiThread(Runnable action)
            throws Exception {

        SwingUtilities.invokeAndWait(action);
    }

    /** Holds worker tasks until a test explicitly runs them. */
    private static final class QueuedExecutor implements Executor {

        private final Queue<Runnable> tasks =
                new ConcurrentLinkedQueue<>();

        private boolean reject;

        @Override
        public void execute(Runnable action) {
            if (reject) {
                throw new RejectedExecutionException(
                        "Simulated worker shutdown");
            }

            tasks.add(action);
        }

        private void runNext() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            assertEquals(1, tasks.size());

            tasks.remove().run();
        }
    }
}