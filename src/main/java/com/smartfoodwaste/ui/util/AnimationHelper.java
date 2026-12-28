package com.smartfoodwaste.ui.util;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;
import javafx.util.Duration;

/**
 * Lightweight JavaFX transitions for screens, hover effects, progress bars, and hero elements.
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

        FadeTransition fade = new FadeTransition(Duration.millis(260), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260), node);
        slide.setFromY(12);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(fade, slide).play();
    }

    public static void playLoginEntrance(Node heroPanel, Node authCard) {
        if (heroPanel != null) {
            heroPanel.setOpacity(0);
            heroPanel.setTranslateX(-20);

            FadeTransition fadeHero = new FadeTransition(Duration.millis(340), heroPanel);
            fadeHero.setFromValue(0);
            fadeHero.setToValue(1);
            fadeHero.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slideHero = new TranslateTransition(Duration.millis(340), heroPanel);
            slideHero.setFromX(-20);
            slideHero.setToX(0);
            slideHero.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(fadeHero, slideHero).play();
        }

        if (authCard != null) {
            authCard.setOpacity(0);
            authCard.setTranslateY(20);

            FadeTransition fadeCard = new FadeTransition(Duration.millis(360), authCard);
            fadeCard.setFromValue(0);
            fadeCard.setToValue(1);
            fadeCard.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slideCard = new TranslateTransition(Duration.millis(360), authCard);
            slideCard.setFromY(20);
            slideCard.setToY(0);
            slideCard.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition cardAnim = new ParallelTransition(fadeCard, slideCard);
            cardAnim.setDelay(Duration.millis(90));
            cardAnim.play();
        }
    }

    /**
     * Gentle continuous floating animation for the login hero emblem.
     */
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

    /**
     * Smooth micro-slide + scale on sidebar button hover.
     */
    public static void attachSidebarHover(Button button) {
        if (button == null) {
            return;
        }
        button.setOnMouseEntered(e -> {
            TranslateTransition slide = new TranslateTransition(Duration.millis(140), button);
            slide.setToX(5);
            slide.setInterpolator(Interpolator.EASE_OUT);
            slide.play();

            ScaleTransition scale = new ScaleTransition(Duration.millis(140), button);
            scale.setToX(1.02);
            scale.setToY(1.02);
            scale.play();
        });

        button.setOnMouseExited(e -> {
            TranslateTransition slide = new TranslateTransition(Duration.millis(140), button);
            slide.setToX(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            slide.play();

            ScaleTransition scale = new ScaleTransition(Duration.millis(140), button);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.play();
        });
    }

    /**
     * Smoothly animates a ProgressBar from 0 to targetProgress (0.0 - 1.0).
     */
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
