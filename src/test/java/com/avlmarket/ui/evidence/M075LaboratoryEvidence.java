package com.avlmarket.ui.evidence;

import com.avlmarket.laboratory.LaboratoryCheck;
import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.lab.LaboratoryView;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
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
 * Evidencias y prueba gráfica de M07.5 (Laboratorio). Opera la aplicación real con sus botones y verifica
 * los resultados mostrados contra valores esperados literales e independientes. Comprueba además que el
 * inventario comercial (productos, estructura, recorridos, rotaciones y estadísticas) no cambia.
 */
public final class M075LaboratoryEvidence {

    private record Expected(String id, String root, String nodes, String height, String rotations, String inOrder) {
    }

    private M075LaboratoryEvidence() {
    }

    public static void main(String[] args) throws Exception {
        FxDriver d = new FxDriver(Path.of("docs", "evidencias", "m07.5"));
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

        // ---------- Inventario comercial previo (para demostrar el aislamiento) ----------
        d.fxRun(() -> {
            for (int code : new int[] {30, 20, 10, 40, 50}) {
                service.register(new Product(code, "Comercial " + code, "Abarrotes", new BigDecimal("1250.50"), code % 3));
            }
        });
        CommercialState before = CommercialState.capture(d, service);

        // ---------- 1. Estado inicial ----------
        d.click(View.LABORATORY.navId());
        LaboratoryView lab = d.fx(() -> (LaboratoryView) shell.view(View.LABORATORY).orElseThrow());
        List<String> ids = List.of("ROT-LL", "ROT-RR", "ROT-LR", "ROT-RL", "DEL-LEAF", "DEL-ONE", "DEL-TWO",
                "DEL-MISSING", "DEL-REBALANCE", "VALIDATION", "BULK-ASC", "BULK-DESC");
        boolean allPending = ids.stream().allMatch(id -> text(d, "lab-item-status-" + id).equals("Pendiente"));
        d.check("INIT-1", allPending && text(d, "lab-summary").equals("0 de 12 ejecutados")
                        && text(d, "lab-status-banner").contains("Pendiente") && d.fx(() -> lab.result("ROT-LL").isEmpty()),
                "Estado inicial: los 12 escenarios pendientes y ningún resultado mostrado");
        d.capture("01-laboratorio-inicial.png");

        // ---------- 2-5. Rotaciones ----------
        List<Expected> rotations = List.of(
                new Expected("ROT-LL", "20", "3", "2", "1", "10, 20, 30"),
                new Expected("ROT-RR", "20", "3", "2", "1", "10, 20, 30"),
                new Expected("ROT-LR", "20", "3", "2", "2", "10, 20, 30"),
                new Expected("ROT-RL", "20", "3", "2", "2", "10, 20, 30"));
        String[] files = {"02-rotacion-ll.png", "03-rotacion-rr.png", "04-rotacion-lr.png", "05-rotacion-rl.png"};
        for (int i = 0; i < rotations.size(); i++) {
            Expected expected = rotations.get(i);
            runScenario(d, lab, expected.id());
            checkResult(d, lab, expected);
            d.check(expected.id() + "-TRAV", sequence(d, "lab-seq-preorder").equals("20, 10, 30")
                            && sequence(d, "lab-seq-postorder").equals("10, 30, 20"),
                    "Preorden 20, 10, 30 y postorden 10, 30, 20 mostrados desde el resultado real");
            if (i == 0) {
                d.click("lab-step-next");
                d.click("lab-step-next");
                d.check("ROT-LL-STEP", text(d, "lab-step-label").equals("Paso 2 de 3"),
                        "Recorrido paso a paso (TraversalPlayer) sobre el árbol del laboratorio");
            }
            d.capture(files[i]);
        }

        // ---------- 6-8. Eliminaciones ----------
        List<Expected> deletions = List.of(
                new Expected("DEL-LEAF", "20", "2", "2", "0", "20, 30"),
                new Expected("DEL-ONE", "20", "3", "2", "0", "10, 20, 25"),
                new Expected("DEL-TWO", "25", "4", "3", "0", "10, 25, 30, 40"),
                new Expected("DEL-MISSING", "20", "3", "2", "0", "10, 20, 30"),
                new Expected("DEL-REBALANCE", "20", "4", "3", "1", "10, 20, 25, 30"));
        for (Expected expected : deletions) {
            runScenario(d, lab, expected.id());
            checkResult(d, lab, expected);
            switch (expected.id()) {
                case "DEL-LEAF" -> d.capture("06-eliminacion-hoja.png");
                case "DEL-TWO" -> {
                    d.capture("07-eliminacion-dos-hijos.png");
                    selectTab(d, 1);
                    d.check("DEL-TWO-SUCC", tableHas(d, "Registro comercial completo del sucesor", "Queso fresco 500 g"),
                            "La tabla muestra el registro comercial completo del sucesor 25 conservado");
                    d.capture("07b-eliminacion-dos-hijos-comprobaciones.png");
                    selectTab(d, 0);
                }
                case "DEL-REBALANCE" -> d.capture("08-rebalanceo-eliminacion.png");
                default -> { }
            }
        }

        // ---------- 9. Validaciones ----------
        runScenario(d, lab, "VALIDATION");
        d.check("VALIDATION", text(d, "lab-item-status-VALIDATION").equals("PASS")
                        && tableRows(d).stream().filter(c -> c.description().endsWith(" rechazado")
                        && c.actual().equals("rechazado")).count() == 11
                        && tableHas(d, "Código duplicado 20", "rechazado") && text(d, "lab-metric-nodes").equals("4"),
                "Duplicado, 10 entradas inválidas y actualización inválida rechazados; solo el agotado válido se agrega (4 nodos)");
        selectTab(d, 1);
        d.capture("09-validaciones-rechazadas.png");
        selectTab(d, 0);

        // ---------- 10. Carga de 1.000 códigos ----------
        d.click("lab-item-BULK-ASC");
        Button run = d.node("lab-run");
        Button runAll = d.node("lab-run-all");
        Button firstItem = d.node("lab-item-ROT-LL");
        Node progress = d.node("lab-progress");
        // Se pulsa y se inspecciona en el mismo turno del hilo de JavaFX: la tarea aún no puede haber terminado.
        boolean disabledWhileRunning = d.fx(() -> {
            run.fire();
            return lab.isRunning() && run.isDisabled() && runAll.isDisabled() && firstItem.isDisabled()
                    && progress.isVisible();
        });
        waitUntil(d, () -> !d.fx(lab::isRunning), 60_000);
        d.check("BULK-CONTROLS", disabledWhileRunning && d.fx(() -> !run.isDisabled() && !runAll.isDisabled()
                        && !firstItem.isDisabled()),
                "Durante la ejecución los controles incompatibles se deshabilitan y luego se restauran");
        checkResult(d, lab, new Expected("BULK-ASC", null, "1000", "10", "990", null));
        d.check("BULK-NO-RENDER", d.fx(lab.canvas()::drawnNodeCount) == 0
                        && text(d, "lab-metric-render").equals("no dibujado") && d.exists("lab-render-tree"),
                "Las 1.000 inserciones no se dibujan; el árbol se ofrece bajo demanda");
        String bulkDuration = text(d, "lab-metric-duration");
        List<String> bulkTruncated = truncatedLabels(d, "view-laboratory");
        d.check("BULK-TRUNC", bulkTruncated.isEmpty(), "Resultado de 1.000 nodos sin textos ni botones recortados: " + bulkTruncated);
        d.capture("10-carga-1000.png");
        d.click("lab-render-tree");
        d.settle(800);
        d.check("BULK-RENDER", d.fx(lab.canvas()::drawnNodeCount) == 1000 && text(d, "lab-metric-render").endsWith(" ms"),
                "Visualización opcional: 1.000 nodos dibujados una sola vez (escenario " + bulkDuration
                        + ", renderizado " + text(d, "lab-metric-render") + ")");
        d.capture("10b-carga-1000-arbol.png");
        runScenario(d, lab, "BULK-DESC");
        checkResult(d, lab, new Expected("BULK-DESC", null, "1000", "10", "990", null));

        // ---------- Reinicio y repetición ----------
        d.click("lab-reset");
        boolean reset = ids.stream().allMatch(id -> text(d, "lab-item-status-" + id).equals("Pendiente"));
        d.check("RESET", reset && text(d, "lab-summary").equals("0 de 12 ejecutados") && d.fx(() -> lab.result("ROT-LL").isEmpty()),
                "Reiniciar resultados devuelve todos los escenarios a pendiente");
        runScenario(d, lab, "ROT-LR");
        checkResult(d, lab, new Expected("ROT-LR", "20", "3", "2", "2", "10, 20, 30"));
        runScenario(d, lab, "ROT-LR");
        d.check("REPEAT", text(d, "lab-metric-rotations").equals("2"),
                "Repetir LR vuelve a dar 2 rotaciones: cada ejecución usa un árbol nuevo");

        // ---------- Ejecutar todas ----------
        d.click("lab-run-all");
        waitUntil(d, () -> !d.fx(lab::isRunning), 120_000);
        d.settle(300);
        boolean allPass = ids.stream().allMatch(id -> text(d, "lab-item-status-" + id).equals("PASS"));
        d.check("RUN-ALL", d.exists("lab-summary-dialog") && allPass
                        && text(d, "lab-summary-headline").startsWith("12 de 12 escenarios PASS")
                        && text(d, "lab-summary").equals("12 de 12 ejecutados · 12 PASS · 0 FAIL · 0 ERROR"),
                "Ejecutar todas: " + text(d, "lab-summary-headline"));
        d.capture("12-ejecutar-todas-resumen.png");
        d.click("lab-summary-close");
        d.click("lab-item-DEL-TWO");
        List<String> truncatedWide = truncatedLabels(d, "view-laboratory");
        d.check("WIDE-SIZE", truncatedWide.isEmpty(), "1440×900 tras ejecutar todo: etiquetas truncadas: " + truncatedWide);

        // ---------- Aislamiento del inventario comercial ----------
        CommercialState after = CommercialState.capture(d, service);
        d.check("ISOLATION", before.equals(after), "Inventario comercial intacto tras todos los escenarios: " + after.summary());
        d.click(View.LABORATORY.navId());

        // ---------- 11. Tamaño mínimo ----------
        d.fxRun(() -> {
            stage.setWidth(AvlMarketApp.MIN_WIDTH);
            stage.setHeight(AvlMarketApp.MIN_HEIGHT);
        });
        d.settle(700);
        d.click("lab-item-ROT-LL");
        d.settle(300);
        List<String> truncated = truncatedLabels(d, "view-laboratory");
        Node list = d.node("lab-scenarios");
        Node detail = d.node("lab-detail");
        boolean disjoint = d.fx(() -> {
            Bounds a = list.localToScene(list.getBoundsInLocal());
            Bounds b = detail.localToScene(detail.getBoundsInLocal());
            return a.getMaxX() <= b.getMinX();
        });
        // Recorte por borde: los controles del recorrido deben quedar dentro del ancho de la tarjeta de resultado.
        Node card = d.node("lab-result-card");
        Node resetStep = d.node("lab-step-reset");
        boolean insideCard = d.fx(() -> resetStep.localToScene(resetStep.getBoundsInLocal()).getMaxX()
                <= card.localToScene(card.getBoundsInLocal()).getMaxX() + 0.5);
        d.check("MIN-SIZE", truncated.isEmpty() && disjoint && insideCard,
                "1100×700: lista y detalle sin superposición; controles dentro de la tarjeta; etiquetas truncadas: " + truncated);
        d.capture("11-laboratorio-tamano-minimo.png");

        d.writeLog("verificacion-m07.5.txt", "AVL Market — Evidencia M07.5 (Laboratorio). Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " | Java " + System.getProperty("java.version") + " | JavaFX " + System.getProperty("javafx.runtime.version")
                + "\nInventario comercial de prueba: 30, 20, 10, 40, 50 (solo para demostrar el aislamiento).");
        FxDriver.exit(d.failures() == 0 ? 0 : 1);
    }

