package com.recipefinder.ui;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;

/** Shared colors and component styling for the Swing interface. */
public final class UiTheme {
    public static final Color PAGE = new Color(246, 248, 244);
    public static final Color SURFACE = Color.WHITE;
    public static final Color INK = new Color(37, 54, 48);
    public static final Color MUTED = new Color(95, 112, 104);
    public static final Color ACCENT = new Color(53, 123, 112);
    public static final Color ACCENT_DARK = new Color(38, 96, 82);
    public static final Color SELECTION = new Color(234, 246, 242);
    public static final Color BORDER = new Color(220, 228, 222);
    public static final Color ERROR = new Color(170, 78, 55);
    public static final Color SUCCESS = new Color(0, 110, 64);

    private UiTheme() {
    }

    public static void install() {
        Font body = new Font("Dialog", Font.PLAIN, 13);
        UIManager.put("Panel.background", PAGE);
        UIManager.put("Label.foreground", INK);
        UIManager.put("Label.font", body);
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.foreground", ACCENT_DARK);
        UIManager.put("Button.font", body);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", INK);
        UIManager.put("TextField.caretForeground", ACCENT);
        UIManager.put("PasswordField.background", SURFACE);
        UIManager.put("PasswordField.foreground", INK);
        UIManager.put("PasswordField.caretForeground", ACCENT);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", INK);
        UIManager.put("CheckBox.background", PAGE);
        UIManager.put("CheckBox.foreground", INK);
        UIManager.put("TabbedPane.background", PAGE);
        UIManager.put("TabbedPane.foreground", INK);
        UIManager.put("ScrollPane.background", PAGE);
        UIManager.put("OptionPane.background", PAGE);
    }

    public static void stylePage(JPanel panel) {
        panel.setBackground(PAGE);
        panel.setOpaque(true);
    }

    public static void styleCard(JPanel panel) {
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
    }

    public static void styleHeading(JLabel label) {
        label.setForeground(INK);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 22f));
    }

    public static void styleInput(JTextField field) {
        field.setBackground(SURFACE);
        field.setForeground(INK);
        field.setCaretColor(ACCENT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
    }

    public static void stylePrimaryButton(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
    }

    public static void styleSecondaryButton(JButton button) {
        button.setBackground(SURFACE);
        button.setForeground(ACCENT_DARK);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));
    }
}
