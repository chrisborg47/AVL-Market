package com.avlmarket.ui.common;

import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Barra de resultado de operaciones (RF-12). Ocupa un espacio reservado al pie del área de contenido,
 * de modo que nunca cubre campos, botones, encabezados ni filas. Muestra el último resultado durante
 * {@link #VISIBLE} y después vuelve al aviso permanente de almacenamiento temporal (RN-11).
 */
public final class Toasts {

    private static final Duration VISIBLE = Duration.seconds(8);
    private static final String DEFAULT_TITLE = "Inventario temporal en memoria";
    private static final String DEFAULT_MESSAGE = "Los datos existen solo durante esta sesión y se pierden al cerrar la aplicación.";

    private final HBox bar = new HBox(12);
    private final StackPane icon = new StackPane();
    private final Label title = Ui.label("", "banner-title");
    private final Label message = Ui.label("");
    private final PauseTransition timer = new PauseTransition(VISIBLE);

    public Toasts() {
        bar.setId("notification-bar");
        bar.getStyleClass().add("notification-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        title.setId("notification-title");
        message.setId("notification-message");
        message.setMinWidth(0);
        VBox texts = new VBox(1, title, message);
        texts.setMinWidth(0);
        HBox.setHgrow(texts, Priority.ALWAYS);
        bar.getChildren().addAll(icon, texts);
        bar.setOnMouseClicked(event -> reset());
        timer.setOnFinished(event -> reset());
        reset();
    }

    public HBox layer() {
        return bar;
    }

    public void success(String title, String message) {
        show(Ui.Tone.SUCCESS, title, message);
    }

    public void error(String title, String message) {
        show(Ui.Tone.ERROR, title, message);
    }

    public void info(String title, String message) {
        show(Ui.Tone.INFO, title, message);
    }

    private void show(Ui.Tone tone, String titleText, String messageText) {
        String iconName = switch (tone) {
            case SUCCESS -> "success";
            case ERROR, WARNING -> "error";
            case INFO -> "info";
        };
        apply("notification-" + tone.name().toLowerCase(), iconName, titleText, messageText);
        timer.playFromStart();
    }

    private void reset() {
        timer.stop();
        apply("notification-idle", "info", DEFAULT_TITLE, DEFAULT_MESSAGE);
    }

    private void apply(String toneClass, String iconName, String titleText, String messageText) {
        bar.getStyleClass().removeIf(style -> style.startsWith("notification-") && !style.equals("notification-bar"));
        bar.getStyleClass().add(toneClass);
        icon.getChildren().setAll(Assets.icon(iconName, false, 24));
        title.setText(titleText);
        message.setText(messageText);
    }
}
