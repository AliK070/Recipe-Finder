package com.recipefinder.frameworks_drivers.persistence;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.recipefinder.entities.DinnerSlot;
import com.recipefinder.entities.MealPlan;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.UserId;
import com.recipefinder.entities.WeekKey;
import com.recipefinder.frameworks_drivers.persistence.json.JsonMealPlanRepository;
import com.recipefinder.interfaces.MealPlanConflictException;
import com.recipefinder.interfaces.MealPlanSnapshot;
import com.recipefinder.interfaces.MealPlanStorageException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests real meal-plan files using a temporary directory for each test. */
class JsonMealPlanRepositoryTest {

    private static final UserId USER = new UserId("user-a");

    private static final LocalDate MONDAY =
            LocalDate.of(2026, 11, 30);

    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final WeekKey WEEK = new WeekKey(USER, MONDAY);

    private static final DinnerSlot FIRST_DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52795"), 2);

    private static final DinnerSlot SECOND_DINNER =
            new DinnerSlot(new RecipeKey("themealdb", "52772"), 4);

    @TempDir
    Path temporaryDirectory;

    private Path storageFile;
    private JsonMealPlanRepository repository;

    @BeforeEach
    void setUp() {
        storageFile = temporaryDirectory.resolve("meal-plans.json");
        repository = new JsonMealPlanRepository(storageFile);
    }

    @Test
    void missingFileLoadsAsAnEmptyWeekWithoutCreatingAFile()
            throws Exception {

        MealPlanSnapshot loaded = repository.load(WEEK);

        assertEquals(WEEK, loaded.plan().getWeekKey());
        assertEquals(0L, loaded.revision());
        assertTrue(loaded.plan().getDinners().isEmpty());
        assertFalse(Files.exists(storageFile));
    }

    @Test
    void validEmptyDocumentLoadsAsAnEmptyWeek() throws Exception {
        Files.writeString(storageFile, document(""));

        MealPlanSnapshot loaded = repository.load(WEEK);

        assertEquals(WEEK, loaded.plan().getWeekKey());
        assertEquals(0L, loaded.revision());
        assertTrue(loaded.plan().getDinners().isEmpty());
    }

    @Test
    void savesAndReloadsAllDinnerValuesUsingANewRepository()
            throws Exception {

        MealPlan plan = new MealPlan(WEEK)
                .withDinner(MONDAY, FIRST_DINNER)
                .withDinner(TUESDAY, SECOND_DINNER);

        MealPlanSnapshot saved = repository.save(plan, 0);

        JsonMealPlanRepository reopened =
                new JsonMealPlanRepository(storageFile);

        MealPlanSnapshot loaded = reopened.load(WEEK);

        assertTrue(Files.isRegularFile(storageFile));
        assertEquals(1L, loaded.revision());

        assertEquals(
                plan.getWeekKey(),
                loaded.plan().getWeekKey());

        assertEquals(
                plan.getDinners(),
                loaded.plan().getDinners());

        assertSnapshotEquals(saved, loaded);
    }

    @Test
    void createsMissingParentDirectoriesWhenSaving() throws Exception {
        Path nestedFile = temporaryDirectory
                .resolve("nested")
                .resolve("weekly")
                .resolve("meal-plans.json");

        JsonMealPlanRepository nested =
                new JsonMealPlanRepository(nestedFile);

        MealPlanSnapshot saved = nested.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        assertTrue(Files.isRegularFile(nestedFile));

        assertSnapshotEquals(
                saved,
                new JsonMealPlanRepository(nestedFile).load(WEEK));
    }

    @Test
    void updatingAPlanIncrementsItsRevisionAndPreservesOtherDates()
            throws Exception {

        MealPlanSnapshot first = repository.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        MealPlanSnapshot updated = repository.save(
                first.plan().withDinner(TUESDAY, SECOND_DINNER),
                first.revision());

        MealPlanSnapshot loaded =
                new JsonMealPlanRepository(storageFile).load(WEEK);

        assertEquals(2L, loaded.revision());

        assertEquals(
                FIRST_DINNER,
                loaded.plan().getDinner(MONDAY).orElseThrow());

        assertEquals(
                SECOND_DINNER,
                loaded.plan().getDinner(TUESDAY).orElseThrow());

        assertSnapshotEquals(updated, loaded);
    }

