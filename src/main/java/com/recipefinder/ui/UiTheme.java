package com.recipefinder.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.plaf.basic.BasicButtonUI;

/** Shared colors and component styling for the Swing interface. */
public final class UiTheme {
    private static final int CONTROL_ARC = 18;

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
                BorderFactory.createLineBorder(BORDER, 1, true),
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
                new RoundedBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        field.setOpaque(false);
        field.setUI(field instanceof JPasswordField
                ? new RoundedPasswordFieldUI()
                : new RoundedTextFieldUI());
    }

    public static void styleComboBox(JComboBox<?> comboBox) {
        comboBox.setBackground(SURFACE);
        comboBox.setOpaque(false);
        comboBox.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(BORDER),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)));
    }

    public static void stylePrimaryButton(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setUI(new RoundedButtonUI());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(ACCENT_DARK),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)));
    }

    public static void styleSecondaryButton(JButton button) {
        button.setBackground(SURFACE);
        button.setForeground(ACCENT_DARK);
        button.setUI(new RoundedButtonUI());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));
    }

    private static void paintRoundedInputBackground(Graphics graphics, JTextComponent field) {
        Graphics2D graphics2D = (Graphics2D) graphics.create();
        graphics2D.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.setColor(field.getBackground());
        graphics2D.fillRoundRect(0, 0, field.getWidth() - 1, field.getHeight() - 1,
                CONTROL_ARC, CONTROL_ARC);
        graphics2D.dispose();
    }

    private static final class RoundedTextFieldUI extends BasicTextFieldUI {
        @Override
        protected void paintSafely(Graphics graphics) {
            paintRoundedInputBackground(graphics, getComponent());
            super.paintSafely(graphics);
        }
    }

    private static final class RoundedPasswordFieldUI extends BasicPasswordFieldUI {
        @Override
        protected void paintSafely(Graphics graphics) {
            paintRoundedInputBackground(graphics, getComponent());
            super.paintSafely(graphics);
        }
    }

    private static final class RoundedButtonUI extends BasicButtonUI {
        @Override
        public void paint(Graphics graphics, JComponent component) {
            JButton button = (JButton) component;
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Color background = button.getBackground();
            if (button.getModel().isPressed() && button.getModel().isEnabled()) {
                background = background.darker();
            }
            graphics2D.setColor(background);
            graphics2D.fillRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1,
                    CONTROL_ARC, CONTROL_ARC);
            graphics2D.dispose();
            super.paint(graphics, component);
        }
    }

    private static final class RoundedBorder extends AbstractBorder {
        private final Color color;

        private RoundedBorder(Color color) {
            this.color = color;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(1, 1, 1, 1);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics,
                                int x, int y, int width, int height) {
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.setColor(color);
            graphics2D.drawRoundRect(
                    x, y, width - 1, height - 1, CONTROL_ARC, CONTROL_ARC);
            graphics2D.dispose();
        }
    }
}