    /** Estado observable del inventario comercial y de las estadísticas mostradas. */
    private record CommercialState(List<Product> products, List<Product> pre, List<Product> post, AvlNodeSnapshot snapshot,
                                   int count, int height, long rotations, List<String> statistics) {

        static CommercialState capture(FxDriver d, InventoryService service) {
            d.click(View.STATISTICS.navId());
            List<String> stats = new ArrayList<>();
            for (int i = 1; i <= 8; i++) {
                stats.add(text(d, "est-0" + i + "-value"));
            }
            return d.fx(() -> new CommercialState(service.productsInOrder(), service.productsPreOrder(),
                    service.productsPostOrder(), service.treeSnapshot().orElse(null), service.productCount(),
                    service.treeHeight(), service.rotationCount(), stats));
        }

        String summary() {
            return count + " productos, altura " + height + ", " + rotations + " rotaciones, estadísticas " + statistics;
        }
    }

    private static void runScenario(FxDriver d, LaboratoryView lab, String id) {
        d.click("lab-item-" + id);
        d.click("lab-run");
        waitUntil(d, () -> !d.fx(lab::isRunning), 60_000);
        d.settle(250);
    }

    private static void checkResult(FxDriver d, LaboratoryView lab, Expected expected) {
        String status = text(d, "lab-item-status-" + expected.id());
        boolean ok = status.equals("PASS") && text(d, "lab-status-banner").startsWith("PASS")
                && text(d, "lab-metric-nodes").equals(expected.nodes())
                && text(d, "lab-metric-height").equals(expected.height())
                && text(d, "lab-metric-rotations").equals(expected.rotations())
                && (expected.root() == null || text(d, "lab-metric-root").equals(expected.root()))
                && (expected.inOrder() == null || sequence(d, "lab-seq-inorder").equals(expected.inOrder()))
                && tableRows(d).stream().allMatch(LaboratoryCheck::passed) && !tableRows(d).isEmpty();
        int expectedNodes = Integer.parseInt(expected.nodes());
        boolean drawn = expectedNodes > 63 || d.fx(lab.canvas()::drawnNodeCount) == expectedNodes;
        d.check(expected.id(), ok && drawn, "Mostrado: " + status + " · raíz " + text(d, "lab-metric-root") + " · nodos "
                + text(d, "lab-metric-nodes") + " · altura " + text(d, "lab-metric-height") + " · rotaciones "
                + text(d, "lab-metric-rotations") + " · " + tableRows(d).size() + " comprobaciones · duración "
                + text(d, "lab-metric-duration") + " (esperado: raíz " + expected.root() + ", nodos " + expected.nodes()
                + ", altura " + expected.height() + ", rotaciones " + expected.rotations() + ")");
    }

