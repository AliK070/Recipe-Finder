package com.recipefinder.ui.views;

import com.recipefinder.entities.Allergen;
import com.recipefinder.entities.DietaryType;
import com.recipefinder.entities.FoodPreferences;
import com.recipefinder.entities.Ingredient;
import com.recipefinder.entities.UserId;
import com.recipefinder.interface_adapters.controllers.LoadPreferencesController;
import com.recipefinder.interface_adapters.controllers.UpdatePreferencesController;
import com.recipefinder.interface_adapters.presenters.LoadPreferencesPresenter;
import com.recipefinder.interface_adapters.presenters.UpdatePreferencesPresenter;
import com.recipefinder.interface_adapters.viewmodels.PreferencesViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Form for loading and updating an account's food preferences. */
public final class PreferencesView extends JPanel {
    private static final List<String> CUISINE_OPTIONS = List.of(
            "Afghan", "Albanian", "Algerian", "American", "Andorran", "Angolan",
            "Argentine", "Armenian", "Australian", "Austrian", "Azerbaijani",
            "Bahraini", "Bangladeshi", "Belgian", "Brazilian", "British", "Bulgarian",
            "Cambodian", "Canadian", "Chinese", "Croatian", "Cuban", "Czech", "Danish",
            "Dutch", "Egyptian", "Filipino", "Finnish", "French", "Georgian", "German",
            "Greek", "Hungarian", "Indian", "Indonesian", "Iranian", "Iraqi", "Irish",
            "Israeli", "Italian", "Jamaican", "Japanese", "Kenyan", "Malaysian", "Mexican",
            "Moroccan", "Nepalese", "Nigerian", "Norwegian", "Pakistani", "Palestinian",
            "Peruvian", "Polish", "Portuguese", "Romanian", "Russian", "Saudi Arabian",
            "South African", "South Korean", "Spanish", "Sri Lankan", "Swedish", "Swiss",
            "Syrian", "Thai", "Tunisian", "Turkish", "Ukrainian", "Emirati", "Vietnamese");
    private static final List<String> CATEGORY_OPTIONS = List.of(
            "Beef", "Breakfast", "Chicken", "Dessert", "Goat", "Lamb", "Miscellaneous",
            "Pasta", "Pork", "Seafood", "Side", "Starter", "Vegan", "Vegetarian");

    private final UserId userId;
    private final LoadPreferencesController loadController;
    private final LoadPreferencesPresenter loadPresenter;
    private final UpdatePreferencesController updateController;
    private final UpdatePreferencesPresenter updatePresenter;

    private final JComboBox<DietaryType> dietaryTypeBox = new JComboBox<>(DietaryType.values());
    private final Map<Allergen, JCheckBox> allergenBoxes = new EnumMap<>(Allergen.class);
    private final JTextField excludedIngredientsField = new JTextField(24);
    private final JTextField cuisineSearchField = new JTextField(24);
    private final JTextField categorySearchField = new JTextField(24);
    private final Map<String, JCheckBox> cuisineBoxes = new LinkedHashMap<>();
    private final Map<String, JCheckBox> categoryBoxes = new LinkedHashMap<>();
    private final JPanel cuisineChoicesPanel = new JPanel(new GridLayout(0, 2, 6, 4));
    private final JPanel categoryChoicesPanel = new JPanel(new GridLayout(0, 2, 6, 4));
    private final JLabel messageLabel = new JLabel(" ");

    public PreferencesView(
            UserId userId,
            LoadPreferencesController loadController,
            LoadPreferencesPresenter loadPresenter,
            UpdatePreferencesController updateController,
            UpdatePreferencesPresenter updatePresenter) {
        this.userId = Objects.requireNonNull(userId, "userId");
        this.loadController = Objects.requireNonNull(loadController, "loadController");
        this.loadPresenter = Objects.requireNonNull(loadPresenter, "loadPresenter");
        this.updateController = Objects.requireNonNull(updateController, "updateController");
        this.updatePresenter = Objects.requireNonNull(updatePresenter, "updatePresenter");

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(new JLabel("Food preferences"), BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(createDietaryTypePanel());
        form.add(createAllergenPanel());
        form.add(createTextFieldPanel("Ingredients to exclude (comma-separated):", excludedIngredientsField));
        form.add(createMultiSelectPanel("Preferred cuisines / regions", CUISINE_OPTIONS,
                cuisineBoxes, cuisineChoicesPanel, cuisineSearchField));
        form.add(createMultiSelectPanel("Preferred categories", CATEGORY_OPTIONS,
                categoryBoxes, categoryChoicesPanel, categorySearchField));
        add(new JScrollPane(form), BorderLayout.CENTER);

        JButton loadButton = new JButton("Load saved preferences");
        loadButton.addActionListener(event -> loadPreferences());
        JButton updateButton = new JButton("Save preferences");
        updateButton.addActionListener(event -> savePreferences());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(loadButton);
        actions.add(updateButton);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(actions, BorderLayout.NORTH);
        footer.add(messageLabel, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        loadPreferences();
    }

    private JPanel createDietaryTypePanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.add(new JLabel("Dietary type:"));
        panel.add(dietaryTypeBox);
        return panel;
    }

    private JPanel createAllergenPanel() {
        JPanel section = new JPanel(new BorderLayout(4, 4));
        section.setBorder(BorderFactory.createTitledBorder("Allergens to exclude"));
        JPanel boxesPanel = new JPanel(new GridLayout(0, 3, 6, 4));
        for (Allergen allergen : Allergen.values()) {
            JCheckBox box = new JCheckBox(formatLabel(allergen.name()));
            allergenBoxes.put(allergen, box);
            boxesPanel.add(box);
        }
        section.add(boxesPanel, BorderLayout.CENTER);
        return section;
    }

    private static JPanel createTextFieldPanel(String labelText, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.add(new JLabel(labelText), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMultiSelectPanel(
            String title,
            List<String> options,
            Map<String, JCheckBox> choices,
            JPanel choicesPanel,
            JTextField searchField) {
        addMissingChoices(options, choices, choicesPanel);

        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        JPanel searchPanel = new JPanel(new BorderLayout(4, 4));
        searchPanel.add(new JLabel("Search " + title.toLowerCase() + ":"), BorderLayout.NORTH);
        searchPanel.add(searchField, BorderLayout.CENTER);
        panel.add(searchPanel, BorderLayout.NORTH);
        panel.add(choicesPanel, BorderLayout.CENTER);
        addSearchListener(searchField, choices, choicesPanel);
        filterChoices(searchField.getText(), choices, choicesPanel);
        return panel;
    }

    private static void addSearchListener(
            JTextField searchField, Map<String, JCheckBox> choices, JPanel choicesPanel) {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                filterChoices(searchField.getText(), choices, choicesPanel);
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                filterChoices(searchField.getText(), choices, choicesPanel);
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                filterChoices(searchField.getText(), choices, choicesPanel);
            }
        });
    }

