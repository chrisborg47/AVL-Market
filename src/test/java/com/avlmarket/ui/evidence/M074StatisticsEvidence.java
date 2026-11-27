package com.avlmarket.ui.evidence;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Evidencias y prueba gráfica de M07.4 (Dashboard y Estadísticas). Todos los productos se registran,
 * actualizan y eliminan mediante los formularios y diálogos reales. Los valores esperados son literales
 * calculados a mano (ver comentarios), no fórmulas de producción.
 */
public final class M074StatisticsEvidence {

    // Orden elegido para provocar rotaciones: 1001,1002,1005 (RR) · 1008,1012 (RR) · 1007 (RL, 2) → 4 rotaciones.
    private static final String[][] PRODUCTS = {
            {"1001", "Café molido 500 g", "Bebidas", "3890.00", "18"},       // 70,020.00
            {"1002", "Frijoles negros 800 g", "Abarrotes", "1395.50", "25"},  // 34,887.50
            {"1005", "Arroz blanco 1 kg", "Abarrotes", "1250.00", "40"},      // 50,000.00
            {"1008", "Leche entera 1 L", "Lácteos", "845.00", "0"},           // 0 (agotado)
            {"1012", "Pan cuadrado integral", "Panadería", "1650.00", "12"},  // 19,800.00
            {"1007", "Queso fresco 500 g", "Lácteos", "2950.00", "9"},        // 26,550.00
            {"1004", "Plátano maduro (kg)", "Frutas", "890.00", "0"},         // 0 (agotado)
    };

    private M074StatisticsEvidence() {
    }

    public static void main(String[] args) throws Exception {
        FxDriver d = new FxDriver(Path.of("docs", "evidencias", "m07.4"));
        InventoryService service = new InventoryService();
        AppShell shell = d.fx(() -> AvlMarketApp.createShell(service));
        Stage stage = d.fx(() -> {
            Stage window = new Stage();
            Scene scene = AvlMarketApp.createScene(shell, AvlMarketApp.PREFERRED_WIDTH, AvlMarketApp.PREFERRED_HEIGHT);
            window.setTitle(AvlMarketApp.TITLE);
            window.getIcons().add(Assets.original("branding/app-mark.png"));
            window.setScene(scene);
            window.show();
            return window;
        });
        d.scene(stage.getScene());
        d.settle(900);

        // ---------- 1 y 3: inventario vacío ----------
        checkDashboard(d, "DASH-EMPTY", "0", "₡0.00", "0", "Balanceado", "0", "0", "0");
        d.check("DASH-EMPTY-ROOT", text(d, "dash-root").equals("— (árbol vacío)"), "Raíz: árbol vacío");
        d.capture("01-dashboard-vacio.png");
        d.click(View.STATISTICS.navId());
        checkStatistics(d, "EST-EMPTY", "0", "0", "0", "₡0.00", "0", "0", "Balanceado", "0");
        d.capture("03-estadisticas-vacia.png");

        // ---------- Registro mediante el formulario ----------
        d.click(View.REGISTER.navId());
        for (String[] row : PRODUCTS) {
            d.type("register-code", row[0]);
            d.type("register-name", row[1]);
            ComboBox<String> category = d.node("register-category");
            d.fxRun(() -> category.getEditor().setText(row[2]));
            d.type("register-price", row[3]);
            d.type("register-quantity", row[4]);
            d.click("register-submit");
        }
        d.check("REG", service.productCount() == 7, "7 productos registrados mediante el formulario");

        // Esperado (a mano): unidades 18+25+40+0+12+9+0 = 104; agotados 2; valor 201,257.50;
        // altura 3; rotaciones 1 (RR) + 1 (RR) + 2 (RL) = 4.
        d.click(View.DASHBOARD.navId());
        checkDashboard(d, "DASH-FULL", "7", "₡201,257.50", "3", "Balanceado", "104", "2", "4");
        d.check("DASH-FULL-ROOT", text(d, "dash-root").equals("1005"), "Raíz actual 1005 (tras la rotación RL)");
        d.capture("02-dashboard-con-productos.png");
        d.click(View.STATISTICS.navId());
        checkStatistics(d, "EST-FULL", "7", "104", "2", "₡201,257.50", "3", "7", "Balanceado", "4");
        d.capture("04-estadisticas-con-productos.png");

        // ---------- Operaciones rechazadas o canceladas: sin cambios ----------
        d.click(View.REGISTER.navId());
        d.type("register-code", "1001");
        d.type("register-name", "Duplicado");
        ComboBox<String> category = d.node("register-category");
        d.fxRun(() -> category.getEditor().setText("Bebidas"));
        d.type("register-price", "1.00");
        d.type("register-quantity", "999");
        d.click("register-submit");                       // duplicado rechazado
        d.click(View.INVENTORY.navId());
        openRow(d, "edit-1008");
        d.type("update-price", "1E+3");
        d.click("update-save");                           // actualización inválida rechazada
        d.click("update-cancel");
        openRow(d, "delete-1007");
        d.click("delete-cancel");                         // eliminación cancelada
        d.click(View.STATISTICS.navId());
        checkStatistics(d, "EST-REJECT", "7", "104", "2", "₡201,257.50", "3", "7", "Balanceado", "4");

        // ---------- 5: actualización (1008: 845.00 × 0 → 900.00 × 30) ----------
        // Valor: 201,257.50 + 27,000.00 = 228,257.50; unidades 134; agotados 1.
        d.click(View.INVENTORY.navId());
        openRow(d, "edit-1008");
        d.type("update-price", "900.00");
        d.type("update-quantity", "30");
        d.click("update-save");
        d.click(View.STATISTICS.navId());
        checkStatistics(d, "EST-UPDATE", "7", "134", "1", "₡228,257.50", "3", "7", "Balanceado", "4");
        d.capture("05-estadisticas-tras-actualizar.png");

        // ---------- 6: eliminación (1001: 3,890.00 × 18 = 70,020.00) ----------
        // Valor: 228,257.50 − 70,020.00 = 158,237.50; unidades 116; productos 6; hoja → sin rotación.
        d.click(View.INVENTORY.navId());
        openRow(d, "delete-1001");
        d.click("delete-confirm");
        d.click(View.STATISTICS.navId());
        checkStatistics(d, "EST-DELETE", "6", "116", "1", "₡158,237.50", "3", "6", "Balanceado", "4");
        d.capture("06-estadisticas-tras-eliminar.png");
        d.click(View.DASHBOARD.navId());
        checkDashboard(d, "DASH-AFTER", "6", "₡158,237.50", "3", "Balanceado", "116", "1", "4");
        d.capture("02b-dashboard-tras-operaciones.png");

        // ---------- Acciones rápidas reales ----------
        Map<String, View> quick = Map.of("quick-register", View.REGISTER, "quick-inventory", View.INVENTORY,
                "quick-search", View.SEARCH, "quick-tree", View.TREE);
        boolean allNavigate = true;
        for (Map.Entry<String, View> entry : quick.entrySet()) {
            d.click(View.DASHBOARD.navId());
            d.click(entry.getKey());
            allNavigate &= d.fx(() -> shell.current() == entry.getValue());
        }
        d.check("QUICK", allNavigate, "Las cuatro acciones rápidas navegan a su módulo real");

        // ---------- Vaciar tras rotaciones: el contador acumulado se conserva ----------
        d.fxRun(() -> List.copyOf(service.productsInOrder()).forEach(p -> service.remove(p.codigo())));
        d.click(View.STATISTICS.navId());
        checkStatistics(d, "EST-EMPTIED", "0", "0", "0", "₡0.00", "0", "0", "Balanceado",
                String.valueOf(service.rotationCount()));
        d.check("EST-EMPTIED-ROT", service.rotationCount() >= 4,
                "Inventario vaciado: rotaciones acumuladas = " + service.rotationCount() + " (no se reinician)");

        // ---------- Redimensionado ----------
        d.fxRun(() -> {
            stage.setWidth(AvlMarketApp.MIN_WIDTH);
            stage.setHeight(AvlMarketApp.MIN_HEIGHT);
        });
        d.settle(600);
        d.click(View.DASHBOARD.navId());
        d.capture("07-dashboard-tamano-minimo.png");
        d.click(View.STATISTICS.navId());
        d.capture("08-estadisticas-tamano-minimo.png");

        d.writeLog("verificacion-m07.4.txt", "AVL Market — Evidencia M07.4 (Dashboard y Estadísticas). Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " | Java " + System.getProperty("java.version") + " | JavaFX " + System.getProperty("javafx.runtime.version")
                + "\nDatos de prueba creados solo para esta ejecución; la aplicación entregada inicia vacía.");
        FxDriver.exit(d.failures() == 0 ? 0 : 1);
    }

