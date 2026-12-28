package com.smartfoodwaste.ui.util;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

import java.util.List;

/**
 * Lightweight JavaFX transitions for smooth screen, card, and view animations.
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
            heroPanel.setTranslateX(-18);

            FadeTransition fadeHero = new FadeTransition(Duration.millis(320), heroPanel);
            fadeHero.setFromValue(0);
            fadeHero.setToValue(1);
            fadeHero.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slideHero = new TranslateTransition(Duration.millis(320), heroPanel);
            slideHero.setFromX(-18);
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

    public static void playStaggeredEntrance(List<Node> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        SequentialTransition sequence = new SequentialTransition();
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            if (node == null) {
                continue;
            }
            node.setOpacity(0);
            node.setTranslateY(10);

            FadeTransition fade = new FadeTransition(Duration.millis(170), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slide = new TranslateTransition(Duration.millis(170), node);
            slide.setFromY(10);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition step = new ParallelTransition(fade, slide);
            if (i > 0) {
                step.setDelay(Duration.millis(25));
            }
            sequence.getChildren().add(step);
        }
        sequence.play();
    }
}
