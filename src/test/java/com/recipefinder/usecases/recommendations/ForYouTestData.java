package com.recipefinder.usecases.recommendations;

import com.recipefinder.entities.Allergen;
import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Small builders shared by the For You tests. */
final class ForYouTestData {

    private static int nextId = 0;

    private ForYouTestData() {
    }

    /** A recipe with a unique key, the given category and ingredient names. */
    static Recipe recipe(String category, String... ingredientNames) {
        nextId++;
        return new Recipe(new RecipeKey("test", "r" + nextId), "Recipe " + nextId, "",
                ingredients(ingredientNames), "", category, "");
    }

    /** A recipe with a unique key and the given name, category and cuisine. */
    static Recipe named(String name, String category, String cuisine) {
        nextId++;
        return new Recipe(new RecipeKey("test", "r" + nextId), name, "",
                ingredients("Rice"), "", category, cuisine);
    }

    static FoodPreferences diet(DietaryType dietaryType) {
        return new FoodPreferences(dietaryType, Set.of(), Set.of(), Set.of(), Set.of());
    }

    static FoodPreferences allergies(Allergen... allergens) {
        return new FoodPreferences(DietaryType.NONE, Set.of(allergens), Set.of(), Set.of(), Set.of());
    }

    static FoodPreferences excluding(String ingredientName) {
        return new FoodPreferences(DietaryType.NONE, Set.of(),
                Set.of(new Ingredient(ingredientName)), Set.of(), Set.of());
    }

    static FoodPreferences liking(Set<String> cuisines, Set<String> categories) {
        return new FoodPreferences(DietaryType.NONE, Set.of(), Set.of(), cuisines, categories);
    }

    private static List<Ingredient> ingredients(String... names) {
        List<Ingredient> result = new ArrayList<>();
        for (String name : names) {
            result.add(new Ingredient(name));
        }
        return result;
    }
}