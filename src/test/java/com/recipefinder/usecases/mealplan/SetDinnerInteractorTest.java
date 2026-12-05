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
import com.recipefinder.interfaces.MealPlanStorageException;
import com.recipefinder.interfaces.SavedRecipeLookup;
import com.recipefinder.testutils.FakeMealPlanRepository;
import com.recipefinder.usecases.mealplan.common.MealPlanData;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure;
import com.recipefinder.usecases.mealplan.common.MealPlanFailure.Code;
import com.recipefinder.usecases.mealplan.setdinner.SetDinnerInputData;
import com.recipefinder.usecases.mealplan.setdinner.SetDinnerInteractor;
import com.recipefinder.usecases.mealplan.setdinner.SetDinnerOutputBoundary;
import com.recipefinder.usecases.mealplan.setdinner.SetDinnerOutputData;
import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests assignment, replacement confirmation, and failure preservation. */
class SetDinnerInteractorTest {

    private static final UserId USER = new UserId("user-a");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final WeekKey WEEK = new WeekKey(USER, MONDAY);

    private static final RecipeKey RECIPE =
            new RecipeKey("themealdb", "52795");

    private static final DinnerSlot DINNER = new DinnerSlot(RECIPE, 2);

    private static final DinnerSlot OTHER_DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52772"), 4);

    private FakeMealPlanRepository repository;
    private RecordingPresenter presenter;
    private MealPlanSnapshot original;
    private SetDinnerInteractor interactor;

    @BeforeEach
    void setUp() {
        repository = new FakeMealPlanRepository();
        presenter = new RecordingPresenter();

        original = new MealPlanSnapshot(
                new MealPlan(WEEK).withDinner(TUESDAY, OTHER_DINNER),
                3);

        repository.seed(original);

        interactor = withLookup(
                (user, key) -> USER.equals(user) && RECIPE.equals(key));
    }

    @Test
    void assignsASavedRecipeAndPreservesOtherDates() {
        interactor.execute(request(MONDAY, 2, 3, false));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);
        assertFalse(presenter.success.replaced());
        assertEquals(MONDAY, presenter.success.date());

        MealPlanSnapshot saved = repository.snapshot(WEEK);

        assertEquals(4L, saved.revision());
        assertEquals(DINNER, saved.plan().getDinner(MONDAY).orElseThrow());
        assertEquals(OTHER_DINNER,
                saved.plan().getDinner(TUESDAY).orElseThrow());

        assertEquals(MealPlanData.from(saved), presenter.success.plan());
        assertEquals(1, repository.getSaveCalls());
    }

    @Test
    void replacesAnOccupiedDateWhenConfirmed() {
        occupyMonday();

        interactor.execute(request(MONDAY, 2, 3, true));

        assertNotNull(presenter.success);
        assertNull(presenter.failure);
        assertTrue(presenter.success.replaced());

        MealPlanSnapshot saved = repository.snapshot(WEEK);

        assertEquals(DINNER, saved.plan().getDinner(MONDAY).orElseThrow());
        assertEquals(OTHER_DINNER,
                saved.plan().getDinner(TUESDAY).orElseThrow());

        assertEquals(2, saved.plan().getDinners().size());
        assertEquals(4L, saved.revision());
    }

    @Test
    void requiresConfirmationBeforeReplacingADinner() {
        occupyMonday();

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.REPLACEMENT_REQUIRED);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void rejectsARecipeThatIsNotSaved() {
        interactor = withLookup((user, key) -> false);

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.RECIPE_NOT_SAVED);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAFavoritesLookupFailure() {
        interactor = withLookup((user, key) -> {
            throw new MealPlanStorageException("Favorites unavailable");
        });

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.STORAGE_ERROR);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void rejectsAnOutdatedRevisionBeforeSaving() {
        interactor.execute(request(MONDAY, 2, 2, false));

        assertFailure(Code.CONFLICT);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAConflictDetectedDuringSaving() {
        repository.conflictOnSave();

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.CONFLICT);
        assertEquals(1, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAReadFailureWithoutSaving() {
        repository.failLoads();

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.STORAGE_ERROR);
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void reportsAWriteFailureWithoutReportingSuccess() {
        repository.failSaves();

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.STORAGE_ERROR);
        assertEquals(1, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    @Test
    void rejectsARequestWithoutASignedInUser() {
        interactor = new SetDinnerInteractor(
                repository,
                Optional::empty,
                (user, key) -> true,
                presenter);

        interactor.execute(request(MONDAY, 2, 3, false));

        assertFailure(Code.NOT_SIGNED_IN);
        assertEquals(0, repository.getLoadCalls());
        assertEquals(0, repository.getSaveCalls());
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidRequests(SetDinnerInputData input) {
        interactor.execute(input);

        assertFailure(Code.INVALID_INPUT);
        assertEquals(0, repository.getLoadCalls());
        assertEquals(0, repository.getSaveCalls());
        assertStoredPlanUnchanged();
    }

    static Stream<SetDinnerInputData> invalidRequests() {
        return Stream.of(
                null,
                new SetDinnerInputData(
                        null, MONDAY, "themealdb", "52795", 2, 3, false),
                request(MONDAY.plusDays(7), 2, 3, false),
                request(MONDAY, 13, 3, false),
                request(MONDAY, 2, -1, false),
                new SetDinnerInputData(
                        MONDAY, MONDAY, " ", "52795", 2, 3, false));
    }

    private static SetDinnerInputData request(
            LocalDate date,
            int servings,
            long revision,
            boolean confirmed) {

        return new SetDinnerInputData(
                MONDAY,
                date,
                "themealdb",
                "52795",
                servings,
                revision,
                confirmed);
    }

    private SetDinnerInteractor withLookup(SavedRecipeLookup lookup) {
        return new SetDinnerInteractor(
                repository,
                () -> Optional.of(USER),
                lookup,
                presenter);
    }

    private void occupyMonday() {
        original = new MealPlanSnapshot(
                original.plan().withDinner(MONDAY, OTHER_DINNER),
                3);

        repository.seed(original);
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
            implements SetDinnerOutputBoundary {

        private SetDinnerOutputData success;
        private MealPlanFailure failure;

        @Override
        public void prepareSuccessView(SetDinnerOutputData output) {
            success = output;
        }

        @Override
        public void prepareFailView(MealPlanFailure output) {
            failure = output;
        }
    }
}