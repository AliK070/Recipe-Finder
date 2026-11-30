package com.recipefinder.ui.navigation;

import java.awt.CardLayout;
import java.util.Objects;
import javax.swing.JPanel;

public final class ViewNavigator {
    private final JPanel container;
    private final CardLayout layout;

    public ViewNavigator(JPanel container, CardLayout layout) {
        this.container = Objects.requireNonNull(container);
        this.layout = Objects.requireNonNull(layout);
    }

    public void show(String viewName) {
        layout.show(container, viewName);
    }
}
