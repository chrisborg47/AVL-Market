package com.avlmarket.ui.view;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/**
 * CU-05: inventario ordenado. La tabla es una proyección de presentación del recorrido inorden del
 * AVL; se reemplaza completa tras cada cambio exitoso y no se modifica directamente.
 */
public final class InventoryView implements AppView {

    private static final PseudoClass SOLD_OUT = PseudoClass.getPseudoClass("agotado");

    private final InventoryService service;
    private final ProductActions actions;
    private final ObservableList<Product> rows = FXCollections.observableArrayList();
    private final Label count = Ui.label("", "count-chip");
    private final Label footer = Ui.label("", "muted");
    private final VBox root;

    public InventoryView(AppShell shell, InventoryService service, ProductActions actions) {
        this.service = service;
        this.actions = actions;

        count.setId("inventory-count");
        footer.setId("inventory-footer");
        Button register = Ui.button("Registrar producto", "add", true, "action-search");
        register.setId("inventory-register");
        register.setOnAction(event -> shell.navigate(View.REGISTER));
        HBox header = Ui.pageHeader("product", "blue", "Inventario",
                "Ordenado por código (recorrido inorden del AVL)", count, register);

        HBox notice = Ui.banner(Ui.Tone.INFO, null,
                "Inventario temporal en memoria: la aplicación inicia vacía y los datos se pierden al cerrarla.");
        notice.setId("inventory-memory-notice");

        TableView<Product> table = table(shell);
        VBox tableCard = new VBox(table, footer);
        tableCard.getStyleClass().add("card");
        tableCard.setSpacing(12);
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        root = new VBox(18, header, notice, tableCard);
        root.setId("view-inventory");
        service.addListener(change -> refresh());
        refresh();
    }

    private TableView<Product> table(AppShell shell) {
        TableView<Product> table = new TableView<>(rows);
        table.setId("inventory-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(emptyState(shell));
        table.setRowFactory(view -> new TableRow<>() {
            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                pseudoClassStateChanged(SOLD_OUT, !empty && product != null && product.isAgotado());
            }
        });

        TableColumn<Product, Number> code = column("Código", Product::codigo, 100, "numeric");
        HBox codeHeader = new HBox(6, Ui.label("Código"), Assets.icon("up", false, 14));
        codeHeader.setAlignment(Pos.CENTER_LEFT);
        code.setText(null);
        code.setGraphic(codeHeader);
        TableColumn<Product, String> name = column("Nombre", Product::nombre, 220, null);
        TableColumn<Product, String> category = column("Categoría", Product::categoria, 150, null);
        TableColumn<Product, String> price = column("Precio", product -> Formats.crc(product.precio()), 140, "numeric");
        TableColumn<Product, Number> quantity = column("Cantidad", Product::cantidad, 100, "numeric");

        TableColumn<Product, Product> status = new TableColumn<>("Estado");
        status.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        status.setCellFactory(column -> graphicCell(product -> Ui.availabilityBadge(product), "centered"));
        status.setPrefWidth(120);
        status.setMinWidth(100);

        TableColumn<Product, Product> actionsColumn = new TableColumn<>("Acciones");
        actionsColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actionsColumn.setCellFactory(column -> graphicCell(this::rowActions, "centered"));
        actionsColumn.setPrefWidth(230);
        actionsColumn.setMinWidth(205);

        // Mínimos según el ancho de cada encabezado y de sus valores: suman 740 px, lo que cabe en 1100×700.
        code.setMinWidth(95);
        category.setMinWidth(95);
        price.setMinWidth(95);
        quantity.setMinWidth(90);
        status.setMinWidth(80);
        actionsColumn.setMinWidth(200);
        table.getColumns().setAll(java.util.List.of(code, name, category, price, quantity, status, actionsColumn));
        table.getColumns().forEach(column -> {
            column.setSortable(false); // el orden mostrado es siempre el inorden del AVL
            column.setReorderable(false);
        });
        return table;
    }

    private HBox rowActions(Product product) {
        Button edit = Ui.button("Editar", "edit", false, "row-action", "row-edit");
        edit.setId("edit-" + product.codigo());
        edit.setOnAction(event -> actions.openUpdate(product));
        Button delete = Ui.button("Eliminar", "delete", false, "row-action", "row-delete");
        delete.setId("delete-" + product.codigo());
        delete.setOnAction(event -> actions.confirmDelete(product));
        HBox box = new HBox(8, edit, delete);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private static <T> TableColumn<Product, T> column(String title, Function<Product, T> value, double width,
                                                    String alignment) {
        TableColumn<Product, T> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(value.apply(data.getValue())));
        column.setPrefWidth(width);
        column.setMinWidth(Math.min(width, 85));
        if (alignment != null) {
            column.setCellFactory(ignored -> {
                TableCell<Product, T> cell = new TableCell<>() {
                    @Override
                    protected void updateItem(T item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item.toString());
                    }
                };
                cell.getStyleClass().add(alignment);
                return cell;
            });
        }
        return column;
    }

    private static TableCell<Product, Product> graphicCell(Function<Product, Node> renderer, String alignment) {
        TableCell<Product, Product> cell = new TableCell<>() {
            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                setText(null);
                setGraphic(empty || product == null ? null : renderer.apply(product));
            }
        };
        cell.getStyleClass().add(alignment);
        return cell;
    }

    private VBox emptyState(AppShell shell) {
        Button register = Ui.button("Registrar el primer producto", "add", true, "action-register");
        register.setId("empty-register");
        register.setOnAction(event -> shell.navigate(View.REGISTER));
        VBox empty = new VBox(10,
                Assets.view("originales/product.png", 110, 110),
                Ui.label("El inventario está vacío", "empty-title"),
                Ui.label("Todavía no hay productos registrados en el árbol AVL de esta sesión.", "muted"),
                register);
        empty.getStyleClass().add("empty-state");
        empty.setId("inventory-empty");
        return empty;
    }

    private void refresh() {
        rows.setAll(service.productsInOrder());
        int total = service.productCount();
        count.setText(total == 1 ? "1 producto" : total + " productos");
        footer.setText(total == 0
                ? "Sin productos registrados."
                : "Mostrando " + total + (total == 1 ? " producto" : " productos")
                        + " · orden ascendente por código (recorrido inorden del AVL).");
    }

    @Override
    public Node root() {
        return root;
    }
}
