package com.avlmarket.ui.evidence;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.structure.AvlVerificationResult;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import com.avlmarket.ui.tree.TreeCanvas;
import com.avlmarket.ui.tree.TreeLayout;
import com.avlmarket.ui.tree.TreeVisualizerView;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Evidencias y prueba gráfica de M07.3: visualizador, recorridos y verificación integral sobre la
 * aplicación real. Las inserciones de preparación usan el servicio compartido (en el hilo de
 * JavaFX); la rotación LL de la evidencia 03 se registra mediante el formulario Registrar y la
 * eliminación de la raíz mediante el diálogo de Inventario.
 */
public final class M073TreeEvidence {

    private M073TreeEvidence() {
    }

    public static void main(String[] args) throws Exception {
        FxDriver d = new FxDriver(Path.of("docs", "evidencias", "m07.3"));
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

        // ---------- 1. Árbol vacío ----------
        d.click(View.TREE.navId());
        TreeVisualizerView view = d.fx(() -> (TreeVisualizerView) shell.view(View.TREE).orElseThrow());
        TreeCanvas canvas = view.canvas();
        d.check("EMPTY-1", d.exists("tree-empty") && d.fx(canvas::drawnNodeCount) == 0
                        && text(d, "tree-metric-nodes").equals("0") && text(d, "tree-metric-height").equals("0"),
                "Árbol vacío: ilustración, 0 nodos, altura 0 y sin nodos ficticios");
        d.click("tree-verify");
        d.check("EMPTY-2", text(d, "tree-verification-status").equals("AVL válido"),
                "Un árbol vacío se verifica como válido (resultado real de verifyIntegrity)");
        d.capture("01-arbol-vacio.png");

        // ---------- 3. Rotación LL registrada desde la interfaz ----------
        d.fxRun(() -> {
            service.register(product(30, "Arroz blanco 1 kg", "Abarrotes", "1250.00", 40));
            service.register(product(20, "Frijoles negros 800 g", "Abarrotes", "1395.50", 25));
        });
        d.settle(400);
        d.check("ROT-1", rootDrawn(d, canvas) == 30 && service.rotationCount() == 0,
                "Antes de la rotación la raíz dibujada es 30 (insertados 30, 20)");
        d.capture("03a-antes-de-rotacion.png");
        d.click(View.REGISTER.navId());
        d.type("register-code", "10");
        d.type("register-name", "Café molido 500 g");
        ComboBox<String> category = d.node("register-category");
        d.fxRun(() -> category.getEditor().setText("Bebidas"));
        d.type("register-price", "3890.00");
        d.type("register-quantity", "18");
        d.click("register-submit");
        int rebuildsBeforeShow = d.fx(canvas::rebuildCount);
        d.click(View.TREE.navId());
        d.settle(400);
        d.check("ROT-2", rootDrawn(d, canvas) == 20 && service.rotationCount() == 1
                        && text(d, "tree-metric-root").equals("20") && text(d, "tree-metric-rotations").equals("1"),
                "Tras registrar 10 en Registrar: rotación LL, la raíz cambia a 20 y se cuenta 1 rotación");
        d.check("ROT-3", d.fx(canvas::rebuildCount) == rebuildsBeforeShow + 1,
                "Mientras la vista estaba oculta no se redibujó; al volver se reconstruyó una sola vez");
        checkFaithful(d, service, canvas, "ROT-4");
        d.capture("03-arbol-tras-rotacion-ll.png");

        // ---------- 2. Árbol de varios niveles ----------
        String[][] more = {
                {"40", "Aceite vegetal 1 L", "Abarrotes", "2190.00", "30"},
                {"50", "Leche entera 1 L", "Lácteos", "845.00", "0"},
                {"5", "Sal refinada 1 kg", "Abarrotes", "450.00", "60"},
                {"25", "Queso fresco 500 g", "Lácteos", "2950.00", "9"},
                {"35", "Pan cuadrado integral", "Panadería", "1650.00", "12"},
                {"45", "Huevos (30 unidades)", "Abarrotes", "4200.00", "6"},
                {"60", "Pechuga de pollo (kg)", "Carnes", "3750.00", "15"},
                {"15", "Plátano maduro (kg)", "Frutas", "890.00", "0"},
                {"55", "Yogur natural 1 L", "Lácteos", "1290.00", "8"},
                {"1", "Azúcar 2 kg", "Abarrotes", "1590.00", "20"},
        };
        int rebuildsBeforeBatch = d.fx(canvas::rebuildCount);
        d.fxRun(() -> {
            for (String[] row : more) {
                service.register(product(Integer.parseInt(row[0]), row[1], row[2], row[3], Integer.parseInt(row[4])));
            }
        });
        d.settle(500);
        d.check("DYN-1", d.fx(canvas::rebuildCount) == rebuildsBeforeBatch + 1,
                "Diez registros en un mismo pulso producen una sola reconstrucción del dibujo");
        checkFaithful(d, service, canvas, "MULTI");
        d.check("MULTI-H", text(d, "tree-metric-height").equals(String.valueOf(service.treeHeight()))
                        && text(d, "tree-metric-nodes").equals(String.valueOf(service.productCount())),
                "Métricas: " + service.productCount() + " nodos, altura " + service.treeHeight()
                        + ", " + service.rotationCount() + " rotaciones");
        int inspected = service.productsInOrder().get(3).codigo();
        Node inspectedNode = d.node("tree-node-" + inspected);
        d.fxRun(() -> inspectedNode.fireEvent(new javafx.scene.input.MouseEvent(
                javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, false, null)));
        d.settle(200);
        d.check("INSPECT", text(d, "tree-inspector").contains(service.findByCode(inspected).orElseThrow().nombre()),
                "Al hacer clic en el nodo " + inspected + " se inspecciona su producto real");
        d.capture("02-arbol-varios-niveles.png");

        // ---------- Actualización comercial: no redibuja ----------
        int rebuildsBeforeUpdate = d.fx(canvas::rebuildCount);
        d.fxRun(() -> service.update(inspected, "Producto actualizado (prueba)", "Abarrotes", new BigDecimal("999.00"), 3));
        d.settle(300);
        d.check("DYN-2", d.fx(canvas::rebuildCount) == rebuildsBeforeUpdate
                        && text(d, "tree-inspector").contains("Producto actualizado (prueba)"),
                "Una actualización comercial no redibuja el árbol, pero el inspector muestra el dato nuevo");

        // ---------- 4-6. Recorridos ----------
        captureTraversal(d, service.productsInOrder(), "traversal-inorder", "04-recorrido-inorden.png", "TRAV-IN", 4, canvas);
        captureTraversal(d, service.productsPreOrder(), "traversal-preorder", "05-recorrido-preorden.png", "TRAV-PRE", 3, canvas);
        captureTraversal(d, service.productsPostOrder(), "traversal-postorder", "06-recorrido-postorden.png", "TRAV-POST", 5, canvas);

        // ---------- 7. Verificación integral ----------
        AvlNodeSnapshot beforeVerify = service.treeSnapshot().orElseThrow();
        d.click("traversal-inorder");
        d.click("tree-verify");
        AvlVerificationResult real = service.verifyIntegrity();
        d.check("VERIFY-1", real.valid() && text(d, "tree-verification-status").equals("AVL válido")
                        && text(d, "tree-verification-checks").contains("Orden global estricto")
                        && text(d, "tree-verification").contains("Recalculado: " + real.calculatedNodeCount()
                        + " nodos, altura " + real.calculatedHeight()),
                "La tarjeta muestra el resultado real: válido, " + real.calculatedNodeCount() + " nodos, altura "
                        + real.calculatedHeight());
        d.check("VERIFY-2", beforeVerify.equals(service.treeSnapshot().orElseThrow()),
                "Verificar no modifica el árbol (snapshot idéntico)");
        d.capture("07-verificacion-integral.png");

        // ---------- Eliminación de la raíz desde Inventario ----------
        int oldRoot = service.treeSnapshot().orElseThrow().codigo();
        d.click(View.INVENTORY.navId());
        d.fxRun(() -> {
            javafx.scene.control.TableView<?> table = (javafx.scene.control.TableView<?>) d.scene().lookup("#inventory-table");
            for (int i = 0; i < table.getItems().size(); i++) {
                if (((Product) table.getItems().get(i)).codigo() == oldRoot) {
                    table.scrollTo(i);
                }
            }
        });
        d.settle(250);
        d.click("delete-" + oldRoot);
        d.click("delete-confirm");
        d.click(View.TREE.navId());
        d.settle(400);
        d.check("DEL-ROOT", service.findByCode(oldRoot).isEmpty() && rootDrawn(d, canvas) != oldRoot
                        && rootDrawn(d, canvas) == service.treeSnapshot().orElseThrow().codigo()
                        && text(d, "tree-verification-status").equals("Pendiente de verificar"),
                "Al eliminar la raíz " + oldRoot + " el dibujo muestra la nueva raíz "
                        + service.treeSnapshot().orElseThrow().codigo() + " y la verificación queda pendiente");
        checkFaithful(d, service, canvas, "DEL");
        d.capture("09-tras-eliminar-raiz.png");

        // ---------- 8. Estructura grande: 1.000 nodos ----------
        d.click(View.DASHBOARD.navId());
        int rebuildsHidden = d.fx(canvas::rebuildCount);
        long loadStart = System.nanoTime();
        d.fxRun(() -> {
            int missing = 1_000 - service.productCount();
            for (int i = 0; i < missing; i++) {
                int code = 10_001 + i;
                service.register(product(code, "Carga " + code, "Pruebas", "100.00", 1));
            }
        });
        long loadMillis = (System.nanoTime() - loadStart) / 1_000_000;
        d.check("BIG-1", d.fx(canvas::rebuildCount) == rebuildsHidden && service.productCount() == 1_000,
                "Registrar hasta 1.000 productos con la vista oculta no genera redibujos (" + loadMillis + " ms)");
        long renderStart = System.nanoTime();
        d.click(View.TREE.navId());
        long renderMillis = (System.nanoTime() - renderStart) / 1_000_000;
        d.settle(800);
        d.check("BIG-2", d.fx(canvas::rebuildCount) == rebuildsHidden + 1 && d.fx(canvas::drawnNodeCount) == 1_000
                        && d.fx(canvas::drawnEdgeCount) == 999,
                "Al mostrar la vista: una reconstrucción, 1.000 nodos y 999 conexiones (" + renderMillis + " ms incl. pulso)");
        checkFaithful(d, service, canvas, "BIG");
        d.check("BIG-3", d.fx(canvas::zoom) == 1.0 && d.fx(() -> canvas.view().getHvalue() > 0.3
                        && canvas.view().getHvalue() < 0.7),
                "Árbol grande presentado a escala real (legible) y centrado en la raíz");
        d.capture("08b-estructura-grande-100.png");
        d.click("tree-fit");
        d.settle(400);
        d.check("BIG-4", d.fx(canvas::zoom) < 1.0, "«Vista general» muestra la estructura completa (zoom "
                + Math.round(d.fx(canvas::zoom) * 100) + " %)");
        d.capture("08-estructura-grande-vista-general.png");
        d.click("tree-zoom-reset");
        d.settle(300);
        d.check("BIG-5", d.fx(canvas::zoom) == 1.0, "El botón 100 % regresa a la escala real centrada en la raíz");

        // ---------- Tamaño mínimo ----------
        d.fxRun(() -> {
            stage.setWidth(AvlMarketApp.MIN_WIDTH);
            stage.setHeight(AvlMarketApp.MIN_HEIGHT);
        });
        d.settle(700);
        d.capture("10-arbol-tamano-minimo.png");

        d.record("");
        d.record("Datos de prueba: 30, 20 (servicio); 10 (formulario Registrar, rotación LL); 40, 50, 5, 25, 35, 45, 60,"
                + " 15, 55, 1 (servicio); eliminación de la raíz desde Inventario; carga 10001.. hasta 1.000 nodos.");
        d.writeLog("verificacion-m07.3.txt", "AVL Market — Evidencia M07.3 (visualizador AVL). Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " | Java " + System.getProperty("java.version") + " | JavaFX " + System.getProperty("javafx.runtime.version")
                + "\nDatos de prueba creados solo para esta ejecución; la aplicación entregada inicia vacía.");
        FxDriver.exit(d.failures() == 0 ? 0 : 1);
    }

