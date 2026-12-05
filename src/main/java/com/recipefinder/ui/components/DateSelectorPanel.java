package com.recipefinder.ui.components;

import com.recipefinder.ui.UiTheme;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.Serial;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/** Displays and changes the selected Monday-to-Sunday week. */
public final class DateSelectorPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH);

    private final JButton previousButton =
            new JButton("Previous week");

    private final JButton nextButton =
            new JButton("Next week");

    private final JButton reloadButton =
            new JButton("Reload");

    private final JLabel weekLabel =
            new JLabel("", SwingConstants.CENTER);

    private final Consumer<LocalDate> weekChangeListener;

    private LocalDate weekStart;

    public DateSelectorPanel(
            LocalDate initialDate,
            Consumer<LocalDate> weekChangeListener) {

        this.weekChangeListener = Objects.requireNonNull(
                weekChangeListener, "weekChangeListener");

        setLayout(new GridBagLayout());
        setOpaque(false);
        UiTheme.styleSecondaryButton(previousButton);
        UiTheme.styleSecondaryButton(nextButton);
        UiTheme.styleSecondaryButton(reloadButton);
        weekLabel.setForeground(UiTheme.INK);
        weekLabel.setFont(weekLabel.getFont().deriveFont(java.awt.Font.BOLD, 14f));

        JPanel leftButtons =
                new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftButtons.setOpaque(false);
        leftButtons.add(previousButton);

        JPanel rightButtons =
                new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(reloadButton);
        rightButtons.add(nextButton);

        GridBagConstraints column = new GridBagConstraints();
        column.gridy = 0;
        column.weightx = 1;
        column.fill = GridBagConstraints.HORIZONTAL;
        column.gridx = 0;
        add(leftButtons, column);
        column.gridx = 1;
        add(weekLabel, column);
        column.gridx = 2;
        add(rightButtons, column);

        previousButton.addActionListener(
                event -> changeWeek(weekStart.minusWeeks(1)));

        nextButton.addActionListener(
                event -> changeWeek(weekStart.plusWeeks(1)));

        reloadButton.addActionListener(
                event -> this.weekChangeListener.accept(weekStart));

        showWeek(initialDate);
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    /** Updates the heading without triggering another load request. */
    public void showWeek(LocalDate date) {
        Objects.requireNonNull(date, "date");

        weekStart = date.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        weekLabel.setText(
                weekStart.format(DATE_FORMAT)
                        + " - "
                        + weekStart.plusDays(6).format(DATE_FORMAT));
    }

    public void setBusy(boolean busy) {
        previousButton.setEnabled(!busy);
        nextButton.setEnabled(!busy);
        reloadButton.setEnabled(!busy);
    }

    private void changeWeek(LocalDate date) {
        showWeek(date);
        weekChangeListener.accept(weekStart);
    }
}