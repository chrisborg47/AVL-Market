package com.avlmarket.ui.view;

import com.avlmarket.service.InventoryService;
import com.avlmarket.service.InventoryStatistics;
import com.avlmarket.service.StatisticsService;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.MetricCard;
import com.avlmarket.ui.common.MetricGrid;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Vista inicial independiente (M07.4): resumen real del inventario, estado del AVL, acciones rápidas
 * y aviso de almacenamiento temporal. Sin actividad, gráficos ni cifras de ejemplo.
 */
public final class DashboardView implements AppView {

    private final InventoryService inventory;
    private final StatisticsService statistics;
    private final ScrollPane root;
    private final MetricCard products = new MetricCard("dash-products", "product", "Productos", MetricCard.Tone.BLUE);
    private final MetricCard value = new MetricCard("dash-value", "coins", "Valor del inventario", MetricCard.Tone.GREEN);
    private final MetricCard height = new MetricCard("dash-height", "height", "Altura del árbol", MetricCard.Tone.BLUE);
    private final MetricCard balance = new MetricCard("dash-balance", "success", "Balance", MetricCard.Tone.GREEN);
    private final Label units = summaryValue("dash-units");
    private final Label soldOut = summaryValue("dash-soldout");
    private final Label available = summaryValue("dash-available");
    private final Label nodes = summaryValue("dash-nodes");
    private final Label rootCode = summaryValue("dash-root");
    private final Label rotations = summaryValue("dash-rotations");
    private final Label emptyHint = Ui.wrapping("", "muted");
    private boolean showing;

    public DashboardView(AppShell shell, InventoryService inventory, StatisticsService statistics) {
        this.inventory = inventory;
        this.statistics = statistics;

        ImageView store = Assets.view("originales/supermarket.png", 170, 112);
        HBox header = Ui.pageHeader("home", null, "Dashboard",
                "Resumen general del sistema · datos reales de esta sesión", store);

        HBox memoryNotice = Ui.banner(Ui.Tone.INFO, "Inventario temporal en memoria",
                "La aplicación inicia vacía; los productos se pierden al cerrar el programa (sin base de datos ni guardado).");
        memoryNotice.setId("memory-notice");

        MetricGrid cards = new MetricGrid("dash-cards", 1000, products, value, height, balance);

        GridPane summary = new GridPane();
        summary.setHgap(16);
        summaryRow(summary, 0, "units", "Unidades disponibles", units);
        summaryRow(summary, 1, "warning", "Productos agotados", soldOut);
        summaryRow(summary, 2, "checklist", "Productos con existencias", available);
        summaryRow(summary, 3, "layers", "Nodos del árbol AVL", nodes);
        summaryRow(summary, 4, "tree", "Raíz actual", rootCode);
        summaryRow(summary, 5, "rotate-right", "Rotaciones acumuladas", rotations);
        emptyHint.setId("dash-empty-hint");
        VBox summaryCard = Ui.card(Ui.label("Resumen del inventario y del AVL", "card-title"), summary, emptyHint);
        summaryCard.setId("dash-summary");
        HBox.setHgrow(summaryCard, Priority.ALWAYS);

        VBox actions = Ui.card(Ui.label("Acciones rápidas", "card-title"),
                quickAction(shell, "Registrar producto", "add", "action-register", View.REGISTER),
                quickAction(shell, "Consultar inventario", "product", "action-primary", View.INVENTORY),
                quickAction(shell, "Buscar producto", "search", "action-search", View.SEARCH),
                quickAction(shell, "Visualizar árbol AVL", "tree", "action-primary", View.TREE));
        actions.setMinWidth(300);
        actions.setPrefWidth(330);
        actions.setMaxWidth(360);

        HBox lower = new HBox(18, summaryCard, actions);
        VBox page = new VBox(18, header, memoryNotice, cards, lower);
        page.setId("view-dashboard");
        root = new ScrollPane(page);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        inventory.addListener(change -> {
            if (showing) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        InventoryStatistics s = statistics.current();
        products.set(Formats.count(s.totalProducts()), s.totalProducts() == 0 ? "Inventario vacío" : "registrados en el AVL");
        value.set(Formats.crc(s.totalValue()), "Σ precio × cantidad");
        height.set(String.valueOf(s.treeHeight()), s.treeHeight() == 0 ? "Árbol vacío" : "niveles (hoja = 1)");
        if (s.balanced()) {
            balance.set("Balanceado", "|FB| ≤ 1 en todos los nodos");
            balance.setState("success", MetricCard.Tone.GREEN);
        } else {
            balance.set("Desbalanceado", "Hay nodos con |FB| > 1");
            balance.setState("error", MetricCard.Tone.RED);
        }
        units.setText(Formats.count(s.totalUnits()));
        soldOut.setText(Formats.count(s.soldOutProducts()));
        available.setText(Formats.count(s.availableProducts()));
        nodes.setText(Formats.count(s.nodeCount()));
        rootCode.setText(inventory.treeSnapshot().map(node -> String.valueOf(node.codigo())).orElse("— (árbol vacío)"));
        rotations.setText(Formats.count(s.rotations()));
        emptyHint.setText(s.totalProducts() == 0
                ? "Todavía no hay productos. Use «Registrar producto» para comenzar; los indicadores se actualizan solos."
                : "Los indicadores se actualizan automáticamente después de cada operación exitosa.");
    }

    private static void summaryRow(GridPane grid, int row, String icon, String text, Label value) {
        HBox key = new HBox(10, Assets.icon(icon, false, 20), Ui.label(text, "detail-key"));
        key.setAlignment(Pos.CENTER_LEFT);
        key.getStyleClass().add("summary-row");
        HBox valueBox = new HBox(value);
        valueBox.getStyleClass().add("summary-row");
        valueBox.setAlignment(Pos.CENTER_RIGHT);
        GridPane.setHgrow(valueBox, Priority.ALWAYS);
        grid.addRow(row, key, valueBox);
    }

    private static Label summaryValue(String id) {
        Label label = Ui.label("—", "detail-value");
        label.setId(id);
        return label;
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
    public void onShow() {
        showing = true;
        refresh(); // O(1) si no hubo cambios: el servicio de estadísticas usa caché
    }

    @Override
    public void onHide() {
        showing = false;
    }

    @Override
    public Node root() {
        return root;
    }
}
