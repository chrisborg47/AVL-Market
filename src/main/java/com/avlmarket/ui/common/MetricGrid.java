package com.avlmarket.ui.common;

import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;

import java.util.List;

/**
 * Rejilla adaptable de tarjetas de indicadores: cuatro columnas cuando hay ancho suficiente y dos en
 * ventanas estándar o mínimas, para que valores e importes no se trunquen.
 */
public final class MetricGrid extends GridPane {

    private final List<MetricCard> cards;
    private final double fourColumnWidth;
    private int columns;

    public MetricGrid(String id, double fourColumnWidth, MetricCard... cards) {
        this.cards = List.of(cards);
        this.fourColumnWidth = fourColumnWidth;
        setId(id);
        setHgap(16);
        setVgap(16);
        arrange(2);
        widthProperty().addListener((obs, old, width) -> arrange(width.doubleValue() >= this.fourColumnWidth ? 4 : 2));
    }

    public int columns() {
        return columns;
    }

    private void arrange(int count) {
        if (count == columns) {
            return;
        }
        columns = count;
        getChildren().clear();
        getColumnConstraints().clear();
        for (int c = 0; c < count; c++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(100.0 / count);
            getColumnConstraints().add(constraint);
        }
        for (int i = 0; i < cards.size(); i++) {
            MetricCard card = cards.get(i);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setMinWidth(0);
            add(card, i % count, i / count);
        }
    }
}
