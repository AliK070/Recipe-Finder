package com.recipefinder.usecases.search;

import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.testutils.FakeRecipeGateway;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInputData;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsInteractor;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsOutputBoundary;
import com.recipefinder.usecases.search.getrecipedetails.GetRecipeDetailsOutputData;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetRecipeDetailsInteractorTest {

    @Test
    void presentsDetailsForRecipeKey() {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        Recipe recipe = recipe("101", "Lentil curry");
        gateway.addRecipe(recipe);
        RecordingPresenter presenter = new RecordingPresenter();

        new GetRecipeDetailsInteractor(gateway, presenter).execute(recipe.getKey());

        assertEquals(1, gateway.getDetailsCalls());
        assertEquals(recipe.getKey(), gateway.getLastDetailsKey());
        assertTrue(presenter.output.isSuccess());
        assertSame(recipe, presenter.output.getRecipe());
        assertNull(presenter.failureMessage);
    }

    @Test
    void reportsMissingRecipeAsLoadFailure() {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        RecordingPresenter presenter = new RecordingPresenter();

        new GetRecipeDetailsInteractor(gateway, presenter)
                .execute(new RecipeKey("test", "missing"));

        assertEquals(1, gateway.getDetailsCalls());
        assertNull(presenter.output);
        assertEquals("Unable to load recipe details. Please try again.", presenter.failureMessage);
    }

    @Test
    void rejectsMissingKeyWithoutCallingGateway() {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        RecordingPresenter presenter = new RecordingPresenter();
        GetRecipeDetailsInteractor interactor = new GetRecipeDetailsInteractor(gateway, presenter);

        interactor.execute(new GetRecipeDetailsInputData((RecipeKey) null));

        assertEquals("A valid recipe is required.", presenter.failureMessage);
        assertEquals(0, gateway.getDetailsCalls());
    }

    @Test
    void reportsNetworkAndParsingFailuresWithoutThrowing() {
        for (Exception failure : new Exception[]{
                new IOException("network unavailable"),
                new IllegalStateException("invalid response")}) {
            FakeRecipeGateway gateway = new FakeRecipeGateway();
            if (failure instanceof IOException) {
                gateway.failDetailsWith((IOException) failure);
            } else {
                gateway.failDetailsWith((RuntimeException) failure);
            }
            RecordingPresenter presenter = new RecordingPresenter();

            new GetRecipeDetailsInteractor(gateway, presenter)
                    .execute(new RecipeKey("test", "101"));

            assertNull(presenter.output);
            assertEquals("Unable to load recipe details. Please try again.", presenter.failureMessage);
            assertEquals(1, gateway.getDetailsCalls());
        }
    }

    private static Recipe recipe(String id, String name) {
        return new Recipe(
                new RecipeKey("test", id),
                name,
                "Simmer until tender.",
                List.of(new Ingredient("lentils", "1 cup")),
                "",
                "Curry",
                "Indian");
    }

    private static final class RecordingPresenter implements GetRecipeDetailsOutputBoundary {
        private GetRecipeDetailsOutputData output;
        private String failureMessage;

        @Override
        public void prepareSuccessView(GetRecipeDetailsOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failureMessage = errorMessage;
        }
    }
}