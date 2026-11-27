package com.avlmarket.ui.common;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Tarjeta de indicador: ícono del paquete gráfico en un recuadro de color, título, valor y nota. El
 * valor se actualiza con {@link #set(String, String)}; no contiene cifras propias.
 */
public final class MetricCard extends HBox {

    public enum Tone { BLUE, GREEN, RED, TEAL }

    private final Label value = Ui.label("—", "metric-value");
    private final Label caption = Ui.label("", "metric-caption");
    private final StackPane iconTile = new StackPane();
    private final Tone baseTone;

    public MetricCard(String id, String icon, String title, Tone tone) {
        this.baseTone = tone;
        setId(id);
        value.setId(id + "-value");
        caption.setId(id + "-caption");
        value.setMinWidth(0);
        caption.setWrapText(true);
        getStyleClass().addAll("metric-card");
        iconTile.getStyleClass().add("metric-icon");
        iconTile.getChildren().setAll(Assets.icon(icon, false, 34));
        VBox texts = new VBox(2, Ui.label(title, "metric-title"), value, caption);
        texts.setMinWidth(0);
        HBox.setHgrow(texts, Priority.ALWAYS);
        getChildren().addAll(iconTile, texts);
        setAlignment(Pos.CENTER_LEFT);
        setTone(tone);
    }

    public void set(String valueText, String captionText) {
        value.setText(valueText);
        caption.setText(captionText);
        // Importes largos (p. ej. ₡42,949,677.94) usan una fuente menor para no truncarse.
        value.getStyleClass().remove("metric-value-long");
        if (valueText.length() > 11) {
            value.getStyleClass().add("metric-value-long");
        }
    }

    /** Cambia el color y el ícono (p. ej. balance válido o inválido). */
    public void setState(String icon, Tone tone) {
        iconTile.getChildren().setAll(Assets.icon(icon, false, 34));
        setTone(tone);
    }

    public void resetTone() {
        setTone(baseTone);
    }

    private void setTone(Tone tone) {
        getStyleClass().removeIf(style -> style.startsWith("metric-tone-"));
        getStyleClass().add("metric-tone-" + tone.name().toLowerCase());
    }
}
