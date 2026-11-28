package com.avlmarket.ui.evidence;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.lab.LaboratoryView;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import com.avlmarket.ui.tree.TreeCanvas;
import com.avlmarket.ui.tree.TreeLayout;
import com.avlmarket.ui.tree.TreeVisualizerView;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Cell;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

/**
 * M08: prueba integral del flujo comercial completo (20 pasos) con los controles reales de la
 * aplicación, campaña de evidencias finales E01–E23 y auditoría visual automatizada (textos recortados,
 * botones fuera de la ventana, imágenes deformadas) en 1440×900, 1100×700 y ventana maximizada.
 *
 * <p>Valores esperados calculados a mano (ver comentarios), independientes del código de producción.</p>
 */
public final class M08IntegrationEvidence {

    // Registro fuera de orden: 2050, 2030, 2010 (LL), 2070, 2090 (RR), 2060 (RL, 2), 2080, 2040.
    private static final String[][] PRODUCTS = {
            {"2050", "Arroz blanco 1 kg", "Abarrotes", "1250.00", "40"},     // 50,000.00
            {"2030", "Frijoles negros 800 g", "Abarrotes", "1395.50", "25"}, // 34,887.50
            {"2010", "Café molido 500 g", "Bebidas", "3890.00", "18"},       // 70,020.00
            {"2070", "Leche entera 1 L", "Lácteos", "845.00", "30"},         // se elimina después
            {"2090", "Pan cuadrado integral", "Panadería", "1650.00", "12"}, // 19,800.00
            {"2060", "Queso fresco 500 g", "Lácteos", "2950.00", "9"},       // se actualiza después
            {"2080", "Aceite vegetal 1 L", "Abarrotes", "2190.00", "30"},    // 65,700.00
            {"2040", "Huevos (30 unidades)", "Abarrotes", "4200.00", "6"},   // 25,200.00
    };

    private M08IntegrationEvidence() {
    }

