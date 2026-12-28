package com.smartfoodwaste.ui.util;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Provides category/food icon badges for tables and circular avatar badges for users.
 */
public final class FoodIconHelper {

    public static final ObservableList<String> ICON_OPTIONS = FXCollections.observableArrayList(
            "Auto (By Category)",
            "🥛 Dairy / Milk",
            "🍞 Bakery / Bread",
            "🌾 Grains / Rice",
            "🍎 Fruit",
            "🥦 Vegetables",
            "🍗 Meat / Chicken",
            "🥚 Eggs",
            "🍲 Cooked Meal",
            "🥤 Beverage"
    );

    private FoodIconHelper() {
    }

    public static String extractIconEmoji(String selection) {
        if (selection == null || selection.startsWith("Auto")) {
            return null;
        }
        int spaceIdx = selection.indexOf(' ');
        return spaceIdx > 0 ? selection.substring(0, spaceIdx) : selection;
    }

    public static String matchOptionForIcon(String icon) {
        if (icon == null || icon.isBlank()) {
            return ICON_OPTIONS.get(0);
        }
        for (String opt : ICON_OPTIONS) {
            if (opt.startsWith(icon)) {
                return opt;
            }
        }
        return ICON_OPTIONS.get(0);
    }

    public static HBox createFoodNameCell(String name, String category) {
        return createFoodNameCell(name, category, null);
    }

    public static HBox createFoodNameCell(String name, String category, String customIcon) {
        String icon = (customIcon != null && !customIcon.isBlank())
                ? customIcon
                : resolveFoodIcon(name, category);
        Color bg = resolveIconBg(category);

        StackPane badge = new StackPane();
        badge.setMinSize(26, 26);
        badge.setMaxSize(26, 26);
        Circle circle = new Circle(13, bg);
        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 13px;");
        badge.getChildren().addAll(circle, iconLabel);

        Label nameLabel = new Label(name != null ? name : "");
        nameLabel.setStyle("-fx-font-weight: 600;");

        HBox box = new HBox(9, badge, nameLabel);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static StackPane createUserAvatar(String username, double radius) {
        String initial = (username != null && !username.trim().isEmpty())
                ? username.trim().substring(0, 1).toUpperCase()
                : "U";

        Circle circle = new Circle(radius, Color.web("#237D50"));
        Label letter = new Label(initial);
        letter.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: " + Math.round(radius * 0.95) + "px;");

        StackPane avatar = new StackPane(circle, letter);
        avatar.setMinSize(radius * 2, radius * 2);
        avatar.setMaxSize(radius * 2, radius * 2);
        return avatar;
    }

    private static String resolveFoodIcon(String name, String category) {
        String combined = ((name != null ? name : "") + " " + (category != null ? category : "")).toLowerCase();
        if (combined.contains("milk") || combined.contains("dairy") || combined.contains("cheese")) {
            return "🥛";
        }
        if (combined.contains("egg")) {
            return "🥚";
        }
        if (combined.contains("bread") || combined.contains("bakery") || combined.contains("cake")) {
            return "🍞";
        }
        if (combined.contains("rice") || combined.contains("grain") || combined.contains("wheat")) {
            return "🌾";
        }
        if (combined.contains("chicken") || combined.contains("meat") || combined.contains("beef")) {
            return "🍗";
        }
        if (combined.contains("tomato") || combined.contains("potato") || combined.contains("veg")) {
            return "🥦";
        }
        if (combined.contains("mango") || combined.contains("apple") || combined.contains("fruit")) {
            return "🍎";
        }
        return "🍽";
    }

    private static Color resolveIconBg(String category) {
        String cat = category != null ? category.toLowerCase() : "";
        if (cat.contains("dairy")) return Color.web("#DBEAFE");
        if (cat.contains("bakery")) return Color.web("#FEF3C7");
        if (cat.contains("grain")) return Color.web("#ECFDF5");
        if (cat.contains("meat")) return Color.web("#FEE2E2");
        if (cat.contains("veg")) return Color.web("#DCFCE7");
        if (cat.contains("fruit")) return Color.web("#FCE7F3");
        return Color.web("#E6F4EA");
    }
}
