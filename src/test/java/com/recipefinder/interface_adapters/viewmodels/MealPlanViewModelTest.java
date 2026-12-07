package com.recipefinder.interface_adapters.viewmodels;

import com.recipefinder.usecases.mealplan.common.MealPlanData;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure.Code;
import com.recipefinder.usecases.mealplan.common.PlannedDinnerData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.SwingUtilities;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies weekly display state without opening a window. */
class MealPlanViewModelTest {

    private static final String USER = "user-a";
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    private MealPlanViewModel viewModel;

    @BeforeEach
    void setUp() {
        viewModel = new MealPlanViewModel();
    }

    @Test
    void startsSignedOutWithNoEditablePlan() {
        MealPlanState state = viewModel.getState();

        assertNull(state.userId());
        assertNull(state.plan());
        assertFalse(state.busy());
        assertTrue(state.reloadRequired());
        assertFalse(state.canEdit());
        assertTrue(state.visibleDinners().isEmpty());
    }

    @Test
    void cannotLoadWithoutAnAccount() throws Exception {
        onUiThread(() -> {
            assertEquals(
                    MealPlanViewModel.NO_REQUEST,
                    viewModel.beginLoad(MONDAY));

            assertEquals(
                    Code.NOT_SIGNED_IN,
                    viewModel.getState().failure().code());

            assertFalse(viewModel.getState().busy());
            assertFalse(viewModel.getState().canEdit());
        });
    }

    @Test
    void successfulLoadDisplaysThePlanAndEnablesEditing() throws Exception {
        onUiThread(() -> {
            viewModel.bindUser(USER);
            long request = viewModel.beginLoad(MONDAY);

            assertTrue(viewModel.getState().busy());
            assertFalse(viewModel.getState().canEdit());

            MealPlanData plan = savedPlan();
            viewModel.acceptPlan(request, plan, "Week loaded.");

            MealPlanState state = viewModel.getState();

            assertSame(plan, state.plan());
            assertEquals(plan.dinners(), state.visibleDinners());
            assertFalse(state.busy());
            assertFalse(state.reloadRequired());
            assertTrue(state.canEdit());
            assertFalse(viewModel.isCurrentRequest(request));
        });
    }

    @Test
    void preventsOverlappingRequestsWithoutInvalidatingTheCurrentOne()
            throws Exception {

        onUiThread(() -> {
            loadSavedPlan();
            long request = viewModel.beginChange();
            MealPlanState saving = viewModel.getState();

            assertTrue(saving.busy());
            assertFalse(saving.canEdit());

            assertEquals(
                    MealPlanViewModel.NO_REQUEST,
                    viewModel.beginChange());

            assertEquals(
                    MealPlanViewModel.NO_REQUEST,
                    viewModel.beginLoad(MONDAY.plusWeeks(1)));

            viewModel.clearFeedback();

            assertSame(saving, viewModel.getState());
            assertTrue(viewModel.isCurrentRequest(request));
        });
    }

    @Test
    void failedSavePreservesTheDisplayedPlanAndItsRevision()
            throws Exception {

        onUiThread(() -> {
            loadSavedPlan();
            MealPlanData saved = viewModel.getState().plan();
            long request = viewModel.beginChange();

            MealPlanFailure failure = new MealPlanFailure(
                    Code.STORAGE_ERROR,
                    "Could not save the week.");

            viewModel.acceptFailure(request, failure);

            MealPlanState state = viewModel.getState();

            assertSame(saved, state.plan());
            assertEquals(3L, state.plan().revision());
            assertEquals(saved.dinners(), state.visibleDinners());
            assertSame(failure, state.failure());
            assertEquals(failure.message(), state.message());
            assertFalse(state.busy());
            assertTrue(state.canEdit());
        });
    }

    @Test
    void conflictPreservesDinnersButRequiresReloadBeforeAnotherEdit()
            throws Exception {

        onUiThread(() -> {
            loadSavedPlan();
            MealPlanData saved = viewModel.getState().plan();
            long request = viewModel.beginChange();

            viewModel.acceptFailure(request, new MealPlanFailure(
                    Code.CONFLICT,
                    "The week changed. Reload it."));

            assertSame(saved, viewModel.getState().plan());
            assertTrue(viewModel.getState().reloadRequired());
            assertFalse(viewModel.getState().canEdit());

            assertEquals(
                    MealPlanViewModel.NO_REQUEST,
                    viewModel.beginChange());

            long reload = viewModel.beginLoad(MONDAY);

            MealPlanData refreshed = new MealPlanData(
                    USER,
                    MONDAY,
                    4L,
                    saved.dinners());

            viewModel.acceptPlan(reload, refreshed, "Week loaded.");

            assertEquals(4L, viewModel.getState().plan().revision());
            assertTrue(viewModel.getState().canEdit());
        });
    }

    @Test
    void loadingAnotherWeekNeverShowsOldDinnersUnderTheNewDates()
            throws Exception {

        onUiThread(() -> {
            loadSavedPlan();
            MealPlanData saved = viewModel.getState().plan();
            LocalDate nextMonday = MONDAY.plusWeeks(1);
            long request = viewModel.beginLoad(nextMonday);

            assertEquals(nextMonday, viewModel.getState().weekStart());
            assertTrue(viewModel.getState().visibleDinners().isEmpty());

            viewModel.acceptFailure(request, new MealPlanFailure(
                    Code.STORAGE_ERROR,
                    "Could not load the next week."));

            assertSame(saved, viewModel.getState().plan());
            assertTrue(viewModel.getState().visibleDinners().isEmpty());
            assertFalse(viewModel.getState().canEdit());
        });
    }

