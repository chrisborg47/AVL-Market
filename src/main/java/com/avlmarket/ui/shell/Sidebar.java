package com.avlmarket.ui.shell;

import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sidebar único y reutilizable (decisión del estudiante). Existe una sola instancia por ventana;
 * al navegar únicamente cambia el indicador activo y la variante del ícono.
 */
public final class Sidebar extends VBox {

    public static final double WIDTH = 236;
    private static final double ICON = 26;

    private final Map<View, Button> buttons = new EnumMap<>(View.class);
    private final ImageView cart;

    public Sidebar(Consumer<View> onNavigate) {
        getStyleClass().add("sidebar");
        setId("sidebar");
        setMinWidth(WIDTH);
        setPrefWidth(WIDTH);
        setMaxWidth(WIDTH);

        VBox navigation = new VBox(6);
        navigation.setPadding(new Insets(0, 12, 0, 12));
        for (View view : View.values()) {
            Button button = new Button(view.title(), Assets.icon(view.icon(), false, ICON));
            button.getStyleClass().add("nav-button");
            button.setId(view.navId());
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> onNavigate.accept(view));
            buttons.put(view, button);
            navigation.getChildren().add(button);
        }
        getChildren().addAll(navigation, Ui.vSpacer());

        ImageView waves = Assets.view("decoracion/sidebar-waves.png", WIDTH, 0);
        cart = Assets.view("decoracion/cart-watermark.png", 168, 168);
        HBox roleCard = roleCard();
        StackPane decoration = new StackPane(waves, cart, roleCard);
        StackPane.setAlignment(waves, Pos.BOTTOM_CENTER);
        StackPane.setAlignment(cart, Pos.TOP_CENTER);
        StackPane.setAlignment(roleCard, Pos.BOTTOM_CENTER);
        StackPane.setMargin(roleCard, new Insets(0, 0, 14, 0));
        decoration.setMinHeight(96);
        decoration.setPrefHeight(270);
        getChildren().add(decoration);

        // En ventanas bajas se oculta la ilustración para no comprimir la navegación.
        heightProperty().addListener((obs, old, height) -> cart.setVisible(height.doubleValue() >= 720));
    }

    private static HBox roleCard() {
        VBox texts = new VBox(1,
                Ui.wrapping("Encargado de inventario", "role-title"),
                Ui.wrapping("Rol conceptual · sin inicio de sesión", "role-subtitle"));
        HBox.setHgrow(texts, Priority.ALWAYS);
        HBox card = new HBox(Assets.icon("user", false, 30), texts);
        card.getStyleClass().add("role-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setId("role-card");
        card.setPrefWidth(WIDTH - 24);
        card.setMaxWidth(WIDTH - 24);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        return card;
    }

    public void setActive(View active) {
        buttons.forEach((view, button) -> {
            boolean isActive = view == active;
            button.getStyleClass().remove("active");
            if (isActive) {
                button.getStyleClass().add("active");
            }
            button.setGraphic(Assets.icon(view.icon(), isActive, ICON));
        });
    }

    public Button button(View view) {
        return buttons.get(view);
    }
}