    private static Product product(int code, String name, String category, String price, int quantity) {
        return new Product(code, name, category, new BigDecimal(price), quantity);
    }

    private static String text(FxDriver d, String id) {
        Node node = d.node(id);
        return d.fx(() -> node instanceof Label label ? label.getText()
                : node.lookupAll(".label").stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" ")));
    }

    private static int rootDrawn(FxDriver d, TreeCanvas canvas) {
        return d.fx(() -> canvas.layout().root().map(TreeLayout.PlacedNode::code).orElse(-1));
    }

    /**
     * Correspondencia entre el snapshot real y lo dibujado: cada nodo con su código, altura y FB;
     * cada conexión padre-hijo; hijos a ambos lados; y ninguna superposición entre rectángulos dibujados.
     */
    private static void checkFaithful(FxDriver d, InventoryService service, TreeCanvas canvas, String id) {
        List<AvlNodeSnapshot> nodes = new ArrayList<>();
        collect(service.treeSnapshot().orElse(null), nodes);
        boolean ok = d.fx(() -> {
            if (canvas.drawnNodeCount() != nodes.size() || canvas.drawnEdgeCount() != Math.max(0, nodes.size() - 1)) {
                return false;
            }
            for (AvlNodeSnapshot node : nodes) {
                List<String> texts = canvas.drawnTexts(node.codigo());
                String fb = node.factorBalance() > 0 ? "+" + node.factorBalance()
                        : node.factorBalance() < 0 ? "−" + Math.abs(node.factorBalance()) : "0";
                if (!texts.equals(List.of(String.valueOf(node.codigo()), "h=" + node.altura(), "FB=" + fb))) {
                    return false;
                }
                for (AvlNodeSnapshot child : new AvlNodeSnapshot[] {node.izquierdo(), node.derecho()}) {
                    if (child != null && d.scene().lookup("#tree-edge-" + node.codigo() + "-" + child.codigo()) == null) {
                        return false;
                    }
                }
                Bounds parent = canvas.drawnBounds(node.codigo());
                if (node.izquierdo() != null && canvas.drawnBounds(node.izquierdo().codigo()).getMaxX() >= parent.getMinX()) {
                    return false;
                }
                if (node.derecho() != null && canvas.drawnBounds(node.derecho().codigo()).getMinX() <= parent.getMaxX()) {
                    return false;
                }
            }
            List<Bounds> boxes = nodes.stream().map(n -> canvas.drawnBounds(n.codigo()))
                    .sorted(Comparator.comparingDouble(Bounds::getMinX)).toList();
            for (int i = 1; i < boxes.size(); i++) {
                if (boxes.get(i).getMinX() < boxes.get(i - 1).getMaxX()) {
                    return false; // intervalos horizontales disjuntos ⇒ sin superposición
                }
            }
            return true;
        });
        d.check(id + "-FIEL", ok, "Dibujo = snapshot: " + nodes.size() + " nodos con código/h/FB, "
                + Math.max(0, nodes.size() - 1) + " conexiones, ramas correctas y sin superposiciones");
    }

    private static void collect(AvlNodeSnapshot node, List<AvlNodeSnapshot> out) {
        if (node != null) {
            out.add(node);
            collect(node.izquierdo(), out);
            collect(node.derecho(), out);
        }
    }

    private static void captureTraversal(FxDriver d, List<Product> expected, String toggleId, String file,
                                         String id, int steps, TreeCanvas canvas) {
        ToggleButton toggle = d.node(toggleId);
        d.fxRun(() -> toggle.setSelected(true));
        d.settle(200);
        FlowPane chips = d.node("traversal-sequence");
        List<Integer> shown = d.fx(() -> chips.getChildren().stream()
                .map(n -> Integer.parseInt(((Label) n).getText())).toList());
        List<Integer> real = expected.stream().map(Product::codigo).toList();
        d.check(id + "-1", shown.equals(real), "Secuencia mostrada = recorrido real del núcleo: " + real);
        for (int i = 0; i < steps; i++) {
            d.click("traversal-next");
        }
        int current = real.get(steps - 1);
        d.check(id + "-2", text(d, "traversal-step").equals("Paso " + steps + " de " + real.size())
                        && d.fx(() -> chips.getChildren().get(steps - 1).getStyleClass().contains("current")),
                "Paso a paso: " + steps + " nodos visitados; actual " + current + " resaltado");
        d.capture(file);
    }
}