    private static void filterChoices(
            String query, Map<String, JCheckBox> choices, JPanel choicesPanel) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase();
        choicesPanel.removeAll();
        choices.entrySet().stream()
                .filter(entry -> entry.getKey().toLowerCase().contains(normalizedQuery))
                .forEach(entry -> choicesPanel.add(entry.getValue()));
        choicesPanel.revalidate();
        choicesPanel.repaint();
    }

    private void loadPreferences() {
        loadController.loadPreferences(userId);
        PreferencesViewModel viewModel = loadPresenter.getViewModel();
        showMessage(viewModel.success(), viewModel.message());
        if (viewModel.success() && viewModel.preferences() != null) {
            displayPreferences(viewModel.preferences());
        }
    }

    private void savePreferences() {
        DietaryType dietaryType = (DietaryType) dietaryTypeBox.getSelectedItem();
        FoodPreferences preferences = new FoodPreferences(
                dietaryType,
                selectedAllergens(),
                parseIngredients(excludedIngredientsField.getText()),
                selectedValues(cuisineBoxes),
                selectedValues(categoryBoxes));

        updateController.updatePreferences(userId, preferences);
        PreferencesViewModel viewModel = updatePresenter.getViewModel();
        showMessage(viewModel.success(), viewModel.message());
        if (viewModel.success() && viewModel.preferences() != null) {
            displayPreferences(viewModel.preferences());
        }
    }

    private Set<Allergen> selectedAllergens() {
        return allergenBoxes.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Set<String> selectedValues(Map<String, JCheckBox> choices) {
        return choices.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void displayPreferences(FoodPreferences preferences) {
        dietaryTypeBox.setSelectedItem(preferences.dietaryType());
        for (Map.Entry<Allergen, JCheckBox> entry : allergenBoxes.entrySet()) {
            entry.getValue().setSelected(preferences.excludedAllergens().contains(entry.getKey()));
        }
        excludedIngredientsField.setText(preferences.excludedIngredients().stream()
                .map(Ingredient::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.joining(", ")));
        displaySelectedValues(cuisineBoxes, cuisineChoicesPanel, cuisineSearchField,
                preferences.preferredCuisines());
        displaySelectedValues(categoryBoxes, categoryChoicesPanel, categorySearchField,
                preferences.preferredCategories());
    }

    private static void displaySelectedValues(
            Map<String, JCheckBox> choices,
            JPanel choicesPanel,
            JTextField searchField,
            Set<String> selectedValues) {
        addMissingChoices(selectedValues, choices, choicesPanel);
        choices.forEach((value, checkBox) -> checkBox.setSelected(selectedValues.contains(value)));
        filterChoices(searchField.getText(), choices, choicesPanel);
    }

    private static void addMissingChoices(
            Iterable<String> values,
            Map<String, JCheckBox> choices,
            JPanel choicesPanel) {
        for (String value : values) {
            choices.computeIfAbsent(value, option -> {
                JCheckBox checkBox = new JCheckBox(option);
                return checkBox;
            });
        }
        choicesPanel.revalidate();
        choicesPanel.repaint();
    }

    private void showMessage(boolean success, String message) {
        messageLabel.setText(message == null || message.isBlank() ? " " : message);
        messageLabel.setForeground(success ? new Color(0, 110, 40) : Color.RED);
    }

    private static Set<Ingredient> parseIngredients(String text) {
        return Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Ingredient::new)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String formatLabel(String value) {
        return Arrays.stream(value.toLowerCase().split("_"))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }
}
