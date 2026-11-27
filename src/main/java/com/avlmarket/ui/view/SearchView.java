package com.avlmarket.ui.view;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryChange;
import com.avlmarket.service.InventoryService;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import com.avlmarket.validation.ProductValidator;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Optional;

/**
 * CU-02: búsqueda por código mediante el AVL (a través del servicio), nunca recorriendo la tabla.
 * El resultado mostrado se vuelve a consultar tras cualquier cambio del inventario, de modo que no
 * quedan datos obsoletos después de actualizar o eliminar.
 */
public final class SearchView implements AppView {

    private final InventoryService service;
    private final ProductActions actions;
    private final TextField codeField = new TextField();
    private final Label fieldMessage = Ui.label("", "hint");
    private final VBox result = new VBox();
    private final ScrollPane root;
    private Integer shownCode;

    public SearchView(AppShell shell, InventoryService service, ProductActions actions) {
        this.service = service;
        this.actions = actions;

        HBox header = Ui.pageHeader("search", "blue", "Buscar producto",
                "Consulte la información de un producto por su código");

        codeField.setId("search-code");
        codeField.setPromptText("Ej.: 1001");
        codeField.setPrefWidth(320);
        codeField.setOnAction(event -> search());
        fieldMessage.setId("search-message");
        Button searchButton = Ui.button("Buscar", "search", true, "action-edit");
        searchButton.setId("search-button");
        searchButton.setOnAction(event -> search());
        HBox searchRow = new HBox(14, Ui.label("Código del producto", "field-label"), codeField, searchButton);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        VBox searchCard = Ui.card(searchRow, fieldMessage);
        searchCard.setSpacing(6);

        result.setId("search-result");
        VBox page = new VBox(18, header, searchCard, result);
        page.setId("view-search");
        root = new ScrollPane(page);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        service.addListener(this::onInventoryChanged);
        showInitial();
    }

    private void search() {
        fieldMessage.setText("");
        codeField.getStyleClass().remove("invalid");
        int code;
        try {
            code = ProductValidator.parseCode(codeField.getText());
        } catch (IllegalArgumentException invalid) {
            fieldMessage.setText(invalid.getMessage());
            fieldMessage.getStyleClass().setAll("label", "field-error");
            codeField.getStyleClass().add("invalid");
            shownCode = null;
            result.getChildren().setAll(Ui.banner(Ui.Tone.ERROR, "Código inválido",
                    "Ingrese un número entero positivo, por ejemplo 1001."));
            return;
        }
        fieldMessage.getStyleClass().setAll("label", "hint");
        show(code, null);
    }

    private void show(int code, String context) {
        shownCode = code;
        Optional<Product> found = service.findByCode(code);
        if (found.isPresent()) {
            result.getChildren().setAll(foundCard(found.get(), context));
        } else {
            String message = context != null ? context : "No existe un producto con el código " + code
                    + " en el inventario" + (service.isEmpty() ? " (el inventario está vacío)." : ".");
            HBox banner = Ui.banner(Ui.Tone.WARNING, "Producto no encontrado", message);
            banner.setId("search-not-found");
            result.getChildren().setAll(banner);
        }
    }

    private void onInventoryChanged(InventoryChange change) {
        if (shownCode == null || change.product().codigo() != shownCode) {
            return;
        }
        String context = switch (change.type()) {
            case REMOVED -> "El producto con el código " + shownCode + " fue eliminado del inventario.";
            case UPDATED -> "Datos actualizados.";
            case REGISTERED -> null;
        };
        show(shownCode, change.type() == InventoryChange.Type.REMOVED ? context : null);
    }

    private VBox foundCard(Product product, String context) {
        HBox top = new HBox(10, Assets.icon("success", false, 24), Ui.label("Producto encontrado", "result-title"),
                Ui.hSpacer(), Ui.label("Código: " + product.codigo(), "detail-value"));
        top.getStyleClass().add("result-header");

        GridPane details = new GridPane();
        details.setHgap(16);
        details.setVgap(10);
        detail(details, 0, "barcode", "Código:", Ui.label(String.valueOf(product.codigo()), "detail-value"));
        detail(details, 1, "tag", "Categoría:", Ui.label(product.categoria(), "detail-value"));
        detail(details, 2, "coins", "Precio unitario:", Ui.label(Formats.crc(product.precio()), "detail-value"));
        detail(details, 3, "units", "Existencias:", Ui.label(Formats.units(product.cantidad()), "detail-value"));
        detail(details, 4, "checklist", "Estado:", Ui.availabilityBadge(product));
        details.setId("search-details");

        Label name = Ui.label(product.nombre(), "product-name-title");
        name.setId("search-product-name");
        VBox info = new VBox(12, name, details);
        HBox.setHgrow(info, Priority.ALWAYS);
        HBox body = new HBox(24, Assets.view("originales/product.png", 130, 130), info);
        body.setAlignment(Pos.CENTER_LEFT);

        Button update = Ui.button("Actualizar", "edit", true, "action-search");
        update.setId("search-update");
        update.setOnAction(event -> actions.openUpdate(service.findByCode(product.codigo()).orElse(product)));
        Button delete = Ui.button("Eliminar", "delete", true, "action-delete");
        delete.setId("search-delete");
        delete.setOnAction(event -> actions.confirmDelete(service.findByCode(product.codigo()).orElse(product)));
        Button again = Ui.button("Nueva búsqueda", "search", false, "action-secondary");
        again.setId("search-again");
        again.setOnAction(event -> {
            codeField.clear();
            showInitial();
            codeField.requestFocus();
        });
        HBox buttons = new HBox(12, update, delete, again);

        VBox content = new VBox(18, body, buttons);
        content.setStyle("-fx-padding: 18 22 22 22;");
        if (context != null) {
            content.getChildren().add(0, Ui.label(context, "muted"));
        }
        VBox card = new VBox(top, content);
        card.getStyleClass().add("card");
        card.setStyle("-fx-padding: 0;");
        card.setId("search-found");
        return card;
    }

    private static void detail(GridPane grid, int row, String icon, String key, Node value) {
        HBox keyBox = new HBox(8, Assets.icon(icon, false, 18), Ui.label(key, "detail-key"));
        keyBox.setAlignment(Pos.CENTER_LEFT);
        grid.addRow(row, keyBox, value);
    }

    private void showInitial() {
        shownCode = null;
        fieldMessage.setText("La búsqueda recorre un solo camino del árbol AVL, de la raíz hacia una hoja: O(log n).");
        fieldMessage.getStyleClass().setAll("label", "hint");
        codeField.getStyleClass().remove("invalid");
        HBox banner = Ui.banner(Ui.Tone.INFO, "Ingrese un código",
                "Escriba el código entero positivo del producto y presione Buscar o Enter.");
        banner.setId("search-initial");
        result.getChildren().setAll(banner);
    }

    @Override
    public void onShow() {
        codeField.requestFocus();
    }

    @Override
    public Node root() {
        return root;
    }
}
