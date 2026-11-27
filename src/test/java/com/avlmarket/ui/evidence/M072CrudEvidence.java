package com.avlmarket.ui.evidence;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Evidencias y prueba gráfica de integración de M07.2. Todas las operaciones se ejecutan sobre la
 * aplicación real mediante sus controles (campos de texto, botones, diálogos); el servicio solo se
 * consulta para verificar el resultado, salvo en CP-11, donde se elimina un producto por fuera para
 * simular un diálogo obsoleto. Los datos de prueba existen únicamente en esta ejecución.
 */
public final class M072CrudEvidence {

    private static final String[][] PRODUCTS = {
            {"1005", "Arroz blanco 1 kg", "Abarrotes", "1250.00", "40"},
            {"1002", "Frijoles negros 800 g", "Abarrotes", "1395.50", "25"},
            {"1008", "Leche entera 1 L", "Lácteos", "845.00", "0"},
            {"1001", "Café molido 500 g", "Bebidas", "3890.00", "18"},
            {"1012", "Pan cuadrado integral", "Panadería", "1650.00", "12"},
            {"1007", "Queso fresco 500 g", "Lácteos", "2950.00", "9"},
            {"1003", "Aceite vegetal 1 L", "Abarrotes", "2190.00", "30"},
            {"1010", "Huevos (30 unidades)", "Abarrotes", "4200.00", "6"},
            {"1004", "Plátano maduro (kg)", "Frutas", "890.00", "0"},
            {"1009", "Pechuga de pollo (kg)", "Carnes", "3750.00", "15"},
    };

    private M072CrudEvidence() {
    }