    private static void openRow(FxDriver d, String buttonId) {
        int code = Integer.parseInt(buttonId.substring(buttonId.indexOf('-') + 1));
        @SuppressWarnings("unchecked")
        TableView<Product> table = d.node("inventory-table");
        d.fxRun(() -> table.getItems().stream().filter(p -> p.codigo() == code).findFirst().ifPresent(table::scrollTo));
        d.settle(250);
        d.click(buttonId);
    }

    private static void checkDashboard(FxDriver d, String id, String products, String value, String height,
                                       String balance, String units, String soldOut, String rotations) {
        boolean ok = text(d, "dash-products-value").equals(products) && text(d, "dash-value-value").equals(value)
                && text(d, "dash-height-value").equals(height) && text(d, "dash-balance-value").equals(balance)
                && text(d, "dash-units").equals(units) && text(d, "dash-soldout").equals(soldOut)
                && text(d, "dash-rotations").equals(rotations) && text(d, "dash-nodes").equals(products);
        d.check(id, ok, "Dashboard: productos " + products + ", valor " + value + ", altura " + height + ", "
                + balance + ", unidades " + units + ", agotados " + soldOut + ", rotaciones " + rotations
                + " (mostrado: " + text(d, "dash-products-value") + " / " + text(d, "dash-value-value") + " / "
                + text(d, "dash-units") + ")");
    }

    private static void checkStatistics(FxDriver d, String id, String... expected) {
        List<String> shown = List.of("est-01", "est-02", "est-03", "est-04", "est-05", "est-06", "est-07", "est-08")
                .stream().map(card -> text(d, card + "-value")).toList();
        d.check(id, shown.equals(List.of(expected)), "EST-01..08 esperados " + List.of(expected) + " · mostrados " + shown);
    }

    private static String text(FxDriver d, String nodeId) {
        Node node = d.node(nodeId);
        return d.fx(() -> node instanceof Label label ? label.getText()
                : node.lookupAll(".label").stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" ")));
    }
}
