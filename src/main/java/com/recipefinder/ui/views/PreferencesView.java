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
import com.recipefinder.ui.UiTheme;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.TitledBorder;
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
    private static final Map<String, String> CUISINE_COUNTRY_CODES = Map.ofEntries(
            Map.entry("Afghan", "AF"), Map.entry("Albanian", "AL"), Map.entry("Algerian", "DZ"),
            Map.entry("American", "US"), Map.entry("Andorran", "AD"), Map.entry("Angolan", "AO"),
            Map.entry("Argentine", "AR"), Map.entry("Armenian", "AM"), Map.entry("Australian", "AU"),
            Map.entry("Austrian", "AT"), Map.entry("Azerbaijani", "AZ"), Map.entry("Bahraini", "BH"),
            Map.entry("Bangladeshi", "BD"), Map.entry("Belgian", "BE"), Map.entry("Brazilian", "BR"),
            Map.entry("British", "GB"), Map.entry("Bulgarian", "BG"), Map.entry("Cambodian", "KH"),
            Map.entry("Canadian", "CA"), Map.entry("Chinese", "CN"), Map.entry("Croatian", "HR"),
            Map.entry("Cuban", "CU"), Map.entry("Czech", "CZ"), Map.entry("Danish", "DK"),
            Map.entry("Dutch", "NL"), Map.entry("Egyptian", "EG"), Map.entry("Filipino", "PH"),
            Map.entry("Finnish", "FI"), Map.entry("French", "FR"), Map.entry("Georgian", "GE"),
            Map.entry("German", "DE"), Map.entry("Greek", "GR"), Map.entry("Hungarian", "HU"),
            Map.entry("Indian", "IN"), Map.entry("Indonesian", "ID"), Map.entry("Iranian", "IR"),
            Map.entry("Iraqi", "IQ"), Map.entry("Irish", "IE"), Map.entry("Israeli", "IL"),
            Map.entry("Italian", "IT"), Map.entry("Jamaican", "JM"), Map.entry("Japanese", "JP"),
            Map.entry("Kenyan", "KE"), Map.entry("Malaysian", "MY"), Map.entry("Mexican", "MX"),
            Map.entry("Moroccan", "MA"), Map.entry("Nepalese", "NP"), Map.entry("Nigerian", "NG"),
            Map.entry("Norwegian", "NO"), Map.entry("Pakistani", "PK"), Map.entry("Palestinian", "PS"),
            Map.entry("Peruvian", "PE"), Map.entry("Polish", "PL"), Map.entry("Portuguese", "PT"),
            Map.entry("Romanian", "RO"), Map.entry("Russian", "RU"), Map.entry("Saudi Arabian", "SA"),
            Map.entry("South African", "ZA"), Map.entry("South Korean", "KR"), Map.entry("Spanish", "ES"),
            Map.entry("Sri Lankan", "LK"), Map.entry("Swedish", "SE"), Map.entry("Swiss", "CH"),
            Map.entry("Syrian", "SY"), Map.entry("Thai", "TH"), Map.entry("Tunisian", "TN"),
            Map.entry("Turkish", "TR"), Map.entry("Ukrainian", "UA"), Map.entry("Emirati", "AE"),
            Map.entry("Vietnamese", "VN"));
    private static final List<String> INGREDIENT_SUGGESTIONS = List.of(
            "almond", "apple", "avocado", "basil", "beef", "bell pepper", "black pepper",
            "broccoli", "butter", "carrot", "cheddar cheese", "chicken", "chickpeas", "chili",
            "cilantro", "cinnamon", "coconut milk", "corn", "cumin", "egg", "feta cheese",
            "fish", "flour", "garlic", "ginger", "green onion", "ground beef", "honey",
            "lemon", "lettuce", "lime", "milk", "mushroom", "mustard", "olive oil", "onion",
            "oregano", "pasta", "parsley", "peanut", "peas", "pork", "potato", "rice", "salmon",
            "sesame", "shrimp", "soy sauce", "spinach", "sugar", "sweet potato", "thyme",
            "tofu", "tomato", "tuna", "turkey", "yogurt");

    private final UserId userId;
    private final LoadPreferencesController loadController;
    private final LoadPreferencesPresenter loadPresenter;
    private final UpdatePreferencesController updateController;
    private final UpdatePreferencesPresenter updatePresenter;

    private final JComboBox<DietaryType> dietaryTypeBox = new JComboBox<>(DietaryType.values());
    private final Map<Allergen, JCheckBox> allergenBoxes = new EnumMap<>(Allergen.class);
    private final JTextField ingredientSearchField = new JTextField(24);
    private final JPanel ingredientSuggestionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
    private final JPanel selectedIngredientsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
    private final Set<String> excludedIngredientNames = new LinkedHashSet<>();
    private final JTextField cuisineSearchField = new JTextField(24);
    private final JTextField categorySearchField = new JTextField(24);
    private final Map<String, JCheckBox> cuisineBoxes = new LinkedHashMap<>();
    private final Map<String, JPanel> cuisineChoiceRows = new LinkedHashMap<>();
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

        UiTheme.stylePage(this);
        UiTheme.styleInput(ingredientSearchField);
        UiTheme.styleInput(cuisineSearchField);
        UiTheme.styleInput(categorySearchField);
        dietaryTypeBox.setBackground(UiTheme.SURFACE);
        ingredientSearchField.setToolTipText("Search ingredients");
        ingredientSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateIngredientSuggestions(); }
            @Override public void removeUpdate(DocumentEvent event) { updateIngredientSuggestions(); }
            @Override public void changedUpdate(DocumentEvent event) { updateIngredientSuggestions(); }
        });

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel title = new JLabel("Food preferences");
        UiTheme.styleHeading(title);
        JLabel subtitle = new JLabel("Choose what to include or avoid in your meal ideas.");
        subtitle.setForeground(UiTheme.MUTED);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(title);
        heading.add(Box.createVerticalStrut(3));
        heading.add(subtitle);
        add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(createDietaryTypePanel());
        form.add(createAllergenPanel());
        form.add(createIngredientsPanel());
        form.add(createMultiSelectPanel("Preferred cuisines / regions", CUISINE_OPTIONS,
                cuisineBoxes, cuisineChoicesPanel, cuisineSearchField));
        form.add(createMultiSelectPanel("Preferred categories", CATEGORY_OPTIONS,
                categoryBoxes, categoryChoicesPanel, categorySearchField));
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getViewport().setBackground(UiTheme.PAGE);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(formScroll, BorderLayout.CENTER);

        JButton loadButton = new JButton("Load saved preferences");
        loadButton.addActionListener(event -> loadPreferences());
        JButton updateButton = new JButton("Save preferences");
        UiTheme.stylePrimaryButton(updateButton);
        UiTheme.styleSecondaryButton(loadButton);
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
        styleSection(panel, "Dietary type");
        panel.add(new JLabel("Dietary type:"));
        panel.add(dietaryTypeBox);
        return panel;
    }

    private JPanel createAllergenPanel() {
        JPanel section = new JPanel(new BorderLayout(4, 4));
        styleSection(section, "Allergens to exclude");
        JPanel boxesPanel = new JPanel(new GridLayout(0, 3, 6, 4));
        boxesPanel.setOpaque(false);
        for (Allergen allergen : Allergen.values()) {
            JCheckBox box = new JCheckBox(formatLabel(allergen.name()));
            allergenBoxes.put(allergen, box);
            boxesPanel.add(box);
        }
        section.add(boxesPanel, BorderLayout.CENTER);
        return section;
    }

    private JPanel createIngredientsPanel() {
        JPanel section = new JPanel(new BorderLayout(4, 4));
        styleSection(section, "Ingredients to exclude");
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        ingredientSuggestionsPanel.setOpaque(false);
        selectedIngredientsPanel.setOpaque(false);
        content.add(ingredientSearchField);
        content.add(ingredientSuggestionsPanel);
        content.add(selectedIngredientsPanel);
        section.add(content, BorderLayout.CENTER);
        renderSelectedIngredients();
        return section;
    }

    private JPanel createMultiSelectPanel(
            String title,
            List<String> options,
            Map<String, JCheckBox> choices,
            JPanel choicesPanel,
            JTextField searchField) {
        addMissingChoices(options, choices, choicesPanel, choices == cuisineBoxes);

        JPanel panel = new JPanel(new BorderLayout(4, 4));
        styleSection(panel, title);
        JPanel searchPanel = new JPanel(new BorderLayout(4, 4));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Search " + title.toLowerCase() + ":"), BorderLayout.NORTH);
        searchPanel.add(searchField, BorderLayout.CENTER);
        panel.add(searchPanel, BorderLayout.NORTH);
        choicesPanel.setOpaque(false);
        panel.add(choicesPanel, BorderLayout.CENTER);
        addSearchListener(searchField, choices, choicesPanel, choices == cuisineBoxes);
        filterChoices(searchField.getText(), choices, choicesPanel, choices == cuisineBoxes);
        return panel;
    }

    private void addSearchListener(
            JTextField searchField, Map<String, JCheckBox> choices, JPanel choicesPanel, boolean cuisines) {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                filterChoices(searchField.getText(), choices, choicesPanel, cuisines);
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                filterChoices(searchField.getText(), choices, choicesPanel, cuisines);
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                filterChoices(searchField.getText(), choices, choicesPanel, cuisines);
            }
        });
    }

    private void filterChoices(
            String query, Map<String, JCheckBox> choices, JPanel choicesPanel, boolean cuisines) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase();
        choicesPanel.removeAll();
        choices.entrySet().stream()
                .filter(entry -> entry.getKey().toLowerCase().contains(normalizedQuery))
                .forEach(entry -> {
                    JPanel row = cuisines ? cuisineChoiceRows.get(entry.getKey()) : null;
                    choicesPanel.add(row == null ? entry.getValue() : row);
                });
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
                selectedIngredients(),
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
        excludedIngredientNames.clear();
        preferences.excludedIngredients().stream()
                .map(Ingredient::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(excludedIngredientNames::add);
        ingredientSearchField.setText("");
        renderSelectedIngredients();
        displaySelectedValues(cuisineBoxes, cuisineChoicesPanel, cuisineSearchField,
                preferences.preferredCuisines());
        displaySelectedValues(categoryBoxes, categoryChoicesPanel, categorySearchField,
                preferences.preferredCategories());
    }

    private void displaySelectedValues(
            Map<String, JCheckBox> choices,
            JPanel choicesPanel,
            JTextField searchField,
            Set<String> selectedValues) {
        addMissingChoices(selectedValues, choices, choicesPanel, choices == cuisineBoxes);
        choices.forEach((value, checkBox) -> checkBox.setSelected(selectedValues.contains(value)));
        filterChoices(searchField.getText(), choices, choicesPanel, choices == cuisineBoxes);
    }

    private void addMissingChoices(
            Iterable<String> values,
            Map<String, JCheckBox> choices,
            JPanel choicesPanel,
            boolean cuisines) {
        for (String value : values) {
            choices.computeIfAbsent(value, option -> {
                JCheckBox checkBox = new JCheckBox(option);
                if (choices == categoryBoxes) {
                    styleCategoryChoice(checkBox);
                }
                String countryCode = cuisines ? CUISINE_COUNTRY_CODES.get(option) : null;
                if (countryCode != null) {
                    JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
                    row.setOpaque(false);
                    JLabel flag = new JLabel(countryFlag(countryCode));
                    flag.setFont(new Font("Apple Color Emoji", Font.PLAIN, 16));
                    flag.setToolTipText("Country code: " + countryCode);
                    row.add(flag);
                    row.add(checkBox);
                    cuisineChoiceRows.put(option, row);
                    checkBox.setToolTipText("Cuisine from " + CUISINE_COUNTRY_CODES.get(option));
                }
                return checkBox;
            });
        }
        choicesPanel.revalidate();
        choicesPanel.repaint();
    }

    private static void styleSection(JPanel panel, String title) {
        TitledBorder titleBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1, true), title);
        titleBorder.setTitleColor(UiTheme.ACCENT_DARK);
        titleBorder.setTitleFont(new Font(Font.DIALOG, Font.BOLD, 13));
        panel.setBackground(UiTheme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                titleBorder, BorderFactory.createEmptyBorder(8, 8, 10, 8)));
    }

    private static void styleCategoryChoice(JCheckBox choice) {
        choice.setOpaque(true);
        choice.setFocusPainted(false);
        choice.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        choice.addItemListener(event -> updateCategoryChoiceStyle(choice));
        updateCategoryChoiceStyle(choice);
    }

    private static void updateCategoryChoiceStyle(JCheckBox choice) {
        boolean selected = choice.isSelected();
        choice.setBackground(selected ? UiTheme.SELECTION : UiTheme.SURFACE);
        choice.setForeground(selected ? UiTheme.ACCENT_DARK : UiTheme.INK);
        choice.setFont(choice.getFont().deriveFont(
                selected ? Font.BOLD : Font.PLAIN));
        choice.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        selected ? UiTheme.ACCENT : UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
    }

    private void showMessage(boolean success, String message) {
        messageLabel.setText(message == null || message.isBlank() ? " " : message);
        messageLabel.setForeground(success ? UiTheme.SUCCESS : UiTheme.ERROR);
    }

    private Set<Ingredient> selectedIngredients() {
        return excludedIngredientNames.stream()
                .map(Ingredient::new)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String formatLabel(String value) {
        return Arrays.stream(value.toLowerCase().split("_"))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    private void updateIngredientSuggestions() {
        String query = ingredientSearchField.getText().trim().toLowerCase(Locale.ROOT);
        ingredientSuggestionsPanel.removeAll();
        if (query.length() < 2) {
            ingredientSuggestionsPanel.revalidate();
            ingredientSuggestionsPanel.repaint();
            return;
        }
        INGREDIENT_SUGGESTIONS.stream()
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(query))
                .limit(8)
                .forEach(value -> {
                    if (!containsIngredient(value)) {
                        JButton suggestion = new JButton(value);
                        UiTheme.styleSecondaryButton(suggestion);
                        suggestion.setFocusable(false);
                        suggestion.addActionListener(event -> addExcludedIngredient(value));
                        ingredientSuggestionsPanel.add(suggestion);
                    }
                });
        ingredientSuggestionsPanel.revalidate();
        ingredientSuggestionsPanel.repaint();
    }

    private boolean containsIngredient(String ingredient) {
        return excludedIngredientNames.stream().anyMatch(
                selected -> selected.equalsIgnoreCase(ingredient));
    }

    private void addExcludedIngredient(String ingredient) {
        if (!containsIngredient(ingredient)) {
            excludedIngredientNames.add(ingredient);
            renderSelectedIngredients();
        }
        ingredientSearchField.setText("");
        ingredientSearchField.requestFocusInWindow();
    }

    private void removeExcludedIngredient(String ingredient) {
        excludedIngredientNames.removeIf(selected -> selected.equalsIgnoreCase(ingredient));
        renderSelectedIngredients();
        ingredientSearchField.requestFocusInWindow();
    }

    private void renderSelectedIngredients() {
        selectedIngredientsPanel.removeAll();
        excludedIngredientNames.stream().sorted(String.CASE_INSENSITIVE_ORDER).forEach(ingredient -> {
            JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            chip.setBackground(UiTheme.SURFACE);
            chip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                    BorderFactory.createEmptyBorder(2, 5, 2, 3)));
            chip.add(new JLabel(ingredient));
            JButton remove = new JButton("×");
            UiTheme.styleSecondaryButton(remove);
            remove.setFocusable(false);
            remove.setToolTipText("Remove " + ingredient);
            remove.addActionListener(event -> removeExcludedIngredient(ingredient));
            chip.add(remove);
            selectedIngredientsPanel.add(chip);
        });
        selectedIngredientsPanel.revalidate();
        selectedIngredientsPanel.repaint();
    }

    private static String countryFlag(String countryCode) {
        int firstCodePoint = 0x1F1E6 + countryCode.charAt(0) - 'A';
        int secondCodePoint = 0x1F1E6 + countryCode.charAt(1) - 'A';
        return new String(Character.toChars(firstCodePoint))
                + new String(Character.toChars(secondCodePoint));
    }
}