    public static void main(String[] args) throws Exception {
        FxDriver d = new FxDriver(Path.of("docs", "evidencias", "m07.2"));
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

        // ---------- CP-21 (parcial) y estado vacío ----------
        d.check("CP-21a", service.isEmpty() && d.fx(() -> shell.current() == View.DASHBOARD),
                "La aplicación inicia en Dashboard con el inventario vacío");
        d.check("CP-21b", d.exists("memory-notice"), "El Dashboard informa que el almacenamiento es temporal");
        d.click(View.INVENTORY.navId());
        d.check("INV-01", d.exists("inventory-empty") && text(d, "inventory-count").equals("0 productos"),
                "Inventario vacío: estado vacío visible y contador en 0");
        d.check("INV-02", d.exists("inventory-memory-notice"), "Inventario informa almacenamiento temporal");
        d.capture("01-inventario-vacio.png");

        // ---------- CP-01 / CP-06: registro mediante el formulario ----------
        d.click("inventory-register");
        d.check("NAV-REG", d.fx(() -> shell.current() == View.REGISTER), "El botón Registrar abre la vista Registrar");
        int registered = 0;
        for (String[] row : PRODUCTS) {
            fillRegister(d, row);
            if (registered == 0) {
                d.capture("03-formulario-registro.png");
            }
            d.click("register-submit");
            registered++;
            int code = Integer.parseInt(row[0]);
            Optional<Product> stored = service.findByCode(code);
            boolean ok = stored.isPresent() && stored.get().nombre().equals(row[1])
                    && stored.get().precio().equals(new BigDecimal(row[3]))
                    && service.productCount() == registered
                    && text(d, "register-code").isEmpty()
                    && service.verifyIntegrity().valid();
            d.check("CP-01." + registered, ok, "Registro gráfico de " + code + " recuperable por código; "
                    + "formulario limpio; AVL válido (" + service.productCount() + " nodos)");
        }
        Node bar = d.node("notification-bar");
        Node contentArea = d.node("content-area");
        boolean barBelowContent = d.fx(() -> bar.localToScene(bar.getBoundsInLocal()).getMinY()
                >= contentArea.localToScene(contentArea.getBoundsInLocal()).getMaxY() - 0.5);
        d.check("NOTIF-01", text(d, "notification-bar").contains("Producto registrado") && barBelowContent,
                "La confirmación es visible en la barra de resultados, situada bajo el contenido sin superponerse");
        d.check("CP-06", service.findByCode(1008).orElseThrow().isAgotado()
                        && service.findByCode(1004).orElseThrow().isAgotado(),
                "Cantidad 0 aceptada e identificada como agotado (1008, 1004)");

        // ---------- CP-05: datos inválidos ----------
        int before = service.productCount();
        fillRegister(d, new String[] {"12a", "   ", "Lácteos", "1E+3", "-4"});
        d.click("register-submit");
        d.check("CP-05a", service.productCount() == before
                        && text(d, "register-code-message").contains("dígitos")
                        && text(d, "register-name-message").contains("obligatorio")
                        && text(d, "register-price-message").contains("notación científica")
                        && text(d, "register-quantity-message").contains("mayor o igual a cero"),
                "Errores en español junto a cada campo; el inventario no cambió");
        d.check("NOTIF-02", text(d, "notification-bar").contains("Registro rechazado"),
                "La barra de resultados refleja el rechazo (no conserva el éxito anterior)");
        d.capture("04-error-validacion.png");
        fillRegister(d, new String[] {"2147483648", "Azúcar", "Abarrotes", "10.000", "99999999999"});
        d.click("register-submit");
        d.check("CP-05b", service.productCount() == before
                        && text(d, "register-code-message").contains("máximo")
                        && text(d, "register-price-message").contains("dos decimales")
                        && text(d, "register-quantity-message").contains("máximo"),
                "Desbordamientos y más de dos decimales escritos rechazados");

        // ---------- CP-02: código duplicado ----------
        Product original1005 = service.findByCode(1005).orElseThrow();
        fillRegister(d, new String[] {"1005", "Producto distinto", "Limpieza", "99.99", "1"});
        d.click("register-submit");
        d.check("CP-02", service.productCount() == before
                        && service.findByCode(1005).orElseThrow().equals(original1005)
                        && text(d, "register-code-message").contains("ya está registrado"),
                "Duplicado rechazado junto al campo Código sin sobrescribir el registro existente");
        d.capture("10-codigo-duplicado.png");
        d.click("register-clear");

        // ---------- CP-16 (vía interfaz): inventario ordenado ----------
        d.click(View.INVENTORY.navId());
        List<Integer> tableCodes = tableCodes(d);
        List<Integer> treeCodes = service.productsInOrder().stream().map(Product::codigo).toList();
        d.check("INV-03", tableCodes.equals(treeCodes) && isAscending(tableCodes) && tableCodes.size() == 10,
                "Tabla = recorrido inorden del AVL, ascendente: " + tableCodes);
        d.check("INV-04", text(d, "inventory-count").equals("10 productos"), "Contador real de productos");
        d.capture("02-inventario-con-productos.png");

        // ---------- CP-03: búsqueda ----------
        d.click(View.SEARCH.navId());
        d.type("search-code", "1007");
        d.click("search-button");
        d.check("CP-03a", d.exists("search-found") && text(d, "search-product-name").equals("Queso fresco 500 g"),
                "Búsqueda existente muestra los datos reales del producto 1007");
        d.capture("05-busqueda-exitosa.png");
        d.type("search-code", "9999");
        d.click("search-button");
        d.check("CP-03b", d.exists("search-not-found"), "Búsqueda inexistente muestra aviso de inexistencia");
        d.capture("06-busqueda-inexistente.png");
        d.type("search-code", "abc");
        d.click("search-button");
        d.check("CP-03c", text(d, "search-message").contains("dígitos"), "Código de búsqueda inválido rechazado");

        // ---------- CP-04: actualización ----------
        d.type("search-code", "1007");
        d.click("search-button");
        AvlNodeSnapshot structure = service.treeSnapshot().orElseThrow();
        long rotations = service.rotationCount();
        d.click("search-update");
        TextField codeField = d.node("update-code");
        d.check("CP-04a", d.fx(() -> codeField.isDisabled() && codeField.getText().equals("1007")
                        && ((TextField) d.scene().lookup("#update-name")).getText().equals("Queso fresco 500 g")),
                "Formulario precargado; código visible y bloqueado");
        d.capture("07-formulario-actualizacion.png");
        d.type("update-name", "Nombre que se cancelará");
        d.click("update-cancel");
        d.check("CP-04b", service.findByCode(1007).orElseThrow().nombre().equals("Queso fresco 500 g"),
                "Cancelar la actualización no modifica datos");
        d.click("search-update");
        d.type("update-price", "abc");
        d.type("update-quantity", "0");
        d.click("update-save");
        d.check("CP-04c", d.exists("update-dialog")
                        && service.findByCode(1007).orElseThrow().precio().equals(new BigDecimal("2950.00")),
                "Actualización inválida rechazada; el producto original se conserva");
        d.capture("13-error-actualizacion.png");
        d.type("update-name", "Queso fresco 500 g (oferta)");
        d.type("update-price", "2700.50");
        d.type("update-quantity", "0");
        d.click("update-save");
        Product updated = service.findByCode(1007).orElseThrow();
        d.check("CP-04d", updated.codigo() == 1007 && updated.precio().equals(new BigDecimal("2700.50"))
                        && updated.isAgotado() && structure.equals(service.treeSnapshot().orElseThrow())
                        && rotations == service.rotationCount() && service.productCount() == 10,
                "Actualización válida: código, estructura, alturas, conteo y rotaciones conservados");
        d.check("CP-04e", text(d, "search-product-name").equals("Queso fresco 500 g (oferta)"),
                "El resultado de búsqueda se refresca (sin datos obsoletos)");

        // ---------- CP-10: cancelación de eliminación ----------
        d.click(View.INVENTORY.navId());
        AvlNodeSnapshot beforeCancel = service.treeSnapshot().orElseThrow();
        clickRowDelete(d, 1003);
        String details = gridText(d, "delete-details");
        d.check("CP-10a", d.exists("delete-dialog") && details.contains("1003") && details.contains("Aceite vegetal 1 L"),
                "La confirmación muestra código y nombre: " + details);
        d.capture("08-confirmacion-eliminacion.png");
        d.click("delete-cancel");
        d.check("CP-10b", !d.exists("delete-dialog") && service.findByCode(1003).isPresent()
                        && service.productCount() == 10 && beforeCancel.equals(service.treeSnapshot().orElseThrow()),
                "Cancelar no elimina ni altera la estructura");

        // ---------- CP-07 / CP-08 / CP-09: eliminación confirmada ----------
        int leaf = findNode(service, NodeKind.LEAF);
        deleteFromInventory(d, leaf);
        d.check("CP-07", service.findByCode(leaf).isEmpty() && service.verifyIntegrity().valid()
                        && tableCodes(d).equals(inOrder(service)),
                "Eliminación de hoja (" + leaf + ") con AVL válido y tabla sincronizada");
        int oneChild = findNode(service, NodeKind.ONE_CHILD);
        deleteFromInventory(d, oneChild);
        d.check("CP-08", oneChild > 0 && service.findByCode(oneChild).isEmpty() && service.verifyIntegrity().valid()
                        && tableCodes(d).equals(inOrder(service)),
                "Eliminación de nodo con un hijo (" + oneChild + ") con AVL válido");
        int twoChildren = findNode(service, NodeKind.TWO_CHILDREN);
        deleteFromInventory(d, twoChildren);
        d.check("CP-09", service.findByCode(twoChildren).isEmpty() && service.verifyIntegrity().valid()
                        && tableCodes(d).equals(inOrder(service)) && isAscending(tableCodes(d)),
                "Eliminación de nodo con dos hijos (" + twoChildren + ") con sucesor inorden y AVL válido");
        d.check("INV-05", text(d, "inventory-count").equals(service.productCount() + " productos"),
                "Contador actualizado tras eliminar: " + service.productCount());
        d.capture("09-inventario-despues-de-eliminar.png");

        // Eliminación desde Buscar: el resultado no queda obsoleto.
        d.click(View.SEARCH.navId());
        d.type("search-code", "1009");
        d.click("search-button");
        d.click("search-delete");
        d.click("delete-confirm");
        d.check("SRCH-STALE", service.findByCode(1009).isEmpty() && d.exists("search-not-found")
                        && text(d, "search-result").contains("fue eliminado"),
                "Tras eliminar desde Buscar, el resultado indica que el producto fue eliminado");
        d.capture("11-busqueda-tras-eliminar.png");

        // ---------- CP-11: eliminación de un producto que ya no existe ----------
        d.click(View.INVENTORY.navId());
        clickRowDelete(d, 1001);
        int countBefore = service.productCount();
        // Simula que el producto desapareció mientras el diálogo estaba abierto (en el hilo de JavaFX,
        // como cualquier operación de la interfaz).
        d.fxRun(() -> service.remove(1001));
        d.settle(200);
        d.click("delete-confirm");
        d.check("CP-11", service.productCount() == countBefore - 1 && toastText(d).contains("ya no existe"),
                "Confirmar sobre un producto inexistente muestra un aviso claro y no altera nada más");
        d.capture("12-aviso-producto-inexistente.png");

        // ---------- Inventario compartido y estado final ----------
        d.check("SHARED", text(d, "inventory-count").equals(service.productCount() + " productos")
                        && tableCodes(d).equals(inOrder(service)) && service.verifyIntegrity().valid(),
                "Todas las vistas comparten el mismo AVL; estado final: " + inOrder(service)
                        + ", altura " + service.treeHeight() + ", rotaciones " + service.rotationCount());

        String header = "AVL Market — Evidencia M07.2 (CRUD gráfico). Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " | Java " + System.getProperty("java.version")
                + " | JavaFX " + System.getProperty("javafx.runtime.version")
                + "\nDatos de prueba creados solo para esta ejecución; la aplicación entregada inicia vacía.";
        d.writeLog("verificacion-m07.2.txt", header);
        FxDriver.exit(d.failures() == 0 ? 0 : 1);
    }

