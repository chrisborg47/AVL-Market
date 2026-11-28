package com.avlmarket.ui.common;

import com.avlmarket.model.Product;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Fábrica de componentes visuales reutilizables. */
public final class Ui {

    public enum Tone { INFO, SUCCESS, ERROR, WARNING }

    private Ui() {
    }

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    public static Label wrapping(String text, String... styleClasses) {
        Label label = label(text, styleClasses);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    public static Region hSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static Region vSpacer() {
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static StackPane iconTile(String icon, double iconSize, String... styleClasses) {
        StackPane tile = new StackPane(Assets.icon(icon, false, iconSize));
        tile.getStyleClass().addAll(styleClasses);
        return tile;
    }

    /** Encabezado de página: ícono, título, subtítulo y acciones opcionales a la derecha. */
    public static HBox pageHeader(String icon, String tileVariant, String title, String subtitle, Node... actions) {
        StackPane tile = iconTile(icon, 36, "page-icon-tile");
        if (tileVariant != null) {
            tile.getStyleClass().add(tileVariant);
        }
        VBox texts = new VBox(2, label(title, "page-title"), label(subtitle, "page-subtitle"));
        texts.setAlignment(Pos.CENTER_LEFT); // centrado con el ícono aunque haya acciones altas
        HBox header = new HBox(tile, texts, hSpacer());
        for (Node action : actions) {
            if (action instanceof Region region) {
                region.setMinWidth(Region.USE_PREF_SIZE); // las acciones de la cabecera no se recortan
            }
        }
        header.getChildren().addAll(actions);
        header.getStyleClass().add("page-header");
        return header;
    }

    public static Button button(String text, String icon, boolean whiteIcon, String... styleClasses) {
        Button button = new Button(text);
        if (icon != null) {
            button.setGraphic(Assets.icon(icon, whiteIcon, 18));
        }
        button.getStyleClass().addAll(styleClasses);
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }

    public static VBox card(Node... children) {
        VBox card = new VBox(14, children);
        card.getStyleClass().add("card");
        return card;
    }

    public static HBox banner(Tone tone, String title, String message) {
        String icon = switch (tone) {
            case SUCCESS -> "success";
            case ERROR -> "error";
            case WARNING -> "warning";
            case INFO -> "info";
        };
        VBox texts = new VBox(2);
        if (title != null) {
            texts.getChildren().add(wrapping(title, "banner-title"));
        }
        if (message != null) {
            texts.getChildren().add(wrapping(message));
        }
        HBox.setHgrow(texts, Priority.ALWAYS);
        HBox banner = new HBox(Assets.icon(icon, false, 26), texts);
        banner.getStyleClass().addAll("banner", "banner-" + tone.name().toLowerCase());
        return banner;
    }

    /** Badge de disponibilidad (RN-08: cantidad cero = agotado). */
    public static Label availabilityBadge(Product product) {
        Label badge = product.isAgotado()
                ? label("Agotado", "badge-empty")
                : label("Disponible", "badge-available");
        badge.setMinWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    public static HBox centered(Node node) {
        HBox box = new HBox(node);
        box.setAlignment(Pos.CENTER);
        return box;
    }
}