    private static void selectTab(FxDriver d, int index) {
        TabPane tabs = d.node("lab-tabs");
        d.fxRun(() -> tabs.getSelectionModel().select(index));
        d.settle(250);
    }

    @SuppressWarnings("unchecked")
    private static List<LaboratoryCheck> tableRows(FxDriver d) {
        TableView<LaboratoryCheck> table = d.node("lab-checks-table");
        return d.fx(() -> List.copyOf(table.getItems()));
    }

    private static boolean tableHas(FxDriver d, String descriptionStart, String actualContains) {
        return tableRows(d).stream().anyMatch(c -> c.description().startsWith(descriptionStart)
                && c.actual().contains(actualContains) && c.passed());
    }

    private static String sequence(FxDriver d, String id) {
        FlowPane chips = d.node(id);
        return d.fx(() -> chips.getChildren().stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(", ")));
    }

    private static String text(FxDriver d, String id) {
        Node node = d.node(id);
        return d.fx(() -> node instanceof Label label ? label.getText()
                : node.lookupAll(".label").stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" ")));
    }

    /** Etiquetas cuyo texto renderizado fue recortado («...», recorte por defecto de JavaFX, o «…»). */
    private static List<String> truncatedLabels(FxDriver d, String rootId) {
        Node root = d.node(rootId);
        return d.fx(() -> root.lookupAll("*").stream()
                .filter(Node::isVisible)
                .filter(n -> n instanceof javafx.scene.control.Labeled && !(n instanceof javafx.scene.control.Cell))
                .map(n -> (javafx.scene.control.Labeled) n)
                .filter(label -> {
                    Node rendered = label.lookup(".text");
                    return rendered instanceof Text text && label.getText() != null
                            && !label.getText().endsWith("…") && !label.getText().endsWith("...")
                            && (text.getText().endsWith("…") || text.getText().endsWith("..."));
                })
                .map(javafx.scene.control.Labeled::getText).toList());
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
