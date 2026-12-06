package com.recipefinder.usecases.search;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.testutils.FakeRecipeGateway;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInputData;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesInteractor;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesOutputBoundary;
import com.recipefinder.usecases.search.searchrecipes.SearchRecipesOutputData;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchRecipesInteractorTest {

    @Test
    void trimsQueryAndPresentsGatewayResults() {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        RecipeSummary recipe = summary("42", "Tomato soup");
        gateway.setSearchResults(List.of(recipe));
        RecordingPresenter presenter = new RecordingPresenter();

        new SearchRecipesInteractor(gateway, presenter).execute("  tomato  ");

        assertEquals("tomato", gateway.getLastSearchQuery());
        assertEquals(1, gateway.getSearchCalls());
        assertTrue(presenter.output.isSuccess());
        assertEquals(List.of(recipe), presenter.output.getRecipes());
        assertNull(presenter.failureMessage);
    }

    @Test
    void treatsEmptySearchResultsAsSuccessful() {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        RecordingPresenter presenter = new RecordingPresenter();

        new SearchRecipesInteractor(gateway, presenter).execute("unknown dish");

        assertTrue(presenter.output.isSuccess());
        assertTrue(presenter.output.getRecipes().isEmpty());
        assertNull(presenter.failureMessage);
    }

    @Test
    void rejectsMissingOrBlankQueriesWithoutCallingGateway() {
        for (String query : new String[]{null, "", "   ", "\t\n"}) {
            FakeRecipeGateway gateway = new FakeRecipeGateway();
            RecordingPresenter presenter = new RecordingPresenter();

            new SearchRecipesInteractor(gateway, presenter).execute(query);

            assertNull(presenter.output);
            assertEquals("Enter a recipe name to search.", presenter.failureMessage);
            assertEquals(0, gateway.getSearchCalls());
        }
    }

    @Test
    void rejectsNullInputDataWithoutCallingGateway() {
        FakeRecipeGateway gateway = new FakeRecipeGateway();
        RecordingPresenter presenter = new RecordingPresenter();

        new SearchRecipesInteractor(gateway, presenter).execute((SearchRecipesInputData) null);

        assertEquals("Enter a recipe name to search.", presenter.failureMessage);
        assertEquals(0, gateway.getSearchCalls());
    }

    @Test
    void reportsNetworkAndParsingFailuresWithoutThrowing() {
        // Checked failure models transport errors; runtime failure models malformed response data.
        for (Exception failure : new Exception[]{
                new IOException("network unavailable"),
                new IllegalArgumentException("malformed response")}) {
            FakeRecipeGateway gateway = new FakeRecipeGateway();
            if (failure instanceof IOException) {
                gateway.failSearchWith((IOException) failure);
            } else {
                gateway.failSearchWith((RuntimeException) failure);
            }
            RecordingPresenter presenter = new RecordingPresenter();

            new SearchRecipesInteractor(gateway, presenter).execute("soup");

            assertNull(presenter.output);
            assertEquals("Unable to search recipes. Please try again.", presenter.failureMessage);
            assertEquals(1, gateway.getSearchCalls());
        }
    }

    private static RecipeSummary summary(String id, String name) {
        return new RecipeSummary(new RecipeKey("test", id), name, "Soup", "French", "");
    }

    private static final class RecordingPresenter implements SearchRecipesOutputBoundary {
        private SearchRecipesOutputData output;
        private String failureMessage;

        @Override
        public void prepareSuccessView(SearchRecipesOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failureMessage = errorMessage;
        }
    }
}