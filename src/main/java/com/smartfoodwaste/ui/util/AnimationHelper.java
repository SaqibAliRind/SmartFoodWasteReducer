package com.smartfoodwaste.ui.util;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Region;
import javafx.util.Duration;

import java.util.List;

/**
 * Centralized JavaFX animation utilities (150-350 ms smooth SaaS transitions).
 */
public final class AnimationHelper {

    private AnimationHelper() {
    }

    public static void playEntrance(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(12);

        FadeTransition fade = new FadeTransition(Duration.millis(240), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(240), node);
        slide.setFromY(12);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(fade, slide).play();
    }

    public static void playLoginEntrance(Node heroPanel, Node authCard) {
        if (heroPanel != null) {
            heroPanel.setOpacity(0);
            heroPanel.setTranslateX(-20);

            FadeTransition fadeHero = new FadeTransition(Duration.millis(320), heroPanel);
            fadeHero.setFromValue(0);
            fadeHero.setToValue(1);
            fadeHero.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slideHero = new TranslateTransition(Duration.millis(320), heroPanel);
            slideHero.setFromX(-20);
            slideHero.setToX(0);
            slideHero.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(fadeHero, slideHero).play();
        }

        if (authCard != null) {
            authCard.setOpacity(0);
            authCard.setTranslateY(18);

            FadeTransition fadeCard = new FadeTransition(Duration.millis(340), authCard);
            fadeCard.setFromValue(0);
            fadeCard.setToValue(1);
            fadeCard.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slideCard = new TranslateTransition(Duration.millis(340), authCard);
            slideCard.setFromY(18);
            slideCard.setToY(0);
            slideCard.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition cardAnim = new ParallelTransition(fadeCard, slideCard);
            cardAnim.setDelay(Duration.millis(80));
            cardAnim.play();
        }
    }

    public static void playGentleFloat(Node node) {
        if (node == null) {
            return;
        }
        TranslateTransition floatAnim = new TranslateTransition(Duration.millis(2200), node);
        floatAnim.setFromY(0);
        floatAnim.setToY(-7);
        floatAnim.setAutoReverse(true);
        floatAnim.setCycleCount(Animation.INDEFINITE);
        floatAnim.setInterpolator(Interpolator.EASE_BOTH);
        floatAnim.play();
    }

    public static void playStaggeredEntrance(List<? extends Node> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        SequentialTransition seq = new SequentialTransition();
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            if (node == null) {
                continue;
            }
            node.setOpacity(0);
            node.setTranslateY(10);

            FadeTransition fade = new FadeTransition(Duration.millis(180), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slide = new TranslateTransition(Duration.millis(180), node);
            slide.setFromY(10);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition step = new ParallelTransition(fade, slide);
            if (i > 0) {
                seq.getChildren().add(new PauseTransition(Duration.millis(30)));
            }
            seq.getChildren().add(step);
        }
        seq.play();
    }

    public static void attachSidebarHover(Button button) {
        if (button == null) {
            return;
        }
        button.setOnMouseEntered(e -> {
            TranslateTransition slide = new TranslateTransition(Duration.millis(150), button);
            slide.setToX(4);
            slide.setInterpolator(Interpolator.EASE_OUT);
            slide.play();
        });
        button.setOnMouseExited(e -> {
            TranslateTransition slide = new TranslateTransition(Duration.millis(150), button);
            slide.setToX(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            slide.play();
        });
        attachButtonPress(button);
    }

    public static void attachCardHover(Node card) {
        if (card == null) {
            return;
        }
        card.setOnMouseEntered(e -> {
            ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
            scale.setToX(1.02);
            scale.setToY(1.02);
            scale.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition lift = new TranslateTransition(Duration.millis(170), card);
            lift.setToY(-3);
            lift.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(scale, lift).play();
        });

        card.setOnMouseExited(e -> {
            ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition lift = new TranslateTransition(Duration.millis(170), card);
            lift.setToY(0);
            lift.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(scale, lift).play();
        });
    }

    public static void attachButtonPress(Button button) {
        if (button == null) {
            return;
        }
        button.setOnMousePressed(e -> {
            ScaleTransition press = new ScaleTransition(Duration.millis(90), button);
            press.setToX(0.97);
            press.setToY(0.97);
            press.play();
        });
        button.setOnMouseReleased(e -> {
            ScaleTransition release = new ScaleTransition(Duration.millis(110), button);
            release.setToX(1.0);
            release.setToY(1.0);
            release.play();
        });
    }

    public static void playCountUp(Label label, int targetValue, String suffix) {
        if (label == null) {
            return;
        }
        String safeSuffix = suffix != null ? suffix : "";
        if (targetValue <= 0) {
            label.setText("0" + safeSuffix);
            return;
        }
        IntegerProperty counter = new SimpleIntegerProperty(0);
        counter.addListener((obs, oldVal, newVal) -> label.setText(newVal.intValue() + safeSuffix));

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(counter, 0)),
                new KeyFrame(Duration.millis(520), new KeyValue(counter, targetValue, Interpolator.EASE_OUT))
        );
        timeline.play();
    }

    public static void playPopoverEntrance(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setScaleX(0.95);
        node.setScaleY(0.95);
        node.setTranslateY(-6);

        FadeTransition fade = new FadeTransition(Duration.millis(180), node);
        fade.setToValue(1);
        ScaleTransition scale = new ScaleTransition(Duration.millis(180), node);
        scale.setToX(1.0);
        scale.setToY(1.0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(180), node);
        slide.setToY(0);

        new ParallelTransition(fade, scale, slide).play();
    }

    public static void playRotateSpinOnce(Node node) {
        if (node == null) {
            return;
        }
        RotateTransition rt = new RotateTransition(Duration.millis(320), node);
        rt.setByAngle(180);
        rt.setInterpolator(Interpolator.EASE_BOTH);
        rt.play();
    }

    public static void animateSidebarWidth(Region sidebar, double targetWidth) {
        if (sidebar == null) {
            return;
        }
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(220),
                        new KeyValue(sidebar.prefWidthProperty(), targetWidth, Interpolator.EASE_BOTH),
                        new KeyValue(sidebar.minWidthProperty(), targetWidth, Interpolator.EASE_BOTH),
                        new KeyValue(sidebar.maxWidthProperty(), targetWidth, Interpolator.EASE_BOTH)
                )
        );
        timeline.play();
    }

    public static void animateProgress(ProgressBar bar, double targetProgress) {
        if (bar == null) {
            return;
        }
        double clamped = Math.max(0.0, Math.min(1.0, targetProgress));
        bar.setProgress(0.0);
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(bar.progressProperty(), 0.0)),
                new KeyFrame(Duration.millis(650), new KeyValue(bar.progressProperty(), clamped, Interpolator.EASE_OUT))
        );
        timeline.play();
    }
}
