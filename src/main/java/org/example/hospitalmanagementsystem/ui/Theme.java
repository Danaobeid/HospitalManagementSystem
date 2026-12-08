package org.example.hospitalmanagementsystem.ui;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.Region;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.List;

/**
 * Installs the design system once at start-up: loads the bundled Inter font, and gives every
 * window (main window and all Alert dialogs) the theme stylesheet and the logo as its icon.
 */
public final class Theme {

    private static final String BASE = "/org/example/hospitalmanagementsystem/";
    private static final String[] FONTS = {"Inter-Regular", "Inter-Medium", "Inter-SemiBold", "Inter-Bold"};
    private static final String DECORATED = "hms.decorated";

    private static String stylesheet;
    private static List<Image> icons;

    private Theme() {
    }

    /** Call once from Application.start(), before any window is shown. */
    public static void install() {
        for (String name : FONTS) {
            try (InputStream in = Theme.class.getResourceAsStream(BASE + "fonts/" + name + ".ttf")) {
                if (in != null) {
                    Font.loadFont(in, 13);
                }
            } catch (IOException e) {
                System.err.println("Could not load font " + name + ": " + e.getMessage());
            }
        }
        URL css = Theme.class.getResource(BASE + "theme.css");
        stylesheet = css == null ? null : css.toExternalForm();
        icons = List.of(Logo.image(16), Logo.image(32), Logo.image(48), Logo.image(64), Logo.image(128));

        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                change.getAddedSubList().forEach(Theme::decorate);
            }
        });
        Window.getWindows().forEach(Theme::decorate);
    }

    /** Adds the stylesheet to a scene (safe to call more than once). */
    public static void apply(Scene scene) {
        if (scene != null && stylesheet != null && !scene.getStylesheets().contains(stylesheet)) {
            scene.getStylesheets().add(stylesheet);
        }
    }

    public static List<Image> icons() {
        return icons;
    }

    private static void decorate(Window window) {
        if (!(window instanceof Stage stage) || stage.getProperties().containsKey(DECORATED)) {
            return;
        }
        stage.getProperties().put(DECORATED, Boolean.TRUE);
        if (stage.getIcons().isEmpty() && icons != null) {
            stage.getIcons().setAll(icons);
        }
        apply(stage.getScene());
        stage.sceneProperty().addListener((obs, old, scene) -> apply(scene));

        // Alerts: let the dialog grow to fit wrapped text in the themed font, instead of cutting it off.
        if (stage.getScene() != null && stage.getScene().getRoot() instanceof DialogPane pane) {
            pane.setMinHeight(Region.USE_PREF_SIZE);
            Platform.runLater(stage::sizeToScene);
        }
    }
}
