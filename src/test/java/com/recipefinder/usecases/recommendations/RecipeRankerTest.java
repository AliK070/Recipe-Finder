package com.recipefinder.usecases.recommendations;

import com.recipefinder.entities.Allergen;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.Recipe;
import com.recipefinder.usecases.recommendations.getforyou.RecipeEligibilityPolicy;
import com.recipefinder.usecases.recommendations.getforyou.RecipeRanker;
import com.recipefinder.usecases.recommendations.getforyou.RecommendedRecipe;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.recipefinder.usecases.recommendations.ForYouTestData.allergies;
import static com.recipefinder.usecases.recommendations.ForYouTestData.liking;
import static com.recipefinder.usecases.recommendations.ForYouTestData.named;
import static com.recipefinder.usecases.recommendations.ForYouTestData.recipe;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeRankerTest {

    private final RecipeRanker ranker = new RecipeRanker(new RecipeEligibilityPolicy());

    @Test
    void ranksByCuisineThenCategoryWithReasons() {
        FoodPreferences italianChicken = liking(Set.of("Italian"), Set.of("Chicken"));

        List<RecommendedRecipe> ranked = ranker.rank(List.of(
                named("Apple Pie", "Dessert", "American"),
                named("Chicken Curry", "Chicken", "Indian"),
                named("Lasagne", "Pasta", "Italian"),
                named("Chicken Alfredo", "Chicken", "Italian")), italianChicken);

        assertEquals("Chicken Alfredo", ranked.get(0).name());
        assertEquals(3, ranked.get(0).score());
        assertEquals("Matches your cuisine and category", ranked.get(0).reason());
        assertEquals("Lasagne", ranked.get(1).name());
        assertEquals("Matches your preferred cuisine", ranked.get(1).reason());
        assertEquals("Chicken Curry", ranked.get(2).name());
        assertEquals("Matches your preferred category", ranked.get(2).reason());
        assertEquals("Apple Pie", ranked.get(3).name());
        assertEquals(0, ranked.get(3).score());
        assertEquals("Fits your saved settings", ranked.get(3).reason());
    }

    @Test
    void preferenceMatchingIgnoresCaseAndSpaces() {
        List<RecommendedRecipe> ranked = ranker.rank(
                List.of(named("Pizza", "Pasta", "Italian")), liking(Set.of(" italian "), Set.of()));

        assertEquals(2, ranked.get(0).score());
    }

    @Test
    void ineligibleRecipesAreNeverRanked() {
        List<RecommendedRecipe> ranked = ranker.rank(List.of(
                recipe("Side", "Peanuts"),
                recipe("Side", "Rice")), allergies(Allergen.PEANUTS));

        assertEquals(1, ranked.size());
    }

    @Test
    void duplicateRecipesAppearOnce() {
        Recipe dish = named("Same Dish", "Side", "");

        assertEquals(1, ranker.rank(List.of(dish, dish), FoodPreferences.defaults()).size());
    }

    @Test
    void tiesAreSortedByNameAndInterleavedByCategory() {
        List<RecommendedRecipe> ranked = ranker.rank(List.of(
                named("B Chicken", "Chicken", ""),
                named("A Chicken", "Chicken", ""),
                named("C Beef", "Beef", "")), FoodPreferences.defaults());

        assertEquals("A Chicken", ranked.get(0).name());
        assertEquals("C Beef", ranked.get(1).name());
        assertEquals("B Chicken", ranked.get(2).name());
    }

    @Test
    void higherScoresStayAboveLowerScoresWhenInterleaving() {
        List<RecommendedRecipe> ranked = ranker.rank(List.of(
                named("Chicken Curry", "Chicken", "Indian"),
                named("Chicken Katsu", "Chicken", "Japanese"),
                named("Beef Stew", "Beef", "British")), liking(Set.of(), Set.of("Chicken")));

        assertEquals("Chicken Curry", ranked.get(0).name());
        assertEquals("Chicken Katsu", ranked.get(1).name());
        assertEquals("Beef Stew", ranked.get(2).name());
    }

    @Test
    void emptyCandidatesGiveEmptyRanking() {
        assertTrue(ranker.rank(List.of(), FoodPreferences.defaults()).isEmpty());
    }

    @Test
    void rejectsMissingPolicy() {
        assertThrows(NullPointerException.class, () -> new RecipeRanker(null));
    }
}