    public static void main(String[] args) throws Exception {
        FxDriver d = new FxDriver(Path.of("docs", "evidencias", "m08-final"));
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

        // ---------- Paso 1 · E01: inventario vacío ----------
        d.check("P01", d.fx(() -> shell.current() == View.DASHBOARD) && text(d, "dash-products-value").equals("0")
                        && text(d, "dash-value-value").equals("₡0.00") && text(d, "dash-height-value").equals("0")
                        && text(d, "dash-rotations").equals("0") && d.exists("memory-notice"),
                "Inicio: Dashboard con 0 productos, ₡0.00, altura 0, 0 rotaciones y aviso de memoria temporal");
        d.capture("E01-dashboard-vacio.png");

        // ---------- Pasos 2-3 · E04: registro fuera de orden con rotaciones ----------
        d.click(View.REGISTER.navId());
        for (int i = 0; i < PRODUCTS.length; i++) {
            fillRegister(d, PRODUCTS[i]);
            if (i == PRODUCTS.length - 1) {
                d.click("register-submit");
                d.check("P02-E04", text(d, "register-banner").contains("Producto registrado")
                                && text(d, "register-banner").contains("2040"),
                        "Registro válido confirmado en el formulario (último: 2040)");
                d.capture("E04-registro-valido.png");
            } else {
                d.click("register-submit");
            }
        }
        // A mano: 2010 → LL (1); 2090 → RR (2); 2060 → RL (4). Raíz 2050, altura 4.
        d.check("P03", service.productCount() == 8 && service.rotationCount() == 4
                        && service.treeSnapshot().orElseThrow().codigo() == 2050 && service.treeHeight() == 4,
                "8 productos registrados fuera de orden; 4 rotaciones elementales (LL, RR, RL); raíz 2050; altura 4");

        // ---------- Pasos 10-11 · E05, E06: datos inválidos y duplicado ----------
        fillRegister(d, new String[] {"20a0", "  ", "Abarrotes", "1E+3", "-2"});
        d.click("register-submit");
        d.check("P11-E05", service.productCount() == 8 && text(d, "register-code-message").contains("dígitos")
                        && text(d, "register-name-message").contains("obligatorio")
                        && text(d, "register-price-message").contains("notación científica")
                        && text(d, "register-quantity-message").contains("mayor o igual a cero"),
                "Datos inválidos rechazados campo por campo; inventario sin cambios");
        d.capture("E05-validacion-invalida.png");
        fillRegister(d, new String[] {"2050", "Otro producto", "Limpieza", "10.00", "1"});
        d.click("register-submit");
        d.check("P10-E06", service.productCount() == 8
                        && service.findByCode(2050).orElseThrow().nombre().equals("Arroz blanco 1 kg")
                        && text(d, "register-code-message").contains("ya está registrado"),
                "Duplicado 2050 rechazado sin sobrescribir el registro existente");
        d.capture("E06-codigo-duplicado.png");

        // ---------- Paso 12: producto agotado ----------
        fillRegister(d, new String[] {"2020", "Plátano maduro (kg)", "Frutas", "890.00", "0"});
        d.click("register-submit");
        d.check("P12", service.findByCode(2020).map(Product::isAgotado).orElse(false) && service.productCount() == 9
                        && service.rotationCount() == 4,
                "Producto agotado 2020 (cantidad 0) aceptado; sin rotaciones nuevas");

        // ---------- Pasos 4-5 · E03: inventario ordenado ----------
        d.click(View.INVENTORY.navId());
        List<Integer> expectedOrder = List.of(2010, 2020, 2030, 2040, 2050, 2060, 2070, 2080, 2090);
        d.check("P04-P05-E03", tableCodes(d).equals(expectedOrder) && text(d, "inventory-count").equals("9 productos"),
                "Inventario en inorden ascendente: " + expectedOrder);
        d.capture("E03-inventario-ordenado.png");

        // ---------- Pasos 6-7 · E07, E08: búsquedas ----------
        d.click(View.SEARCH.navId());
        d.type("search-code", "2060");
        d.click("search-button");
        d.check("P06-E07", d.exists("search-found") && text(d, "search-product-name").equals("Queso fresco 500 g"),
                "Búsqueda existente: 2060 Queso fresco 500 g");
        d.capture("E07-busqueda-exitosa.png");
        d.type("search-code", "2100");
        d.click("search-button");
        d.check("P07-E08", d.exists("search-not-found"), "Búsqueda inexistente: 2100 no encontrado");
        d.capture("E08-busqueda-inexistente.png");

        // ---------- Pasos 8-9 · E09: actualización de los cuatro campos, código bloqueado ----------
        d.type("search-code", "2060");
        d.click("search-button");
        AvlNodeSnapshot structureBefore = service.treeSnapshot().orElseThrow();
        d.click("search-update");
        TextField code = d.node("update-code");
        boolean locked = d.fx(() -> code.isDisabled() && code.getText().equals("2060"));
        d.type("update-name", "Queso semiduro 1 kg");
        ComboBox<String> updateCategory = d.node("update-category");
        d.fxRun(() -> updateCategory.getEditor().setText("Quesos"));
        d.type("update-price", "4500.00");
        d.type("update-quantity", "6");
        d.capture("E09-actualizacion-codigo-bloqueado.png");
        d.click("update-save");
        Product updated = service.findByCode(2060).orElseThrow();
        d.check("P08-P09", locked && updated.equals(new Product(2060, "Queso semiduro 1 kg", "Quesos",
                        new BigDecimal("4500.00"), 6)) && structureBefore.equals(service.treeSnapshot().orElseThrow()),
                "Nombre, categoría, precio y cantidad actualizados; código 2060 bloqueado y estructura intacta");

        // ---------- Pasos 13-14 · E10, E11: cancelar y confirmar eliminación ----------
        d.click(View.INVENTORY.navId());
        clickRow(d, "delete-2040");
        d.capture("E10-confirmacion-eliminacion.png");
        d.click("delete-cancel");
        d.check("P13", service.findByCode(2040).isPresent() && service.productCount() == 9,
                "Cancelar la eliminación de 2040 no cambia nada");
        clickRow(d, "delete-2070");
        d.click("delete-confirm");
        // A mano: 2070 tiene dos hijos (2060 y 2090→2080); el sucesor 2080 ocupa su lugar; sin rotaciones.
        AvlNodeSnapshot root = service.treeSnapshot().orElseThrow();
        d.check("P14-E11", service.findByCode(2070).isEmpty() && service.productCount() == 8
                        && root.codigo() == 2050 && root.derecho().codigo() == 2080 && service.rotationCount() == 4
                        && tableCodes(d).equals(List.of(2010, 2020, 2030, 2040, 2050, 2060, 2080, 2090)),
                "Eliminación confirmada de 2070 (dos hijos): sucesor 2080 en su lugar; inventario sincronizado");
        d.capture("E11-inventario-despues-de-eliminar.png");

        // ---------- Pasos 15-17 · E12, E13, E14: visualizador, recorridos y verificación ----------
        d.click(View.TREE.navId());
        TreeVisualizerView treeView = d.fx(() -> (TreeVisualizerView) shell.view(View.TREE).orElseThrow());
        TreeCanvas canvas = treeView.canvas();
        d.check("P15-E12", d.fx(canvas::drawnNodeCount) == 8 && d.fx(canvas::drawnEdgeCount) == 7
                        && d.fx(() -> canvas.layout().root().map(TreeLayout.PlacedNode::code).orElse(-1)) == 2050
                        && d.fx(() -> canvas.drawnTexts(2020)).equals(List.of("2020", "h=1", "FB=0"))
                        && d.fx(() -> canvas.drawnTexts(2010)).equals(List.of("2010", "h=2", "FB=−1"))
                        && d.fx(() -> canvas.drawnTexts(2050)).equals(List.of("2050", "h=4", "FB=+1")),
                "Visualizador: 8 nodos, 7 conexiones, raíz 2050 (h=4, FB=+1), 2010 (h=2, FB=−1), 2020 (h=1, FB=0)");
        d.capture("E12-visualizador-avl.png");
        // A mano: árbol 2050(2030(2010(·,2020),2040), 2080(2060,2090)).
        String in = "2010, 2020, 2030, 2040, 2050, 2060, 2080, 2090";
        String pre = "2050, 2030, 2010, 2020, 2040, 2080, 2060, 2090";
        String post = "2020, 2010, 2040, 2030, 2060, 2090, 2080, 2050";
        selectToggle(d, "traversal-preorder");
        boolean preOk = sequence(d, "traversal-sequence").equals(pre);
        selectToggle(d, "traversal-postorder");
        boolean postOk = sequence(d, "traversal-sequence").equals(post);
        selectToggle(d, "traversal-inorder");
        boolean inOk = sequence(d, "traversal-sequence").equals(in);
        for (int i = 0; i < 5; i++) {
            d.click("traversal-next");
        }
        d.check("P16-E13", inOk && preOk && postOk && text(d, "traversal-step").equals("Paso 5 de 8"),
                "Recorridos reales: inorden " + in + " · preorden " + pre + " · postorden " + post);
        d.capture("E13-recorridos.png");
        d.click("tree-verify");
        d.check("P17-E14", text(d, "tree-verification-status").equals("AVL válido")
                        && text(d, "tree-verification").contains("Recalculado: 8 nodos, altura 4"),
                "Verificación integral real: AVL válido, 8 nodos, altura 4");
        d.capture("E14-verificacion-integral.png");

        // ---------- Paso 18 · E02, E15: Dashboard y Estadísticas ----------
        // A mano: unidades 40+25+18+12+6+30+6+0 = 137; agotados 1 (2020);
        // valor 50,000.00 + 34,887.50 + 70,020.00 + 19,800.00 + 27,000.00 + 65,700.00 + 25,200.00 + 0 = 292,607.50.
        d.click(View.DASHBOARD.navId());
        d.check("P18-E02", text(d, "dash-products-value").equals("8") && text(d, "dash-value-value").equals("₡292,607.50")
                        && text(d, "dash-height-value").equals("4") && text(d, "dash-balance-value").equals("Balanceado")
                        && text(d, "dash-units").equals("137") && text(d, "dash-soldout").equals("1")
                        && text(d, "dash-rotations").equals("4") && text(d, "dash-root").equals("2050"),
                "Dashboard: 8 productos, ₡292,607.50, altura 4, balanceado, 137 unidades, 1 agotado, 4 rotaciones");
        d.capture("E02-dashboard-con-productos.png");
        d.click(View.STATISTICS.navId());
        List<String> expectedStats = List.of("8", "137", "1", "₡292,607.50", "4", "8", "Balanceado", "4");
        List<String> stats = statistics(d);
        d.check("P18-E15", stats.equals(expectedStats), "EST-01..08 esperados " + expectedStats + " · mostrados " + stats);
        d.capture("E15-estadisticas.png");

        // ---------- Auditoría visual con datos, 1440×900 ----------
        audit(d, shell, "1440x900");

        // ---------- Pasos 19-20 · E16–E23: laboratorio completo y aislamiento ----------
        List<Product> productsBefore = service.productsInOrder();
        AvlNodeSnapshot snapshotBefore = service.treeSnapshot().orElseThrow();
        long rotationsBefore = service.rotationCount();
        d.click(View.LABORATORY.navId());
        LaboratoryView lab = d.fx(() -> (LaboratoryView) shell.view(View.LABORATORY).orElseThrow());
        d.click("lab-run-all");
        waitUntil(d, () -> !d.fx(lab::isRunning), 120_000);
        d.settle(300);
        d.check("P19-E23", text(d, "lab-summary-headline").startsWith("12 de 12 escenarios PASS · 288 de 288"),
                "Laboratorio completo: " + text(d, "lab-summary-headline"));
        d.capture("E23-resumen-laboratorio.png");
        d.click("lab-summary-close");
        String[][] labShots = {{"ROT-LL", "E16-rotacion-ll.png", "1"}, {"ROT-RR", "E17-rotacion-rr.png", "1"},
                {"ROT-LR", "E18-rotacion-lr.png", "2"}, {"ROT-RL", "E19-rotacion-rl.png", "2"},
                {"DEL-TWO", "E20-eliminacion-dos-hijos.png", "0"}, {"DEL-REBALANCE", "E21-rebalanceo-eliminacion.png", "1"},
                {"BULK-ASC", "E22-carga-1000.png", "990"}};
        for (String[] shot : labShots) {
            d.click("lab-item-" + shot[0]);
            scrollToBottom(d, "view-laboratory");
            d.check("LAB-" + shot[0], text(d, "lab-item-status-" + shot[0]).equals("PASS")
                            && text(d, "lab-metric-rotations").equals(shot[2]),
                    shot[0] + ": PASS con " + shot[2] + " rotaciones (valor esperado independiente)");
            d.capture(shot[1]);
        }
        audit(d, shell, "1440x900-laboratorio");
        d.check("P20", productsBefore.equals(service.productsInOrder())
                        && snapshotBefore.equals(service.treeSnapshot().orElseThrow())
                        && rotationsBefore == service.rotationCount() && statistics(d).equals(expectedStats),
                "Inventario comercial intacto tras el laboratorio (productos, estructura, rotaciones y EST-01..08)");

        // ---------- Tamaño mínimo y ventana maximizada ----------
        d.fxRun(() -> {
            stage.setWidth(AvlMarketApp.MIN_WIDTH);
            stage.setHeight(AvlMarketApp.MIN_HEIGHT);
        });
        d.settle(700);
        audit(d, shell, "1100x700");
        d.click(View.INVENTORY.navId());
        d.capture("X01-inventario-1100x700.png");
        d.fxRun(() -> stage.setMaximized(true));
        d.settle(900);
        boolean maximized = d.fx(stage::isMaximized);
        audit(d, shell, "maximizada");
        d.click(View.DASHBOARD.navId());
        d.capture("X02-dashboard-maximizada.png");
        d.fxRun(() -> stage.setMaximized(false));
        d.settle(700);
        d.check("WINDOW", maximized && d.fx(() -> !stage.isMaximized()) && d.fx(() -> d.scene().getWidth() >= 1000),
                "La ventana se maximiza y se restaura conservando el AppShell");

        d.writeLog("verificacion-m08-integral.txt", "AVL Market — M08 prueba integral y evidencias finales. Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " | Java " + System.getProperty("java.version") + " | JavaFX " + System.getProperty("javafx.runtime.version")
                + "\nDatos de prueba creados solo para esta ejecución; la aplicación entregada inicia vacía.");
        FxDriver.exit(d.failures() == 0 ? 0 : 1);
    }

