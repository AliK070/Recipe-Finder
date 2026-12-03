package com.recipefinder.interface_adapters.presenters;

import com.recipefinder.interface_adapters.UiDispatcher;
import com.recipefinder.interface_adapters.viewmodels.MealPlanState;
import com.recipefinder.interface_adapters.viewmodels.MealPlanViewModel;
import com.recipefinder.usecases.mealplan.common.MealPlanData;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure.Code;
import com.recipefinder.usecases.mealplan.common.PlannedDinnerData;
import com.recipefinder.usecases.mealplan.loadmealplan.LoadMealPlanOutputData;
import com.recipefinder.usecases.mealplan.removedinner.RemoveDinnerOutputData;
import com.recipefinder.usecases.mealplan.setdinner.SetDinnerOutputData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies dispatched updates and request identity for weekly presenters. */
class MealPlanPresentersTest {

    private static final String USER = "user-a";
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    private MealPlanViewModel viewModel;
    private Queue<Runnable> pendingUpdates;
    private UiDispatcher dispatcher;

    private enum PresenterKind {
        LOAD,
        SET,
        REMOVE
    }

    @BeforeEach
    void setUp() throws Exception {
        viewModel = new MealPlanViewModel();
        pendingUpdates = new ArrayDeque<>();

        // Hold updates until the test explicitly dispatches them.
        dispatcher = action -> pendingUpdates.add(action);

        onUiThread(() -> viewModel.bindUser(USER));
    }

    @Test
    void loadPresenterWaitsForUiDispatchBeforeDisplayingThePlan()
            throws Exception {

        long request = beginLoad();
        MealPlanData plan = savedPlan();
        MealPlanState loading = viewModel.getState();

        LoadMealPlanPresenter presenter = new LoadMealPlanPresenter(
                viewModel,
                dispatcher,
                request);

        presenter.prepareSuccessView(new LoadMealPlanOutputData(plan));

        assertSame(loading, viewModel.getState());

        dispatchPendingUpdate();

        assertSame(plan, viewModel.getState().plan());
        assertEquals("Week loaded.", viewModel.getState().message());
        assertTrue(viewModel.getState().canEdit());
    }

    @ParameterizedTest
    @EnumSource(PresenterKind.class)
    void everyPresenterDispatchesFailureWithoutDiscardingTheLoadedPlan(
            PresenterKind kind) throws Exception {

        loadSavedPlan();
        MealPlanData saved = viewModel.getState().plan();

        long request = kind == PresenterKind.LOAD
                ? beginLoad()
                : beginChange();

        MealPlanState busyState = viewModel.getState();

        MealPlanFailure failure = new MealPlanFailure(
                Code.STORAGE_ERROR,
                "Storage is unavailable.");

        switch (kind) {
            case LOAD -> new LoadMealPlanPresenter(
                    viewModel, dispatcher, request)
                    .prepareFailView(failure);

            case SET -> new SetDinnerPresenter(
                    viewModel, dispatcher, request)
                    .prepareFailView(failure);

            case REMOVE -> new RemoveDinnerPresenter(
                    viewModel, dispatcher, request)
                    .prepareFailView(failure);
        }

        assertSame(busyState, viewModel.getState());

        dispatchPendingUpdate();

        assertSame(saved, viewModel.getState().plan());

        assertEquals(
                saved.dinners(),
                viewModel.getState().visibleDinners());

        assertSame(failure, viewModel.getState().failure());

        assertEquals(
                failure.message(),
                viewModel.getState().message());

        assertFalse(viewModel.getState().busy());
    }

    @ParameterizedTest
    @EnumSource(PresenterKind.class)
    void queuedResultsCannotRepopulateThePreviousAccountsScreen(
            PresenterKind kind) throws Exception {

        loadSavedPlan();

        long request = kind == PresenterKind.LOAD
                ? beginLoad()
                : beginChange();

        MealPlanData oldAccountPlan = savedPlan();

        switch (kind) {
            case LOAD -> new LoadMealPlanPresenter(
                    viewModel, dispatcher, request)
                    .prepareSuccessView(
                            new LoadMealPlanOutputData(oldAccountPlan));

            case SET -> new SetDinnerPresenter(
                    viewModel, dispatcher, request)
                    .prepareSuccessView(new SetDinnerOutputData(
                            MONDAY, true, oldAccountPlan));

            case REMOVE -> new RemoveDinnerPresenter(
                    viewModel, dispatcher, request)
                    .prepareSuccessView(new RemoveDinnerOutputData(
                            MONDAY, true, oldAccountPlan));
        }

        // The account changes before the queued result reaches the screen.
        onUiThread(() -> viewModel.bindUser("user-b"));
        MealPlanState newAccount = viewModel.getState();

        dispatchPendingUpdate();

        assertSame(newAccount, viewModel.getState());
        assertEquals("user-b", viewModel.getState().userId());
        assertNull(viewModel.getState().plan());
    }

