package com.avlmarket.ui.view;

import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Vista inicial independiente. Hasta M07.4 no muestra indicadores: solo el aviso de almacenamiento
 * temporal y accesos de navegación reales hacia módulos ya funcionales.
 */
public final class DashboardView implements AppView {

    private final ScrollPane root;

    public DashboardView(AppShell shell) {
        HBox header = Ui.pageHeader("home", null, "Dashboard", View.DASHBOARD.subtitle());

        HBox memoryNotice = Ui.banner(Ui.Tone.INFO, "Inventario temporal en memoria",
                "La aplicación inicia con el inventario vacío. Los productos se guardan solo durante esta "
                        + "sesión y se pierden al cerrar el programa; no existe base de datos ni guardado automático.");
        memoryNotice.setId("memory-notice");

        ImageView store = Assets.view("originales/supermarket.png", 250, 180);
        VBox welcomeText = new VBox(10,
                Ui.label("Bienvenido a AVL Market", "card-title"),
                Ui.wrapping("Sistema de gestión de inventario de supermercado cuyo índice principal es un "
                        + "árbol AVL propio, ordenado por código de producto. Las búsquedas, registros y "
                        + "eliminaciones mantienen el árbol balanceado automáticamente.", "muted"));
        HBox.setHgrow(welcomeText, Priority.ALWAYS);
        welcomeText.setAlignment(Pos.CENTER_LEFT);
        HBox welcome = new HBox(24, welcomeText, store);
        welcome.setAlignment(Pos.CENTER_LEFT);
        VBox welcomeCard = Ui.card(welcome);

        VBox metricsPending = Ui.card(
                Ui.label("Indicadores del inventario", "card-title"),
                Ui.label("Pendiente · M07.4", "pending-tag"),
                Ui.wrapping("Los indicadores (productos, unidades, agotados, valor en colones, altura, nodos, "
                        + "balance y rotaciones) se calcularán con datos reales en M07.4. No se muestran cifras "
                        + "de ejemplo.", "muted"));
        metricsPending.setId("dashboard-metrics-pending");
        HBox.setHgrow(metricsPending, Priority.ALWAYS);

        VBox actions = Ui.card(Ui.label("Acciones rápidas", "card-title"),
                quickAction(shell, "Registrar producto", "add", "action-register", View.REGISTER),
                quickAction(shell, "Buscar producto", "search", "action-search", View.SEARCH),
                quickAction(shell, "Ver inventario", "product", "action-primary", View.INVENTORY));
        actions.setMinWidth(320);
        actions.setPrefWidth(340);

        HBox lower = new HBox(20, metricsPending, actions);
        VBox page = new VBox(20, header, memoryNotice, welcomeCard, lower);
        page.setId("view-dashboard");
        root = new ScrollPane(page);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    }

    private static Button quickAction(AppShell shell, String text, String icon, String style, View target) {
        Button button = Ui.button(text, icon, true, style);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setId("quick-" + target.name().toLowerCase());
        button.setOnAction(event -> shell.navigate(target));
        return button;
    }

    @Override
    public Node root() {
        return root;
    }
}
