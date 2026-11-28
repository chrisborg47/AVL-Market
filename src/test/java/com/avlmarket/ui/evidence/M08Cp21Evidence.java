package com.avlmarket.ui.evidence;

import com.avlmarket.service.InventoryService;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/**
 * CP-21 (almacenamiento temporal) en dos procesos JVM independientes, orquestados desde fuera:
 * <ul>
 *   <li>{@code primera}: inicia la aplicación, comprueba que está vacía, registra productos con el
 *       formulario real, verifica su existencia, guarda evidencia y cierra la ventana y el proceso.</li>
 *   <li>{@code segunda}: proceso nuevo; comprueba inventario vacío, altura 0, 0 nodos, 0 rotaciones y
 *       el aviso de almacenamiento en memoria.</li>
 * </ul>
 * Cada fase imprime su PID para que el orquestador confirme que la primera terminó antes de la segunda.
 */
public final class M08Cp21Evidence {

    private M08Cp21Evidence() {
    }

    public static void main(String[] args) throws Exception {
        String phase = args.length > 0 ? args[0] : "primera";
        long pid = ProcessHandle.current().pid();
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
        d.record("Fase " + phase + " · PID " + pid + " · " + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        boolean emptyAtStart = text(d, "dash-products-value").equals("0") && text(d, "dash-height-value").equals("0")
                && text(d, "dash-nodes").equals("0") && text(d, "dash-rotations").equals("0")
                && service.isEmpty() && service.rotationCount() == 0;

        if (phase.equals("primera")) {
            d.check("CP21-1", emptyAtStart, "Instancia 1: inventario vacío al iniciar");
            d.click(View.REGISTER.navId());
            String[][] rows = {
                    {"3030", "Arroz blanco 1 kg", "Abarrotes", "1250.00", "10"},
                    {"3020", "Frijoles negros 800 g", "Abarrotes", "1395.50", "5"},
                    {"3010", "Café molido 500 g", "Bebidas", "3890.00", "0"},   // LL → 1 rotación
            };
            for (String[] row : rows) {
                d.type("register-code", row[0]);
                d.type("register-name", row[1]);
                ComboBox<String> category = d.node("register-category");
                d.fxRun(() -> category.getEditor().setText(row[2]));
                d.type("register-price", row[3]);
                d.type("register-quantity", row[4]);
                d.click("register-submit");
            }
            d.click(View.DASHBOARD.navId());
            d.check("CP21-2", text(d, "dash-products-value").equals("3") && text(d, "dash-rotations").equals("1")
                            && text(d, "dash-root").equals("3020") && service.findByCode(3010).isPresent(),
                    "Instancia 1: 3 productos registrados con el formulario y verificados (raíz 3020, 1 rotación)");
            d.capture("E24a-cp21-antes-de-cerrar.png");
            d.writeLog("cp21-fase-1.txt", "CP-21 · fase 1 (primera instancia)");
            d.fxRun(stage::close);  // cierre de la ventana, como lo haría el usuario
            d.record("Ventana cerrada; finalizando el proceso " + pid);
            FxDriver.exit(d.failures() == 0 ? 0 : 1);
        } else {
            d.check("CP21-3", emptyAtStart, "Instancia 2 (proceso nuevo): 0 productos, altura 0, 0 nodos, 0 rotaciones");
            d.check("CP21-4", d.exists("memory-notice") && text(d, "memory-notice").contains("se pierden al cerrar"),
                    "Aviso de almacenamiento exclusivamente en memoria visible");
            d.capture("E24-estado-vacio-despues-de-reiniciar.png");
            d.click(View.TREE.navId());
            d.check("CP21-5", d.exists("tree-empty") && text(d, "tree-metric-nodes").equals("0")
                            && text(d, "tree-metric-height").equals("0") && text(d, "tree-metric-rotations").equals("0"),
                    "Árbol AVL vacío en la nueva instancia (0 nodos, altura 0, 0 rotaciones)");
            d.capture("E24b-cp21-arbol-vacio-tras-reinicio.png");
            d.writeLog("cp21-fase-2.txt", "CP-21 · fase 2 (segunda instancia, proceso nuevo)");
            FxDriver.exit(d.failures() == 0 ? 0 : 1);
        }
    }

    private static String text(FxDriver d, String id) {
        Node node = d.node(id);
        return d.fx(() -> node instanceof Label label ? label.getText()
                : node.lookupAll(".label").stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" ")));
    }
}
