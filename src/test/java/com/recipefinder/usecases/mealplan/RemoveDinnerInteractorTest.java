package com.recipefinder.usecases.mealplan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.recipefinder.entities.DinnerSlot;
import com.recipefinder.entities.MealPlan;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.entities.WeekKey;
import com.recipefinder.interfaces.MealPlanSnapshot;
import com.recipefinder.testutils.FakeMealPlanRepository;
import com.recipefinder.usecases.mealplan.common.MealPlanData;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure.Code;
import com.recipefinder.usecases.mealplan.removedinner.RemoveDinnerInputData;
import com.recipefinder.usecases.mealplan.removedinner.RemoveDinnerInteractor;
import com.recipefinder.usecases.mealplan.removedinner.RemoveDinnerOutputBoundary;
import com.recipefinder.usecases.mealplan.removedinner.RemoveDinnerOutputData;
import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests clearing dinners while preserving other dates and handling failures. */
class RemoveDinnerInteractorTest {

    private static final UserId USER = new UserId("user-a");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final WeekKey WEEK = new WeekKey(USER, MONDAY);

    private static final DinnerSlot DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52795"), 2);

    private FakeMealPlanRepository repository;
    private RecordingPresenter presenter;
    private MealPlanSnapshot original;
    private RemoveDinnerInteractor interactor;

    @BeforeEach
    void setUp() {
        repository = new FakeMealPlanRepository();
        presenter = new RecordingPresenter();

        original = new MealPlanSnapshot(
                new MealPlan(WEEK)
                        .withDinner(MONDAY, DINNER)
                        .withDinner(TUESDAY, DINNER),
                3);

        repository.seed(original);

        interactor = new RemoveDinnerInteractor(
                repository,
                () -> Optional.of(USER),
                presenter);
    }

    @Test
    void clearsOneDinnerAndPreservesOtherDates() {
        interactor.execute(
                new RemoveDinnerInputData(MONDAY, MONDAY, 3));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);
        assertTrue(presenter.success.removed());
        assertEquals(MONDAY, presenter.success.date());

        MealPlanSnapshot saved = repository.snapshot(WEEK);

        assertTrue(saved.plan().getDinner(MONDAY).isEmpty());
        assertEquals(DINNER,
                saved.plan().getDinner(TUESDAY).orElseThrow());

        assertEquals(4L, saved.revision());
        assertEquals(MealPlanData.from(saved), presenter.success.plan());
        assertEquals(1, repository.getSaveCalls());
    }

    @Test
    void clearingAnEmptyDateSucceedsWithoutWriting() {
        interactor.execute(new RemoveDinnerInputData(
                MONDAY,
                MONDAY.plusDays(2),
                3));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);
        assertFalse(presenter.success.removed());

        assertEquals(MealPlanData.from(original), presenter.success.plan());
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void rejectsAnOutdatedRevisionEvenForAnEmptyDate() {
        interactor.execute(new RemoveDinnerInputData(
                MONDAY,
                MONDAY.plusDays(2),
                2));

        assertFailure(Code.CONFLICT);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAConflictDetectedDuringSaving() {
        repository.conflictOnSave();

        interactor.execute(
                new RemoveDinnerInputData(MONDAY, MONDAY, 3));

        assertFailure(Code.CONFLICT);
        assertEquals(1, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAReadFailureWithoutSaving() {
        repository.failLoads();

        interactor.execute(
                new RemoveDinnerInputData(MONDAY, MONDAY, 3));

        assertFailure(Code.STORAGE_ERROR);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAWriteFailureWithoutReportingSuccess() {
        repository.failSaves();

        interactor.execute(
                new RemoveDinnerInputData(MONDAY, MONDAY, 3));

        assertFailure(Code.STORAGE_ERROR);
        assertEquals(1, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void rejectsARequestWithoutASignedInUser() {
        interactor = new RemoveDinnerInteractor(
                repository,
                Optional::empty,
                presenter);

        interactor.execute(
                new RemoveDinnerInputData(MONDAY, MONDAY, 3));

        assertFailure(Code.NOT_SIGNED_IN);
        assertEquals(0, repository.getLoadCalls());
        assertEquals(0, repository.getSaveCalls());
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidRequests(RemoveDinnerInputData request) {
        interactor.execute(request);

        assertFailure(Code.INVALID_INPUT);
        assertEquals(0, repository.getLoadCalls());
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    static Stream<RemoveDinnerInputData> invalidRequests() {
        return Stream.of(
                null,
                new RemoveDinnerInputData(null, MONDAY, 3),
                new RemoveDinnerInputData(
                        MONDAY, MONDAY.plusDays(7), 3),
                new RemoveDinnerInputData(MONDAY, MONDAY, -1));
    }

    private void assertStoredPlanUnchanged() {
        assertEquals(
                MealPlanData.from(original),
                MealPlanData.from(repository.snapshot(WEEK)));
    }

    private void assertFailure(Code expected) {
        assertNull(presenter.success);
        assertNotNull(presenter.failure);
        assertEquals(expected, presenter.failure.code());
        assertFalse(presenter.failure.message().isBlank());
    }

    private static final class RecordingPresenter
            implements RemoveDinnerOutputBoundary {

        private RemoveDinnerOutputData success;
        private MealPlanFailure failure;

        @Override
        public void prepareSuccessView(RemoveDinnerOutputData output) {
            success = output;
        }

        @Override
        public void prepareFailView(MealPlanFailure output) {
            failure = output;
        }
    }
}