    private static void fillRegister(FxDriver d, String[] row) {
        d.type("register-code", row[0]);
        d.type("register-name", row[1]);
        ComboBox<String> category = d.node("register-category");
        d.fxRun(() -> category.getEditor().setText(row[2]));
        d.type("register-price", row[3]);
        d.type("register-quantity", row[4]);
        d.settle(80);
    }

    /** Desplaza la tabla hasta la fila (la tabla es virtualizada) y pulsa su botón Eliminar. */
    @SuppressWarnings("unchecked")
    private static void clickRowDelete(FxDriver d, int code) {
        TableView<Product> table = d.node("inventory-table");
        d.fxRun(() -> table.getItems().stream().filter(p -> p.codigo() == code).findFirst().ifPresent(table::scrollTo));
        d.settle(250);
        d.click("delete-" + code);
    }

    private static void deleteFromInventory(FxDriver d, int code) {
        clickRowDelete(d, code);
        d.click("delete-confirm");
        d.settle(200);
    }

    private static String text(FxDriver d, String id) {
        Node node = d.node(id);
        return d.fx(() -> {
            if (node instanceof Label label) {
                return label.getText();
            }
            if (node instanceof TextField field) {
                return field.getText();
            }
            return node.lookupAll(".label").stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" "));
        });
    }

    private static String gridText(FxDriver d, String id) {
        GridPane grid = d.node(id);
        return d.fx(() -> grid.getChildren().stream().map(n -> ((Label) n).getText()).collect(Collectors.joining(" ")));
    }

    private static String toastText(FxDriver d) {
        return text(d, "notification-bar");
    }

    @SuppressWarnings("unchecked")
    private static List<Integer> tableCodes(FxDriver d) {
        TableView<Product> table = d.node("inventory-table");
        return d.fx(() -> table.getItems().stream().map(Product::codigo).toList());
    }

    private static List<Integer> inOrder(InventoryService service) {
        return service.productsInOrder().stream().map(Product::codigo).toList();
    }

    private static boolean isAscending(List<Integer> codes) {
        for (int i = 1; i < codes.size(); i++) {
            if (codes.get(i - 1) >= codes.get(i)) {
                return false;
            }
        }
        return true;
    }

    private enum NodeKind { LEAF, ONE_CHILD, TWO_CHILDREN }

    /** Elige, a partir del snapshot real, un nodo del tipo pedido (prefiere uno que no sea la raíz). */
    private static int findNode(InventoryService service, NodeKind kind) {
        List<AvlNodeSnapshot> all = new ArrayList<>();
        collect(service.treeSnapshot().orElse(null), all);
        return all.stream().filter(node -> {
            int children = (node.izquierdo() != null ? 1 : 0) + (node.derecho() != null ? 1 : 0);
            return switch (kind) {
                case LEAF -> children == 0;
                case ONE_CHILD -> children == 1;
                case TWO_CHILDREN -> children == 2;
            };
        }).map(AvlNodeSnapshot::codigo).reduce((first, second) -> second).orElse(-1);
    }

    private static void collect(AvlNodeSnapshot node, List<AvlNodeSnapshot> out) {
        if (node == null) {
            return;
        }
        out.add(node);
        collect(node.izquierdo(), out);
        collect(node.derecho(), out);
    }
}
