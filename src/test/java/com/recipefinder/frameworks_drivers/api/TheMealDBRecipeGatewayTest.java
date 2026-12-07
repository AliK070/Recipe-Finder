package com.recipefinder.frameworks_drivers.api;

import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.Recipe;
import com.recipefinder.entities.RecipeKey;
import com.recipefinder.entities.RecipeSummary;
import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBClient;
import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBMapper;
import com.recipefinder.frameworks_drivers.api.themealdb.TheMealDBRecipeGateway;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TheMealDBRecipeGatewayTest {
    private static final String PROVIDER = TheMealDBMapper.PROVIDER;

    private final AtomicReference<String> responseBody =
            new AtomicReference<>("{\"meals\":[]}");
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final List<String> requestPaths = new CopyOnWriteArrayList<>();

    private HttpServer server;
    private TheMealDBRecipeGateway gateway;

    @BeforeEach
    void startLocalServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPaths.add(exchange.getRequestURI().toString());
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), body.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();

        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        gateway = new TheMealDBRecipeGateway(
                new TheMealDBClient(baseUrl), new TheMealDBMapper());
    }

    @AfterEach
    void stopLocalServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void searchRecipesMapsResultsAndEncodesQuery() throws IOException {
        responseBody.set("{\"meals\":["
                + "{\"idMeal\":\"52772\",\"strMeal\":\"Chicken {sweet & sour}\","
                + "\"strCategory\":\"Chicken\",\"strArea\":\"Japanese\","
                + "\"strMealThumb\":\"https://example.test/chicken.jpg\"},"
                + "{\"strMeal\":\"Recipe without an ID\"}]}");

        List<RecipeSummary> results = gateway.searchRecipes("chicken & rice");

        assertEquals(1, results.size());
        RecipeSummary summary = results.get(0);
        assertEquals(new RecipeKey(PROVIDER, "52772"), summary.getKey());
        assertEquals("Chicken {sweet & sour}", summary.getName());
        assertEquals("Chicken", summary.getCategory());
        assertEquals("Japanese", summary.getCuisine());
        assertEquals("https://example.test/chicken.jpg", summary.getThumbnailUrl());
        assertEquals("/search.php?s=chicken+%26+rice", requestPaths.get(0));
        assertThrows(UnsupportedOperationException.class, results::clear);
    }

    @Test
    void getRecipeDetailsMapsInstructionsAndNonBlankIngredients() throws IOException {
        responseBody.set("{\"meals\":[{\"idMeal\":\"52772\","
                + "\"strMeal\":\"Chicken Teriyaki\","
                + "\"strInstructions\":\"Mix {gently} and serve.\","
                + "\"strMealThumb\":\"https://example.test/chicken.jpg\","
                + "\"strCategory\":\"Chicken\",\"strArea\":\"Japanese\","
                + "\"strIngredient1\":\" Chicken \",\"strMeasure1\":\" 1 cup \","
                + "\"strIngredient2\":\"  \",\"strMeasure2\":\"discarded\","
                + "\"strIngredient20\":\" Ginger \",\"strMeasure20\":\" 1 tsp \"}]}");

        Recipe recipe = gateway.getRecipeDetails(new RecipeKey(PROVIDER, "52772"));

        assertEquals(new RecipeKey(PROVIDER, "52772"), recipe.getKey());
        assertEquals("Chicken Teriyaki", recipe.getName());
        assertEquals("Mix {gently} and serve.", recipe.getInstructions());
        assertEquals("Chicken", recipe.getCategory());
        assertEquals("Japanese", recipe.getCuisine());
        assertEquals("https://example.test/chicken.jpg", recipe.getThumbnailUrl());
        assertEquals(List.of(
                new Ingredient("Chicken", "1 cup"),
                new Ingredient("Ginger", "1 tsp")), recipe.getIngredients());
        assertEquals("/lookup.php?i=52772", requestPaths.get(0));
    }

    @Test
    void getRecipeDetailsRejectsKeysFromAnotherProviderWithoutRequest() {
        IOException exception = assertThrows(IOException.class,
                () -> gateway.getRecipeDetails(new RecipeKey("other-provider", "52772")));

        assertTrue(exception.getMessage().contains("unsupported provider"));
        assertTrue(requestPaths.isEmpty());
    }

    @Test
    void getRecipeDetailsRejectsMissingKeyWithoutRequest() {
        IOException exception = assertThrows(IOException.class,
                () -> gateway.getRecipeDetails(null));

        assertEquals("Recipe key is missing", exception.getMessage());
        assertTrue(requestPaths.isEmpty());
    }

    @Test
    void getRecipeDetailsReportsMissingRecipe() {
        responseBody.set("{\"meals\":null}");

        IOException exception = assertThrows(IOException.class,
                () -> gateway.getRecipeDetails(new RecipeKey(PROVIDER, "missing")));

        assertEquals("Recipe not found", exception.getMessage());
    }

    @Test
    void searchRecipesReportsHttpFailures() {
        responseStatus.set(503);

        IOException exception = assertThrows(IOException.class,
                () -> gateway.searchRecipes("soup"));

        assertEquals("TheMealDB returned HTTP 503", exception.getMessage());
    }

    @Test
    void searchRecipesReturnsEmptyForBlankQueryWithoutRequest() throws IOException {
        assertTrue(gateway.searchRecipes("  ").isEmpty());
        assertTrue(requestPaths.isEmpty());
    }
}