    /** Auditoría visual de las siete vistas: textos recortados, botones fuera de la ventana, imágenes deformadas. */
    private static void audit(FxDriver d, AppShell shell, String size) {
        List<String> problems = new ArrayList<>();
        for (View view : View.values()) {
            d.click(view.navId());
            d.settle(200);
            problems.addAll(d.fx(() -> {
                List<String> found = new ArrayList<>();
                double width = d.scene().getWidth();
                for (Node node : d.scene().getRoot().lookupAll("*")) {
                    if (!visible(node)) {
                        continue;
                    }
                    if (node instanceof Labeled labeled && !(node instanceof Cell) && labeled.getText() != null) {
                        Node rendered = labeled.lookup(".text");
                        String original = labeled.getText();
                        if (rendered instanceof Text shown && !original.endsWith("...") && !original.endsWith("…")
                                && (shown.getText().endsWith("...") || shown.getText().endsWith("…"))) {
                            found.add(view.title() + ": texto recortado «" + original + "» (ancho "
                                    + Math.round(labeled.getWidth()) + " de " + Math.round(labeled.prefWidth(-1)) + " px)");
                        }
                    }
                    if (node instanceof ButtonBase button) {
                        Bounds bounds = button.localToScene(button.getBoundsInLocal());
                        if (bounds.getMaxX() > width + 0.5 || bounds.getMinX() < -0.5) {
                            found.add(view.title() + ": botón fuera de la ventana «" + button.getText() + "»");
                        }
                    }
                    if (node instanceof ImageView image && image.getImage() != null && !image.isPreserveRatio()) {
                        found.add(view.title() + ": imagen sin proporción conservada");
                    }
                }
                return found;
            }));
        }
        d.check("VISUAL-" + size, problems.isEmpty(), "Auditoría visual de 7 vistas (" + size + "): " +
                (problems.isEmpty() ? "sin textos recortados, botones fuera de la ventana ni imágenes deformadas" : problems));
    }

