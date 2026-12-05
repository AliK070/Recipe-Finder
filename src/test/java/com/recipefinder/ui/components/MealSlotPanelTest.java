package com.recipefinder.ui.components;

import com.recipefinder.entities.RecipeKey;
import com.recipefinder.usecases.mealplan.common.PlannedDinnerData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests navigation without loading recipe details. */
class MealSlotPanelTest {

    private static final LocalDate MONDAY =
            LocalDate.of(2026, 11, 30);

    private static final RecipeKey KEY =
            new RecipeKey("themealdb", "52795");

    private static final PlannedDinnerData DINNER =
            new PlannedDinnerData(
                    MONDAY,
                    "themealdb",
                    "52795",
                    2);

    private MealSlotPanel panel;
    private List<RecipeKey> opened;
    private AtomicReference<LocalDate> selectedDate;

    @BeforeEach
    void setUp() throws Exception {
        opened = new ArrayList<>();
        selectedDate = new AtomicReference<>();

        onUiThread(() -> {
            panel = new MealSlotPanel(selectedDate::set);
            panel.setOnRecipeRequested(opened::add);
        });
    }

    @Test
    void viewRecipeButtonPassesTheAssignedRecipeKey()
            throws Exception {

        onUiThread(() -> {
            panel.showSlot(
                    MONDAY, DINNER, true, false, false);

            assertTrue(button("View recipe").isEnabled());

            button("View recipe").doClick(0);

            assertEquals(List.of(KEY), opened);
            assertNull(selectedDate.get());
        });
    }

    @Test
    void clickingTheRecipeNameOrPhotoRequestsTheSameRecipe()
            throws Exception {

        onUiThread(() -> {
            panel.showSlot(
                    MONDAY, DINNER, true, false, false);

            clickRecipeNameAndPhoto();

            assertEquals(List.of(KEY, KEY), opened);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"empty", "unloaded", "busy"})
    void unavailableSlotsCannotOpenARecipe(String state)
            throws Exception {

        onUiThread(() -> {
            panel.showSlot(
                    MONDAY,
                    state.equals("empty") ? null : DINNER,
                    !state.equals("unloaded"),
                    false,
                    state.equals("busy"));

            assertFalse(button("View recipe").isEnabled());

            button("View recipe").doClick(0);
            clickRecipeNameAndPhoto();

            assertTrue(opened.isEmpty());
        });
    }

    @Test
    void replacingDinnerUpdatesTheNavigationTarget()
            throws Exception {

        onUiThread(() -> {
            panel.showSlot(
                    MONDAY, DINNER, true, false, false);

            PlannedDinnerData replacement =
                    new PlannedDinnerData(
                            MONDAY,
                            "themealdb",
                            "52804",
                            3);

            panel.showSlot(
                    MONDAY, replacement, true, false, false);

            button("View recipe").doClick(0);

            assertEquals(
                    List.of(new RecipeKey("themealdb", "52804")),
                    opened);
        });
    }

    @Test
    void clearingDinnerRemovesThePreviousNavigationTarget()
            throws Exception {

        onUiThread(() -> {
            panel.showSlot(
                    MONDAY, DINNER, true, false, false);

            panel.showSlot(
                    MONDAY, null, true, false, false);

            button("View recipe").doClick(0);
            clickRecipeNameAndPhoto();

            assertFalse(button("View recipe").isEnabled());
            assertTrue(opened.isEmpty());
        });
    }

    @Test
    void selectingADayDoesNotOpenItsRecipe()
            throws Exception {

        onUiThread(() -> {
            panel.showSlot(
                    MONDAY, DINNER, true, false, false);

            button("Select day").doClick(0);

            assertEquals(MONDAY, selectedDate.get());
            assertTrue(opened.isEmpty());
        });
    }

    private void clickRecipeNameAndPhoto() {
        for (Component component : componentsIn(panel)) {
            if (component instanceof JTextArea
                    || component instanceof JLabel label
                    && label.getHorizontalAlignment()
                    == JLabel.CENTER) {

                component.dispatchEvent(new MouseEvent(
                        component,
                        MouseEvent.MOUSE_CLICKED,
                        0L,
                        0,
                        2,
                        2,
                        1,
                        false,
                        MouseEvent.BUTTON1));
            }
        }
    }

    private JButton button(String text) {
        for (Component component : componentsIn(panel)) {
            if (component instanceof JButton candidate
                    && text.equals(candidate.getText())) {

                return candidate;
            }
        }

        throw new AssertionError("Button not found: " + text);
    }

    private static List<Component> componentsIn(
            Container parent) {

        List<Component> result = new ArrayList<>();

        for (Component child : parent.getComponents()) {
            result.add(child);

            if (child instanceof Container nested) {
                result.addAll(componentsIn(nested));
            }
        }

        return result;
    }

    private static void onUiThread(Runnable action)
            throws Exception {

        SwingUtilities.invokeAndWait(action);
    }
}