    @ParameterizedTest
    @EnumSource(PresenterKind.class)
    void queuedOldSessionFailuresCannotSignOutTheNewAccount(
            PresenterKind kind) throws Exception {

        loadSavedPlan();

        long request = kind == PresenterKind.LOAD
                ? beginLoad()
                : beginChange();

        MealPlanFailure failure = new MealPlanFailure(
                Code.NOT_SIGNED_IN,
                "The previous session ended.");

        switch (kind) {
            case LOAD -> new LoadMealPlanPresenter(
                    viewModel, dispatcher, request)
                    .prepareFailView(failure);

            case SET -> new SetDinnerPresenter(
                    viewModel, dispatcher, request)
                    .prepareFailView(failure);

            case REMOVE -> new RemoveDinnerPresenter(
                    viewModel, dispatcher, request)
                    .prepareFailView(failure);
        }

        onUiThread(() -> viewModel.bindUser("user-b"));
        MealPlanState newAccount = viewModel.getState();

        dispatchPendingUpdate();

        assertSame(newAccount, viewModel.getState());
        assertEquals("user-b", viewModel.getState().userId());
        assertNull(viewModel.getState().failure());
    }

    @ParameterizedTest
    @EnumSource(
            value = PresenterKind.class,
            names = {"SET", "REMOVE"})
    void conflictFromEitherChangePresenterPreservesDinnersAndRequiresReload(
            PresenterKind kind) throws Exception {

        loadSavedPlan();
        MealPlanData saved = viewModel.getState().plan();
        long request = beginChange();

        MealPlanFailure failure = new MealPlanFailure(
                Code.CONFLICT,
                "Reload the week before editing.");

        if (kind == PresenterKind.SET) {
            new SetDinnerPresenter(viewModel, dispatcher, request)
                    .prepareFailView(failure);
        } else {
            new RemoveDinnerPresenter(viewModel, dispatcher, request)
                    .prepareFailView(failure);
        }

        dispatchPendingUpdate();

        assertSame(saved, viewModel.getState().plan());
        assertTrue(viewModel.getState().reloadRequired());
        assertFalse(viewModel.getState().canEdit());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void setPresenterDisplaysTheReturnedPlanForAssignmentOrReplacement(
            boolean replaced) throws Exception {

        loadSavedPlan();
        long request = beginChange();

        List<PlannedDinnerData> dinners = new ArrayList<>(
                savedPlan().dinners());

        LocalDate date = replaced
                ? MONDAY
                : MONDAY.plusDays(2);

        if (replaced) {
            dinners.remove(0);
        }

        dinners.add(new PlannedDinnerData(
                date,
                "themealdb",
                "52804",
                3));

        MealPlanData updated = new MealPlanData(
                USER,
                MONDAY,
                4L,
                dinners);

        MealPlanState saving = viewModel.getState();

        SetDinnerPresenter presenter = new SetDinnerPresenter(
                viewModel,
                dispatcher,
                request);

        presenter.prepareSuccessView(new SetDinnerOutputData(
                date,
                replaced,
                updated));

        assertSame(saving, viewModel.getState());

        dispatchPendingUpdate();

        assertSame(updated, viewModel.getState().plan());

        assertEquals(
                replaced ? "Dinner replaced." : "Dinner assigned.",
                viewModel.getState().message());

        assertTrue(viewModel.getState().canEdit());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void removePresenterDisplaysTheReturnedPlanAndReportsWhetherDinnerExisted(
            boolean removed) throws Exception {

        loadSavedPlan();
        long request = beginChange();

        MealPlanData updated = removed
                ? new MealPlanData(
                USER,
                MONDAY,
                4L,
                List.of(savedPlan().dinners().get(1)))
                : savedPlan();

        LocalDate date = removed
                ? MONDAY
                : MONDAY.plusDays(2);

        MealPlanState saving = viewModel.getState();

        RemoveDinnerPresenter presenter = new RemoveDinnerPresenter(
                viewModel,
                dispatcher,
                request);

        presenter.prepareSuccessView(new RemoveDinnerOutputData(
                date,
                removed,
                updated));

        assertSame(saving, viewModel.getState());

        dispatchPendingUpdate();

        assertSame(updated, viewModel.getState().plan());

        assertEquals(
                updated.dinners(),
                viewModel.getState().visibleDinners());

        assertEquals(
                removed
                        ? "Dinner removed."
                        : "That day is already empty.",
                viewModel.getState().message());

        assertTrue(viewModel.getState().canEdit());
    }

    private long beginLoad() throws Exception {
        AtomicLong request = new AtomicLong();

        onUiThread(() -> request.set(
                viewModel.beginLoad(MONDAY)));

        assertTrue(request.get() > 0L);
        return request.get();
    }

    private long beginChange() throws Exception {
        AtomicLong request = new AtomicLong();

        onUiThread(() -> request.set(
                viewModel.beginChange()));

        assertTrue(request.get() > 0L);
        return request.get();
    }

    private void loadSavedPlan() throws Exception {
        long request = beginLoad();

        onUiThread(() -> viewModel.acceptPlan(
                request,
                savedPlan(),
                "Week loaded."));
    }

    private void dispatchPendingUpdate() throws Exception {
        assertEquals(1, pendingUpdates.size());

        onUiThread(() -> pendingUpdates.remove().run());

        assertTrue(pendingUpdates.isEmpty());
    }

    private static MealPlanData savedPlan() {
        return new MealPlanData(
                USER,
                MONDAY,
                3L,
                List.of(
                        new PlannedDinnerData(
                                MONDAY,
                                "themealdb",
                                "52795",
                                2),
                        new PlannedDinnerData(
                                MONDAY.plusDays(1),
                                "themealdb",
                                "52772",
                                4)));
    }

    private static void onUiThread(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }
}