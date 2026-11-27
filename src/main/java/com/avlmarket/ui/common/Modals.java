package com.avlmarket.ui.common;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Diálogos modales dentro de la ventana principal: una capa oscura bloquea el AppShell mientras el
 * diálogo está abierto. Solo existe un diálogo a la vez.
 */
public final class Modals {

    private final StackPane layer = new StackPane();
    private Runnable onEscape;

    public Modals() {
        layer.getStyleClass().add("modal-scrim");
        layer.setVisible(false);
        layer.setAlignment(Pos.CENTER);
        layer.setOnMouseClicked(event -> event.consume());
        layer.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && onEscape != null) {
                event.consume();
                onEscape.run();
            }
        });
    }

    public StackPane layer() {
        return layer;
    }

    public boolean isOpen() {
        return layer.isVisible();
    }

    /** Abre el diálogo. {@code onEscape} se ejecuta con la tecla Escape (equivale a Cancelar). */
    public void open(Region dialog, Runnable onEscape, Node initialFocus) {
        this.onEscape = onEscape;
        dialog.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        layer.getChildren().setAll(dialog);
        layer.setVisible(true);
        if (initialFocus != null) {
            initialFocus.requestFocus();
        }
    }

    public void close() {
        layer.getChildren().clear();
        layer.setVisible(false);
        onEscape = null;
    }
}