    @Test
    void preservesAnEmptySavedWeekAfterItsLastDinnerIsRemoved()
            throws Exception {

        MealPlanSnapshot first = repository.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        MealPlanSnapshot cleared = repository.save(
                first.plan().withoutDinner(MONDAY),
                first.revision());

        MealPlanSnapshot loaded =
                new JsonMealPlanRepository(storageFile).load(WEEK);

        assertEquals(2L, loaded.revision());
        assertTrue(loaded.plan().getDinners().isEmpty());

        assertSnapshotEquals(cleared, loaded);
    }

    @Test
    void updatingOneWeekPreservesOtherUsersAndWeeks() throws Exception {
        WeekKey nextWeek =
                new WeekKey(USER, MONDAY.plusWeeks(1));

        WeekKey otherUserWeek =
                new WeekKey(new UserId("user-b"), MONDAY);

        MealPlanSnapshot first = repository.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        MealPlanSnapshot next = repository.save(
                new MealPlan(nextWeek)
                        .withDinner(nextWeek.weekStart(), SECOND_DINNER),
                0);

        MealPlanSnapshot other = repository.save(
                new MealPlan(otherUserWeek)
                        .withDinner(MONDAY, SECOND_DINNER),
                0);

        MealPlanSnapshot updated = repository.save(
                first.plan().withDinner(TUESDAY, SECOND_DINNER),
                first.revision());

        JsonMealPlanRepository reopened =
                new JsonMealPlanRepository(storageFile);

        assertSnapshotEquals(updated, reopened.load(WEEK));
        assertSnapshotEquals(next, reopened.load(nextWeek));
        assertSnapshotEquals(other, reopened.load(otherUserWeek));
    }

    @Test
    void anUnknownUserOrWeekDoesNotReceiveAnotherPlansDinners()
            throws Exception {

        repository.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        JsonMealPlanRepository reopened =
                new JsonMealPlanRepository(storageFile);

        WeekKey otherUserWeek =
                new WeekKey(new UserId("user-b"), MONDAY);

        WeekKey nextWeek =
                new WeekKey(USER, MONDAY.plusWeeks(1));

        MealPlanSnapshot otherUser = reopened.load(otherUserWeek);
        MealPlanSnapshot otherWeek = reopened.load(nextWeek);

        assertEquals(otherUserWeek, otherUser.plan().getWeekKey());
        assertEquals(nextWeek, otherWeek.plan().getWeekKey());

        assertEquals(0L, otherUser.revision());
        assertEquals(0L, otherWeek.revision());

        assertTrue(otherUser.plan().getDinners().isEmpty());
        assertTrue(otherWeek.plan().getDinners().isEmpty());
    }

    @Test
    void staleSaveFromAnotherRepositoryCannotOverwriteANewerPlan()
            throws Exception {

        JsonMealPlanRepository second =
                new JsonMealPlanRepository(storageFile);

        MealPlanSnapshot firstView = repository.load(WEEK);
        MealPlanSnapshot secondView = second.load(WEEK);

        MealPlanSnapshot saved = repository.save(
                firstView.plan().withDinner(MONDAY, FIRST_DINNER),
                firstView.revision());

        byte[] before = Files.readAllBytes(storageFile);

        assertThrows(
                MealPlanConflictException.class,
                () -> second.save(
                        secondView.plan()
                                .withDinner(MONDAY, SECOND_DINNER),
                        secondView.revision()));

        assertArrayEquals(before, Files.readAllBytes(storageFile));

        assertSnapshotEquals(
                saved,
                new JsonMealPlanRepository(storageFile).load(WEEK));
    }

    @Test
    void negativeRevisionDoesNotChangeTheStoredFile() throws Exception {
        MealPlanSnapshot saved = repository.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        byte[] before = Files.readAllBytes(storageFile);

        assertThrows(
                IllegalArgumentException.class,
                () -> repository.save(
                        saved.plan().withDinner(TUESDAY, SECOND_DINNER),
                        -1));

        assertArrayEquals(before, Files.readAllBytes(storageFile));
        assertSnapshotEquals(saved, repository.load(WEEK));
    }

    @Test
    void reportsAReadFailureWhenTheStoragePathIsADirectory()
            throws Exception {

        Files.createDirectory(storageFile);

        assertThrows(
                MealPlanStorageException.class,
                () -> repository.load(WEEK));

        assertTrue(Files.isDirectory(storageFile));
    }

