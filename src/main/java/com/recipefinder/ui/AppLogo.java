package com.recipefinder.ui;

import java.awt.Image;
import java.net.URL;

import javax.swing.ImageIcon;

/** Loads and scales the shared application logo from the classpath. */
public final class AppLogo {
    private static final ImageIcon LOGO = loadLogo();

    private AppLogo() {
    }

    public static ImageIcon scaledIcon(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("size must be positive");
        }
        return new ImageIcon(LOGO.getImage().getScaledInstance(
                size, size, Image.SCALE_SMOOTH));
    }

    public static Image windowIcon() {
        return LOGO.getImage();
    }

    private static ImageIcon loadLogo() {
        URL resource = AppLogo.class.getResource("/images/logo.png");
        if (resource == null) {
            throw new IllegalStateException("Application logo resource is missing");
        }
        return new ImageIcon(resource);
    }
}
