package org.example.hospitalmanagementsystem.ui;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.transform.Scale;

/**
 * The application logo: a teal shield with a medical cross and a heartbeat line.
 * Drawn with JavaFX shapes (JavaFX cannot display SVG files); the same geometry is
 * saved as resources/.../assets/logo.svg and logo-mark.svg.
 */
public final class Logo {

    /** All geometry is on a 64 x 64 grid. */
    static final double GRID = 64;
    static final String SHIELD = "M32 4 L53 11.5 C54.2 11.9 55 13 55 14.3 V30 C55 44.5 45.5 55 32 60 "
            + "C18.5 55 9 44.5 9 30 V14.3 C9 13 9.8 11.9 11 11.5 Z";
    static final String CROSS = "M27.5 16 H36.5 V24.5 H45 V33.5 H36.5 V42 H27.5 V33.5 H19 V24.5 H27.5 Z";
    static final double[] PULSE = {19.5, 29, 25, 29, 27.5, 24, 31.5, 35, 35, 26.5, 37.5, 29, 44.5, 29};

    static final Color TEAL_LIGHT = Color.web("#6CC7CF");
    static final Color TEAL_DARK = Color.web("#2F8A96");

    private Logo() {
    }

    /** The logo mark, with its parts exposed so the splash screen can animate them. */
    public static final class Mark extends Group {
        final SVGPath shield = new SVGPath();
        final SVGPath outline = new SVGPath();
        final SVGPath cross = new SVGPath();
        final Polyline pulse = new Polyline(PULSE);
        final Group art;

        Mark(double size) {
            shield.setContent(SHIELD);
            shield.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, TEAL_LIGHT), new Stop(1, TEAL_DARK)));

            outline.setContent(SHIELD);
            outline.setFill(null);
            outline.setStroke(TEAL_DARK);
            outline.setStrokeWidth(1.6);
            outline.setStrokeLineJoin(StrokeLineJoin.ROUND);
            outline.setVisible(false); // only used by the splash "draw" animation

            cross.setContent(CROSS);
            cross.setFill(Color.WHITE);
            cross.setStroke(Color.WHITE);
            cross.setStrokeWidth(2);
            cross.setStrokeLineJoin(StrokeLineJoin.ROUND);

            pulse.setFill(null);
            pulse.setStroke(TEAL_DARK);
            pulse.setStrokeWidth(2.6);
            pulse.setStrokeLineCap(StrokeLineCap.ROUND);
            pulse.setStrokeLineJoin(StrokeLineJoin.ROUND);

            art = new Group(shield, outline, cross, pulse);
            art.getTransforms().add(new Scale(size / GRID, size / GRID, 0, 0));
            getChildren().add(art);
            getStyleClass().add("logo-mark");
        }
    }

    public static Mark mark(double size) {
        return new Mark(size);
    }

    /** Mark plus the two-line wordmark, used in the navbar and on the login card. */
    public static HBox lockup(double size) {
        Label main = new Label("HOSPITAL");
        main.getStyleClass().add("wordmark-main");
        Label sub = new Label("MANAGEMENT SYSTEM");
        sub.getStyleClass().add("wordmark-sub");
        VBox words = new VBox(0, main, sub);
        words.setAlignment(Pos.CENTER_LEFT);
        HBox box = new HBox(10, mark(size), words);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("logo-lockup");
        return box;
    }

    /** Renders the mark to an image, used for the window / taskbar icon. */
    static Image image(int size) {
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        return mark(size).snapshot(params, null);
    }
}
