package org.example.hospitalmanagementsystem.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * Intro shown once per app launch: the shield outline draws itself, fills with teal, the cross
 * pops in, the heartbeat traces across it, the wordmark rises, the mark pulses once, and the splash
 * fades away to reveal the login screen (~2.2 s). A click or any key skips it.
 * With reduced motion turned on it is not shown at all.
 */
public final class SplashScreen extends StackPane {

    private static boolean shown;

    private static final double SHIELD_LENGTH = 170;
    private static final double PULSE_LENGTH = 60;

    private final Logo.Mark mark = Logo.mark(116);
    private final VBox words;
    private final Timeline intro;
    private boolean leaving;

    private SplashScreen() {
        getStyleClass().add("splash-root");
        setPickOnBounds(true);

        mark.setEffect(new DropShadow(28, 0, 10, Color.rgb(47, 138, 150, 0.30)));

        Label main = new Label("HOSPITAL");
        main.getStyleClass().add("wordmark-main");
        Label sub = new Label("MANAGEMENT SYSTEM");
        sub.getStyleClass().add("wordmark-sub");
        words = new VBox(2, main, sub);
        words.setAlignment(Pos.CENTER);

        VBox center = new VBox(26, mark, words);
        center.setAlignment(Pos.CENTER);

        Label hint = new Label("Click or press any key to skip");
        hint.getStyleClass().add("splash-hint");
        StackPane.setAlignment(hint, Pos.BOTTOM_CENTER);
        StackPane.setMargin(hint, new Insets(0, 0, 28, 0));

        getChildren().addAll(center, hint);
        intro = buildIntro();
    }

    /**
     * Shows the splash on top of {@code host} the first time it is called in this app run,
     * then runs {@code onDone}. Later calls (e.g. after log-out) just run {@code onDone}.
     */
    public static void playOnce(StackPane host, Runnable onDone) {
        if (shown || Motion.REDUCED) {
            shown = true;
            onDone.run();
            return;
        }
        shown = true;
        SplashScreen splash = new SplashScreen();
        host.getChildren().add(splash);

        // While the splash is up, swallow keys so they don't reach the login form; any key skips.
        EventHandler<KeyEvent> keys = e -> {
            e.consume();
            if (e.getEventType() == KeyEvent.KEY_PRESSED) {
                splash.leave(host, onDone, 180);
            }
        };
        host.addEventFilter(KeyEvent.ANY, keys);
        splash.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> splash.leave(host, onDone, 180));
        splash.setUserData(keys);

        splash.intro.setOnFinished(e -> splash.leave(host, onDone, 380));
        splash.intro.play();
    }

    private Timeline buildIntro() {
        Interpolator ease = Motion.EASE_OUT;

        // Starting state
        mark.outline.setVisible(true);
        mark.outline.getStrokeDashArray().setAll(SHIELD_LENGTH, SHIELD_LENGTH);
        mark.outline.setStrokeDashOffset(SHIELD_LENGTH);
        mark.shield.setOpacity(0);
        mark.cross.setOpacity(0);
        mark.cross.setScaleX(0.4);
        mark.cross.setScaleY(0.4);
        mark.pulse.getStrokeDashArray().setAll(PULSE_LENGTH, PULSE_LENGTH);
        mark.pulse.setStrokeDashOffset(PULSE_LENGTH);
        words.setOpacity(0);
        words.setTranslateY(14);

        return new Timeline(
                // 0–750 ms: shield outline draws itself
                new KeyFrame(Duration.ZERO,
                        new KeyValue(mark.outline.strokeDashOffsetProperty(), SHIELD_LENGTH)),
                new KeyFrame(Duration.millis(750),
                        new KeyValue(mark.outline.strokeDashOffsetProperty(), 0, ease)),
                // 450–950 ms: teal fill fades in
                new KeyFrame(Duration.millis(450), new KeyValue(mark.shield.opacityProperty(), 0)),
                new KeyFrame(Duration.millis(950), new KeyValue(mark.shield.opacityProperty(), 1, ease)),
                // 700–1100 ms: cross pops in
                new KeyFrame(Duration.millis(700),
                        new KeyValue(mark.cross.opacityProperty(), 0),
                        new KeyValue(mark.cross.scaleXProperty(), 0.4),
                        new KeyValue(mark.cross.scaleYProperty(), 0.4)),
                new KeyFrame(Duration.millis(960),
                        new KeyValue(mark.cross.opacityProperty(), 1, ease),
                        new KeyValue(mark.cross.scaleXProperty(), 1.12, ease),
                        new KeyValue(mark.cross.scaleYProperty(), 1.12, ease)),
                new KeyFrame(Duration.millis(1100),
                        new KeyValue(mark.cross.scaleXProperty(), 1, Interpolator.EASE_BOTH),
                        new KeyValue(mark.cross.scaleYProperty(), 1, Interpolator.EASE_BOTH)),
                // 950–1400 ms: heartbeat traces across the cross
                new KeyFrame(Duration.millis(950),
                        new KeyValue(mark.pulse.strokeDashOffsetProperty(), PULSE_LENGTH)),
                new KeyFrame(Duration.millis(1400),
                        new KeyValue(mark.pulse.strokeDashOffsetProperty(), 0, Interpolator.EASE_BOTH)),
                // 1000–1450 ms: wordmark rises
                new KeyFrame(Duration.millis(1000),
                        new KeyValue(words.opacityProperty(), 0),
                        new KeyValue(words.translateYProperty(), 14)),
                new KeyFrame(Duration.millis(1450),
                        new KeyValue(words.opacityProperty(), 1, ease),
                        new KeyValue(words.translateYProperty(), 0, ease)),
                // 1450–1800 ms: one gentle heartbeat pulse of the whole mark
                new KeyFrame(Duration.millis(1450),
                        new KeyValue(mark.scaleXProperty(), 1),
                        new KeyValue(mark.scaleYProperty(), 1),
                        new KeyValue(mark.outline.opacityProperty(), 1)),
                new KeyFrame(Duration.millis(1600),
                        new KeyValue(mark.scaleXProperty(), 1.07, Interpolator.EASE_OUT),
                        new KeyValue(mark.scaleYProperty(), 1.07, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(1800),
                        new KeyValue(mark.scaleXProperty(), 1, Interpolator.EASE_IN),
                        new KeyValue(mark.scaleYProperty(), 1, Interpolator.EASE_IN),
                        new KeyValue(mark.outline.opacityProperty(), 0)),
                // short hold before leaving
                new KeyFrame(Duration.millis(1850))
        );
    }

    /** Fades the splash out (zooming slightly towards the viewer), runs onDone and removes it. */
    private void leave(StackPane host, Runnable onDone, double millis) {
        if (leaving) {
            return;
        }
        leaving = true;
        intro.stop();
        @SuppressWarnings("unchecked")
        EventHandler<KeyEvent> keys = (EventHandler<KeyEvent>) getUserData();
        host.removeEventFilter(KeyEvent.ANY, keys);
        setMouseTransparent(true);

        FadeTransition fade = new FadeTransition(Duration.millis(millis), this);
        fade.setToValue(0);
        ScaleTransition zoom = new ScaleTransition(Duration.millis(millis), this);
        zoom.setToX(1.04);
        zoom.setToY(1.04);
        ParallelTransition out = new ParallelTransition(fade, zoom);
        out.setInterpolator(Interpolator.EASE_IN);
        out.setOnFinished(e -> host.getChildren().remove(this));
        out.play();
        // Start the next screen's entrance now, so it rises underneath the fading splash.
        onDone.run();
    }
}
