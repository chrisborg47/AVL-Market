package com.avlmarket.ui.view;

import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Contenedor temporal y honesto para módulos todavía no autorizados: no muestra datos, cifras ni
 * botones que simulen funcionalidad.
 */
public final class PendingModuleView implements AppView {

    private final VBox root;

    public PendingModuleView(View view, String milestone, List<String> plannedContent) {
        Label tag = Ui.label("Pendiente · " + milestone, "pending-tag");
        VBox planned = new VBox(6);
        for (String item : plannedContent) {
            planned.getChildren().add(Ui.wrapping("•  " + item, "muted"));
        }
        planned.setMaxWidth(560);

        VBox empty = new VBox(12,
                Assets.icon("clock", false, 64),
                Ui.label("Módulo en desarrollo", "empty-title"),
                tag,
                Ui.wrapping("Este módulo todavía no está implementado. No muestra datos ni ejecuta "
                        + "operaciones; se habilitará en " + milestone + ".", "muted"),
                Ui.label("Contenido previsto", "card-title"),
                planned);
        empty.getStyleClass().add("empty-state");
        empty.setAlignment(Pos.CENTER);
        empty.setMaxWidth(620);

        VBox card = Ui.card(Ui.centered(empty));
        card.setId("pending-" + view.name().toLowerCase());
        root = new VBox(22, Ui.pageHeader(view.icon(), null, view.title(), view.subtitle()), card);
    }

    @Override
    public Node root() {
        return root;
    }
}
