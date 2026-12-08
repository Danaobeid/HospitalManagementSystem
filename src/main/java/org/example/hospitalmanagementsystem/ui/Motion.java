package org.example.hospitalmanagementsystem.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;

import java.util.List;

/**
 * Entrance and hover animations.
 * JavaFX cannot read the operating system's "reduce motion" setting, so motion is turned
 * off with the JVM option -Dhms.reducedMotion=true or the environment variable
 * HMS_REDUCED_MOTION=true.
 */
public final class Motion {

    public static final boolean REDUCED = Boolean.getBoolean("hms.reducedMotion")
            || "true".equalsIgnoreCase(System.getenv("HMS_REDUCED_MOTION"));

    /** Smooth "ease-out" curve, similar to CSS cubic-bezier(0.2, 0.8, 0.2, 1). */
    static final Interpolator EASE_OUT = Interpolator.SPLINE(0.2, 0.8, 0.2, 1.0);

    private Motion() {
    }

    /** Fades a node in while it slides up a little. */
    public static void fadeUp(Node node, double delayMs) {
        if (REDUCED || node == null) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(16);
        FadeTransition fade = new FadeTransition(Duration.millis(460), node);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(520), node);
        slide.setToY(0);
        ParallelTransition both = new ParallelTransition(fade, slide);
        both.setInterpolator(EASE_OUT);
        fade.setInterpolator(EASE_OUT);
        slide.setInterpolator(EASE_OUT);
        both.setDelay(Duration.millis(delayMs));
        both.play();
    }

    /** Fades a list of nodes up one after another. */
    public static void stagger(List<? extends Node> nodes, double startMs, double stepMs) {
        double delay = startMs;
        for (Node node : List.copyOf(nodes)) {
            if (node.isVisible()) {
                fadeUp(node, delay);
                delay += stepMs;
            }
        }
    }

    /** Staggers the top-level parts of a freshly shown page (header, toolbar, table, form). */
    public static void enterPage(Node page) {
        if (page instanceof Parent parent && !parent.getChildrenUnmodifiable().isEmpty()) {
            stagger(parent.getChildrenUnmodifiable(), 0, 70);
        } else {
            fadeUp(page, 0);
        }
    }

    /** Lifts a card slightly while the mouse is over it (the shadow change is in CSS). */
    public static void hoverLift(Node node) {
        if (REDUCED) {
            return;
        }
        TranslateTransition lift = new TranslateTransition(Duration.millis(180), node);
        lift.setInterpolator(EASE_OUT);
        node.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            lift.stop();
            lift.setToY(-4);
            lift.play();
        });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            lift.stop();
            lift.setToY(0);
            lift.play();
        });
    }
}
