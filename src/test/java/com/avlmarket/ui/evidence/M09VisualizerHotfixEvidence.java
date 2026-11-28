package com.avlmarket.ui.evidence;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import com.avlmarket.ui.tree.TreeCanvas;
import com.avlmarket.ui.tree.TreeVisualizerView;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Evidencia focalizada del hotfix M09 para scroll exterior y navegación del lienzo. */
public final class M09VisualizerHotfixEvidence {

    private M09VisualizerHotfixEvidence() { }

    public static void main(String[] args) throws Exception {
        FxDriver d = new FxDriver(Path.of("docs", "evidencias", "m09-hotfix", "focused"));
        InventoryService service = new InventoryService();
        AppShell shell = d.fx(() -> AvlMarketApp.createShell(service));
        Stage stage = d.fx(() -> {
            Stage window = new Stage();
            window.setScene(AvlMarketApp.createScene(shell, AvlMarketApp.PREFERRED_WIDTH, AvlMarketApp.PREFERRED_HEIGHT));
            window.getIcons().add(Assets.original("branding/app-mark.png"));
            window.show();
            return window;
        });
        d.scene(stage.getScene());
        d.fxRun(() -> {
            service.register(product(30));
            service.register(product(20));
            service.register(product(10));
            stage.setWidth(1100);
            stage.setHeight(700);
            shell.navigate(View.TREE);
        });
        d.settle(700);
        TreeVisualizerView view = d.fx(() -> (TreeVisualizerView) shell.view(View.TREE).orElseThrow());
        TreeCanvas canvas = view.canvas();
        d.click("tree-verify");
        javafx.scene.Node rootNode = d.node("tree-node-20");
        d.fxRun(() -> rootNode.fireEvent(mouse(MouseEvent.MOUSE_CLICKED, 0, 0)));
        d.settle(250);
        ScrollPane pageScroll = d.fx(() -> (ScrollPane) view.root());
        d.check("M09-ROOT", d.fx(() -> canvas.layout().root().map(node -> node.code() == 20).orElse(false)
                        && canvas.drawnNodeCount() == 3),
                "30, 20, 10 conserva raíz 20 y tres nodos tras abrir el visualizador");
        d.check("M09-EXPANDED", d.exists("tree-verification-checks")
                        && d.fx(() -> d.scene().lookup("#tree-inspector").lookupAll(".label").stream()
                        .anyMatch(node -> ((javafx.scene.control.Label) node).getText().contains("Producto 20"))),
                "Verificación integral e inspector se expandieron con controles reales");
        d.check("M09-VSCROLL", d.fx(() -> pageScroll.getContent().getBoundsInLocal().getHeight()
                        > pageScroll.getViewportBounds().getHeight()),
                "A 1100x700 el contenido expandido supera el viewport y el ScrollPane exterior habilita acceso vertical");
        d.fxRun(() -> pageScroll.setVvalue(1.0));
        d.settle(250);
        d.check("M09-LOWER-CONTENT", d.fx(() -> pageScroll.getVvalue() > 0.99
                        && d.scene().lookup("#tree-traversals") != null),
                "El contenido inferior de recorridos sigue disponible al desplazar al final");
        d.capture("01-tree-expanded-scroll-bottom-1100x700.png");

        d.fxRun(() -> canvas.setZoom(TreeCanvas.MAX_ZOOM));
        d.settle(250);
        d.check("M09-PAN-OVERFLOW", d.fx(canvas::canPan),
                "A zoom máximo el lienzo excede el viewport y habilita arrastre; un árbol que cabe no fuerza pan");
        d.fxRun(() -> {
            ScrollPane treeScroll = canvas.view();
            treeScroll.fireEvent(mouse(MouseEvent.MOUSE_PRESSED, 340, 220));
            treeScroll.fireEvent(mouse(MouseEvent.MOUSE_DRAGGED, 130, 160));
            treeScroll.fireEvent(mouse(MouseEvent.MOUSE_RELEASED, 130, 160));
        });
        d.settle(250);
        d.check("M09-PAN-MOVED", d.fx(() -> canvas.view().getHvalue() > 0.01 || canvas.view().getVvalue() > 0.01),
                "El arrastre modifica el desplazamiento cuando existe área fuera del viewport");
        d.capture("02-tree-zoom-pan-1100x700.png");
        d.writeLog("m09-visualizer-hotfix.txt", "AVL Market - evidencia M09 hotfix visualizador. Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        FxDriver.exit(d.failures() == 0 ? 0 : 1);
    }

    private static Product product(int code) {
        return new Product(code, "Producto " + code, "Pruebas", new BigDecimal("100.00"), 1);
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type, double x, double y) {
        return new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, false, null);
    }
}
