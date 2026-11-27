package com.avlmarket.ui.view;

import com.avlmarket.service.InventoryService;
import com.avlmarket.service.InventoryStatistics;
import com.avlmarket.service.StatisticsService;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.MetricCard;
import com.avlmarket.ui.common.MetricGrid;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppView;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;


/**
 * CU-08: los ocho indicadores obligatorios, separados en comerciales (EST-01 a EST-04) y
 * estructurales (EST-05 a EST-08). Se recalculan solo tras cambios exitosos del inventario.
 */
public final class StatisticsView implements AppView {

    private final StatisticsService statistics;
    private final MetricCard products = new MetricCard("est-01", "product", "EST-01 · Total de productos", MetricCard.Tone.BLUE);
    private final MetricCard units = new MetricCard("est-02", "units", "EST-02 · Unidades disponibles", MetricCard.Tone.GREEN);
    private final MetricCard soldOut = new MetricCard("est-03", "warning", "EST-03 · Productos agotados", MetricCard.Tone.RED);
    private final MetricCard value = new MetricCard("est-04", "coins", "EST-04 · Valor total del inventario", MetricCard.Tone.GREEN);
    private final MetricCard height = new MetricCard("est-05", "height", "EST-05 · Altura del AVL", MetricCard.Tone.TEAL);
    private final MetricCard nodes = new MetricCard("est-06", "layers", "EST-06 · Cantidad de nodos", MetricCard.Tone.TEAL);
    private final MetricCard balance = new MetricCard("est-07", "balance", "EST-07 · Estado del balance", MetricCard.Tone.TEAL);
    private final MetricCard rotations = new MetricCard("est-08", "rotate-right", "EST-08 · Rotaciones acumuladas", MetricCard.Tone.TEAL);
    private final MetricGrid commercial = new MetricGrid("stats-commercial", 1250, products, units, soldOut, value);
    private final MetricGrid structural = new MetricGrid("stats-structural", 1250, height, nodes, balance, rotations);
    private final ScrollPane root;
    private boolean showing;

    public StatisticsView(InventoryService inventory, StatisticsService statistics) {
        this.statistics = statistics;

        Label auto = Ui.label("Actualización automática tras cada operación", "count-chip");
        HBox header = Ui.pageHeader("stats", null, "Estadísticas",
                "Indicadores del inventario y del árbol AVL calculados con datos reales", auto);


        Label method = Ui.wrapping("Cálculo: EST-01 a EST-04 recorren el inventario en inorden, O(n). El valor es la suma "
                + "exacta de precio × cantidad con BigDecimal y las unidades se suman en un entero largo (long). "
                + "EST-05, EST-06 y EST-08 provienen directamente del AVL, O(1); EST-07 usa la verificación integral, O(n). "
                + "Las operaciones rechazadas o canceladas no alteran los indicadores.", "hint");

        VBox page = new VBox(14, header,
                Ui.label("Indicadores comerciales", "section-title"), commercial,
                Ui.label("Indicadores estructurales del AVL", "section-title"), structural,
                method);
        page.setId("view-statistics");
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
        products.set(Formats.count(s.totalProducts()), "productos registrados");
        units.set(Formats.count(s.totalUnits()), "suma de cantidades (long)");
        soldOut.set(Formats.count(s.soldOutProducts()),
                s.soldOutProducts() == 0 ? "ningún producto con cantidad 0" : "con cantidad 0 (siguen registrados)");
        value.set(Formats.crc(s.totalValue()), "Σ precio × cantidad, exacto (BigDecimal)");
        height.set(String.valueOf(s.treeHeight()), "vacío = 0 · hoja = 1");
        nodes.set(Formats.count(s.nodeCount()), "un nodo por producto");
        if (s.balanced()) {
            balance.set("Balanceado", "|FB| ≤ 1 en todos los nodos (verificación real)");
            balance.setState("success", MetricCard.Tone.TEAL);
        } else {
            balance.set("Desbalanceado", "Existe al menos un nodo con |FB| > 1");
            balance.setState("error", MetricCard.Tone.RED);
        }
        rotations.set(Formats.count(s.rotations()), "elementales, acumuladas en la sesión");
    }

    @Override
    public void onShow() {
        showing = true;
        refresh(); // O(1) si el inventario no cambió (caché del servicio)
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