    @Test
    void blockedLockDoesNotOverwriteTheExistingPlan() throws Exception {
        MealPlanSnapshot saved = repository.save(
                new MealPlan(WEEK).withDinner(MONDAY, FIRST_DINNER),
                0);

        byte[] before = Files.readAllBytes(storageFile);

        // A directory at the lock-file path prevents saving.
        Path lockFile = storageFile.resolveSibling(
                storageFile.getFileName() + ".lock");

        Files.delete(lockFile);
        Files.createDirectory(lockFile);

        assertThrows(
                MealPlanStorageException.class,
                () -> repository.save(
                        saved.plan().withDinner(TUESDAY, SECOND_DINNER),
                        saved.revision()));

        assertArrayEquals(before, Files.readAllBytes(storageFile));

        assertSnapshotEquals(
                saved,
                new JsonMealPlanRepository(storageFile).load(WEEK));
    }

    @Test
    void savingDoesNotReplaceACorruptFileWithANewEmptyStore()
            throws Exception {

        String corrupt = "{ broken-json";
        Files.writeString(storageFile, corrupt);

        assertThrows(
                MealPlanStorageException.class,
                () -> repository.save(
                        new MealPlan(WEEK)
                                .withDinner(MONDAY, FIRST_DINNER),
                        0));

        assertEquals(corrupt, Files.readString(storageFile));
    }

    @ParameterizedTest
    @MethodSource("invalidDocuments")
    void rejectsInvalidStoredDocumentsWithoutChangingThem(String json)
            throws Exception {

        Files.writeString(storageFile, json);

        assertThrows(
                MealPlanStorageException.class,
                () -> repository.load(WEEK));

        assertEquals(json, Files.readString(storageFile));
    }

    static Stream<String> invalidDocuments() {
        String dinner = dinnerJson(MONDAY.toString(), 2);
        String plan = planJson(MONDAY.toString(), 1, dinner);

        return Stream.of(
                "",
                "null",
                "{",
                "{}",
                "{\"schemaVersion\":2,\"plans\":[]}",
                "{\"schemaVersion\":1,\"plans\":null}",
                document("null"),

                // A stored week that starts on Tuesday.
                document(planJson(
                        MONDAY.plusDays(1).toString(), 1, dinner)),

                // A persisted plan cannot have revision zero.
                document(planJson(MONDAY.toString(), 0, dinner)),

                // A dinner outside its stored week.
                document(planJson(
                        MONDAY.toString(),
                        1,
                        dinnerJson(MONDAY.plusDays(7).toString(), 2))),

                // Invalid serving counts.
                document(planJson(
                        MONDAY.toString(),
                        1,
                        dinnerJson(MONDAY.toString(), 0))),

                document(planJson(
                        MONDAY.toString(),
                        1,
                        dinnerJson(MONDAY.toString(), 13))),

                // Two dinner entries for the same date.
                document(planJson(
                        MONDAY.toString(), 1, dinner + "," + dinner)),

                // Two plans for the same user and week.
                document(plan + "," + plan),

                // An invalid stored date.
                document(planJson(
                        MONDAY.toString(),
                        1,
                        dinnerJson("not-a-date", 2))),

                // A blank recipe ID.
                document(planJson(
                        MONDAY.toString(),
                        1,
                        dinner.replace("52795", ""))));
    }

    private static void assertSnapshotEquals(
            MealPlanSnapshot expected,
            MealPlanSnapshot actual) {

        assertEquals(expected.revision(), actual.revision());

        assertEquals(
                expected.plan().getWeekKey(),
                actual.plan().getWeekKey());

        assertEquals(
                expected.plan().getDinners(),
                actual.plan().getDinners());
    }

    private static String document(String plans) {
        return "{\"schemaVersion\":1,\"plans\":[" + plans + "]}";
    }

    private static String planJson(
            String weekStart,
            long revision,
            String dinners) {

        return """
                {
                  "userId": "user-a",
                  "weekStart": "%s",
                  "revision": %d,
                  "dinners": [%s]
                }
                """.formatted(weekStart, revision, dinners);
    }

    private static String dinnerJson(String date, int servings) {
        return """
                {
                  "date": "%s",
                  "recipeProvider": "themealdb",
                  "recipeId": "52795",
                  "numServings": %d
                }
                """.formatted(date, servings);
    }
}