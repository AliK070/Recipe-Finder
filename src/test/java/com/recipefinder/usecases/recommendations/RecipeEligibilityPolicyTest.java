package com.recipefinder.usecases.recommendations;

import com.recipefinder.entities.Allergen;
import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.usecases.recommendations.getforyou.RecipeEligibilityPolicy;
import org.junit.jupiter.api.Test;

import static com.recipefinder.usecases.recommendations.ForYouTestData.allergies;
import static com.recipefinder.usecases.recommendations.ForYouTestData.diet;
import static com.recipefinder.usecases.recommendations.ForYouTestData.excluding;
import static com.recipefinder.usecases.recommendations.ForYouTestData.recipe;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeEligibilityPolicyTest {

    private final RecipeEligibilityPolicy policy = new RecipeEligibilityPolicy();

    @Test
    void everythingIsEligibleWithoutRestrictions() {
        assertTrue(policy.isEligible(recipe("Beef", "Beef", "Peanuts"), FoodPreferences.defaults()));
        assertTrue(policy.isEligible(recipe("Side"), FoodPreferences.defaults()));
    }

    @Test
    void recipeWithoutIngredientsIsExcludedWhenUserHasRestrictions() {
        assertFalse(policy.isEligible(recipe("Side"), diet(DietaryType.VEGAN)));
        assertFalse(policy.isEligible(recipe("Side"), allergies(Allergen.EGGS)));
    }

    @Test
    void allergenMatchingUsesWholeWords() {
        FoodPreferences eggAllergy = allergies(Allergen.EGGS);

        assertFalse(policy.isEligible(recipe("Dessert", "Egg Yolks", "Sugar"), eggAllergy));
        assertTrue(policy.isEligible(recipe("Vegetarian", "Eggplant", "Tomato"), eggAllergy));
    }

    @Test
    void peanutButterIsNotDairyButIsPeanut() {
        assertTrue(policy.isEligible(recipe("Side", "Peanut Butter"), diet(DietaryType.DAIRY_FREE)));
        assertFalse(policy.isEligible(recipe("Side", "Peanut Butter"), allergies(Allergen.PEANUTS)));
    }

    @Test
    void dairyFreeExcludesRealDairy() {
        assertFalse(policy.isEligible(recipe("Dessert", "Double Cream"), diet(DietaryType.DAIRY_FREE)));
    }

    @Test
    void glutenFreeExcludesWheat() {
        assertFalse(policy.isEligible(recipe("Pasta", "Plain Flour"), diet(DietaryType.GLUTEN_FREE)));
        assertTrue(policy.isEligible(recipe("Side", "Rice"), diet(DietaryType.GLUTEN_FREE)));
    }

    @Test
    void pescatarianAllowsFishButNotMeat() {
        FoodPreferences pescatarian = diet(DietaryType.PESCATARIAN);

        assertTrue(policy.isEligible(recipe("Seafood", "Salmon"), pescatarian));
        assertFalse(policy.isEligible(recipe("Side", "Bacon"), pescatarian));
        assertFalse(policy.isEligible(recipe("Chicken", "Rice"), pescatarian));
    }

    @Test
    void vegetarianExcludesMeatAndSeafoodByCategoryOrIngredient() {
        FoodPreferences vegetarian = diet(DietaryType.VEGETARIAN);

        assertFalse(policy.isEligible(recipe("Chicken", "Rice"), vegetarian));
        assertFalse(policy.isEligible(recipe("Seafood", "Rice"), vegetarian));
        assertFalse(policy.isEligible(recipe("Side", "Chicken Stock"), vegetarian));
        assertFalse(policy.isEligible(recipe("Side", "King Prawns"), vegetarian));
        assertTrue(policy.isEligible(recipe("Vegetarian", "Spinach", "Ricotta"), vegetarian));
    }

    @Test
    void veganAlsoExcludesDairyEggsAndHoney() {
        FoodPreferences vegan = diet(DietaryType.VEGAN);

        assertFalse(policy.isEligible(recipe("Dessert", "Milk"), vegan));
        assertFalse(policy.isEligible(recipe("Dessert", "Eggs"), vegan));
        assertFalse(policy.isEligible(recipe("Dessert", "Honey", "Oats"), vegan));
        assertFalse(policy.isEligible(recipe("Beef", "Carrots"), vegan));
        assertTrue(policy.isEligible(recipe("Vegan", "Chickpeas", "Coconut Milk"), vegan));
    }

    @Test
    void excludedIngredientsAreMatchedByName() {
        FoodPreferences noChicken = excluding("chicken");

        assertFalse(policy.isEligible(recipe("Side", "Chicken Breast"), noChicken));
        assertTrue(policy.isEligible(recipe("Side", "Rice"), noChicken));
    }
}