    @Test
    void accountChangeClearsThePlanAndIgnoresPreviousAccountsResults()
            throws Exception {

        onUiThread(() -> {
            loadSavedPlan();
            long oldRequest = viewModel.beginChange();

            viewModel.bindUser("user-b");
            MealPlanState newAccount = viewModel.getState();

            viewModel.acceptPlan(
                    oldRequest,
                    savedPlan(),
                    "Old success");

            viewModel.acceptFailure(oldRequest, new MealPlanFailure(
                    Code.NOT_SIGNED_IN,
                    "Old session ended."));

            assertSame(newAccount, viewModel.getState());
            assertEquals("user-b", viewModel.getState().userId());
            assertNull(viewModel.getState().plan());
            assertTrue(viewModel.getState().visibleDinners().isEmpty());
        });
    }

    @Test
    void signOutFailureClearsPrivateDataAndInvalidatesTheRequest()
            throws Exception {

        onUiThread(() -> {
            loadSavedPlan();
            long request = viewModel.beginChange();

            viewModel.acceptFailure(request, new MealPlanFailure(
                    Code.NOT_SIGNED_IN,
                    "Sign in again."));

            MealPlanState signedOut = viewModel.getState();

            viewModel.acceptPlan(
                    request,
                    savedPlan(),
                    "Late success");

            assertSame(signedOut, viewModel.getState());
            assertNull(signedOut.userId());
            assertNull(signedOut.plan());
            assertFalse(signedOut.canEdit());
            assertFalse(viewModel.isCurrentRequest(request));
        });
    }

    @Test
    void olderRequestCannotReplaceTheResultOfANewerRequest()
            throws Exception {

        onUiThread(() -> {
            viewModel.bindUser(USER);

            long first = viewModel.beginLoad(MONDAY);
            viewModel.acceptPlan(first, savedPlan(), "First load");

            long second = viewModel.beginLoad(MONDAY);
            MealPlanState loading = viewModel.getState();

            viewModel.acceptPlan(first, savedPlan(), "Late duplicate");

            viewModel.acceptFailure(first, new MealPlanFailure(
                    Code.STORAGE_ERROR,
                    "Late failure"));

            assertSame(loading, viewModel.getState());
            assertTrue(viewModel.isCurrentRequest(second));

            MealPlanData newest = new MealPlanData(
                    USER,
                    MONDAY,
                    4L,
                    savedPlan().dinners());

            viewModel.acceptPlan(second, newest, "Newer load");

            assertSame(newest, viewModel.getState().plan());
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsAResultForAnotherUserOrWeek(boolean wrongUser)
            throws Exception {

        onUiThread(() -> {
            viewModel.bindUser(USER);
            long request = viewModel.beginLoad(MONDAY);

            MealPlanData mismatched = new MealPlanData(
                    wrongUser ? "user-b" : USER,
                    wrongUser ? MONDAY : MONDAY.plusWeeks(1),
                    0L,
                    List.of());

            viewModel.acceptPlan(
                    request,
                    mismatched,
                    "Unexpected result");

            assertNull(viewModel.getState().plan());

            assertEquals(
                    Code.STORAGE_ERROR,
                    viewModel.getState().failure().code());

            assertFalse(viewModel.getState().canEdit());
        });
    }

    @Test
    void clearingFeedbackDoesNotChangeSavedAssignments() throws Exception {
        onUiThread(() -> {
            loadSavedPlan();
            MealPlanData saved = viewModel.getState().plan();
            long request = viewModel.beginChange();

            viewModel.acceptFailure(request, new MealPlanFailure(
                    Code.STORAGE_ERROR,
                    "Could not save."));

            viewModel.clearFeedback();

            assertSame(saved, viewModel.getState().plan());
            assertEquals("", viewModel.getState().message());
            assertNull(viewModel.getState().failure());
            assertTrue(viewModel.getState().canEdit());
        });
    }

    @Test
    void notifiesListenersOnTheUiThreadAndAllowsUnsubscribing()
            throws Exception {

        onUiThread(() -> {
            List<PropertyChangeEvent> events = new ArrayList<>();

            PropertyChangeListener listener = event -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                events.add(event);
            };

            viewModel.addPropertyChangeListener(listener);
            viewModel.bindUser(USER);

            assertEquals(1, events.size());

            assertEquals(
                    MealPlanViewModel.STATE_PROPERTY,
                    events.get(0).getPropertyName());

            assertEquals(
                    MealPlanState.initial(),
                    events.get(0).getOldValue());

            assertEquals(
                    viewModel.getState(),
                    events.get(0).getNewValue());

            viewModel.removePropertyChangeListener(listener);
            viewModel.bindUser(null);

            assertEquals(1, events.size());
            assertNull(viewModel.getState().userId());
        });
    }

    private void loadSavedPlan() {
        viewModel.bindUser(USER);
        long request = viewModel.beginLoad(MONDAY);

        viewModel.acceptPlan(
                request,
                savedPlan(),
                "Week loaded.");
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