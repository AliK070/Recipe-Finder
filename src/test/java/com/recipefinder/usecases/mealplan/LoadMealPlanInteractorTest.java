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
import com.recipefinder.usecases.mealplan.loadmealplan.LoadMealPlanInputData;
import com.recipefinder.usecases.mealplan.loadmealplan.LoadMealPlanInteractor;
import com.recipefinder.usecases.mealplan.loadmealplan.LoadMealPlanOutputBoundary;
import com.recipefinder.usecases.mealplan.loadmealplan.LoadMealPlanOutputData;
import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests loading a user's week and reporting validation or storage failures. */
class LoadMealPlanInteractorTest {

    private static final UserId USER = new UserId("user-a");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final WeekKey WEEK = new WeekKey(USER, MONDAY);

    private static final DinnerSlot DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52795"), 2);

    private FakeMealPlanRepository repository;
    private RecordingPresenter presenter;
    private LoadMealPlanInteractor interactor;

    @BeforeEach
    void setUp() {
        repository = new FakeMealPlanRepository();
        presenter = new RecordingPresenter();

        interactor = new LoadMealPlanInteractor(
                repository,
                () -> Optional.of(USER),
                presenter);
    }

    @Test
    void loadsAMissingWeekAsAnEmptyPlan() {
        interactor.execute(new LoadMealPlanInputData(MONDAY));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);

        assertEquals(USER.value(), presenter.success.plan().userId());
        assertEquals(MONDAY, presenter.success.plan().weekStart());
        assertEquals(0L, presenter.success.plan().revision());
        assertTrue(presenter.success.plan().dinners().isEmpty());

        assertEquals(0, repository.getSaveCalls());
    }

    @Test
    void loadsExistingAssignmentsAndTheirRevision() {
        MealPlanSnapshot saved = new MealPlanSnapshot(
                new MealPlan(WEEK).withDinner(MONDAY, DINNER),
                3);

        repository.seed(saved);

        interactor.execute(new LoadMealPlanInputData(MONDAY));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);
        assertEquals(MealPlanData.from(saved), presenter.success.plan());

        assertEquals(0, repository.getSaveCalls());
    }

    @Test
    void doesNotLoadAnotherUsersAssignments() {
        WeekKey otherWeek = new WeekKey(new UserId("user-b"), MONDAY);

        repository.seed(new MealPlanSnapshot(
                new MealPlan(otherWeek).withDinner(MONDAY, DINNER),
                4));

        interactor.execute(new LoadMealPlanInputData(MONDAY));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);

        assertEquals(USER.value(), presenter.success.plan().userId());
        assertTrue(presenter.success.plan().dinners().isEmpty());
    }

    @Test
    void rejectsARequestWithoutASignedInUser() {
        interactor = new LoadMealPlanInteractor(
                repository,
                Optional::empty,
                presenter);

        interactor.execute(new LoadMealPlanInputData(MONDAY));

        assertFailure(Code.NOT_SIGNED_IN);
        assertEquals(0, repository.getLoadCalls());
    }

    @Test
    void reportsAReadFailure() {
        repository.failLoads();

        interactor.execute(new LoadMealPlanInputData(MONDAY));

        assertFailure(Code.STORAGE_ERROR);
        assertEquals(0, repository.getSaveCalls());
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidRequests(LoadMealPlanInputData request) {
        interactor.execute(request);

        assertFailure(Code.INVALID_INPUT);
        assertEquals(0, repository.getLoadCalls());
    }

    static Stream<LoadMealPlanInputData> invalidRequests() {
        return Stream.of(
                null,
                new LoadMealPlanInputData(null),
                new LoadMealPlanInputData(MONDAY.plusDays(1)));
    }

    private void assertFailure(Code expected) {
        assertNull(presenter.success);
        assertNotNull(presenter.failure);
        assertEquals(expected, presenter.failure.code());
        assertFalse(presenter.failure.message().isBlank());
    }

    private static final class RecordingPresenter
            implements LoadMealPlanOutputBoundary {

        private LoadMealPlanOutputData success;
        private MealPlanFailure failure;

        @Override
        public void prepareSuccessView(LoadMealPlanOutputData output) {
            success = output;
        }

        @Override
        public void prepareFailView(MealPlanFailure output) {
            failure = output;
        }
    }
}