    private static boolean visible(Node node) {
        for (Node current = node; current != null; current = current.getParent()) {
            if (!current.isVisible()) {
                return false;
            }
        }
        return node.getScene() != null;
    }

    private static void fillRegister(FxDriver d, String[] row) {
        d.type("register-code", row[0]);
        d.type("register-name", row[1]);
        ComboBox<String> category = d.node("register-category");
        d.fxRun(() -> category.getEditor().setText(row[2]));
        d.type("register-price", row[3]);
        d.type("register-quantity", row[4]);
    }

    private static void clickRow(FxDriver d, String buttonId) {
        int code = Integer.parseInt(buttonId.substring(buttonId.indexOf('-') + 1));
        @SuppressWarnings("unchecked")
        TableView<Product> table = d.node("inventory-table");
        d.fxRun(() -> table.getItems().stream().filter(p -> p.codigo() == code).findFirst().ifPresent(table::scrollTo));
        d.settle(250);
        d.click(buttonId);
    }

    @SuppressWarnings("unchecked")
    private static List<Integer> tableCodes(FxDriver d) {
        TableView<Product> table = d.node("inventory-table");
        return d.fx(() -> table.getItems().stream().map(Product::codigo).toList());
    }

    private static void selectToggle(FxDriver d, String id) {
        ToggleButton toggle = d.node(id);
        d.fxRun(() -> toggle.setSelected(true));
        d.settle(150);
    }

    private static String sequence(FxDriver d, String id) {
        FlowPane chips = d.node(id);
        return d.fx(() -> chips.getChildren().stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(", ")));
    }

    private static List<String> statistics(FxDriver d) {
        d.click(View.STATISTICS.navId());
        List<String> values = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            values.add(text(d, "est-0" + i + "-value"));
        }
        return values;
    }

    private static void scrollToBottom(FxDriver d, String id) {
        Node node = d.node(id);
        d.fxRun(() -> {
            for (Parent parent = node.getParent(); parent != null; parent = parent.getParent()) {
                if (parent instanceof ScrollPane scroll) {
                    scroll.setVvalue(1.0);
                    return;
                }
            }
        });
        d.settle(300);
    }

    private static String text(FxDriver d, String id) {
        Node node = d.node(id);
        return d.fx(() -> node instanceof Label label ? label.getText()
                : node.lookupAll(".label").stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" ")));
    }

    private static void waitUntil(FxDriver d, BooleanSupplier condition, long timeoutMillis) {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) {
                throw new IllegalStateException("Tiempo de espera agotado");
            }
            d.settle(150);
        }
    }
}
