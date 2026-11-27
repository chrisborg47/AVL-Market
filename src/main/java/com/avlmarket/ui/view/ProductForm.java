package com.avlmarket.ui.view;

import com.avlmarket.model.Product;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.validation.ProductValidator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Formulario de producto compartido por "Registrar" y "Actualizar". Toda regla de negocio se delega
 * en {@link ProductValidator}; la interfaz solo traduce los mensajes a cada campo (RF-10).
 */
public final class ProductForm {

    public enum Field { CODE, NAME, CATEGORY, PRICE, QUANTITY }

    private final String idPrefix;
    private final boolean codeEditable;
    private final TextField code = new TextField();
    private final TextField name = new TextField();
    private final ComboBox<String> category = new ComboBox<>();
    private final TextField price = new TextField();
    private final TextField quantity = new TextField();
    private final Map<Field, Label> messages = new LinkedHashMap<>();
    private final Map<Field, String> hints = new LinkedHashMap<>();
    private final GridPane grid = new GridPane();
    private int fixedCode;

    public ProductForm(String idPrefix, boolean codeEditable, Collection<String> categorySuggestions) {
        this.idPrefix = idPrefix;
        this.codeEditable = codeEditable;
        category.setEditable(true);
        category.getItems().setAll(categorySuggestions);
        category.setMaxWidth(Double.MAX_VALUE);
        code.setPromptText("Ej.: 1001");
        name.setPromptText("Ej.: Leche entera 1 L");
        category.setPromptText("Seleccione o escriba una categoría");
        price.setPromptText("Ej.: 1250.50");
        quantity.setPromptText("Ej.: 25");
        code.setDisable(!codeEditable);

        grid.setHgap(14);
        grid.setVgap(4);
        ColumnConstraints iconColumn = new ColumnConstraints(40);
        ColumnConstraints labelColumn = new ColumnConstraints(130);
        ColumnConstraints fieldColumn = new ColumnConstraints(240, 420, 560);
        fieldColumn.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(iconColumn, labelColumn, fieldColumn);

        Node codeNode = code;
        if (!codeEditable) {
            ImageView lock = Assets.icon("lock", false, 18);
            lock.setMouseTransparent(true);
            StackPane codeWithLock = new StackPane(code, lock);
            StackPane.setAlignment(lock, Pos.CENTER_RIGHT);
            StackPane.setMargin(lock, new Insets(0, 12, 0, 0));
            codeNode = codeWithLock;
        }
        addRow(0, Field.CODE, "barcode", "Código", code, codeNode, codeEditable
                ? "Número entero positivo (1 a 2147483647). Es la clave del árbol AVL."
                : "La clave del AVL no puede modificarse.");
        addRow(1, Field.NAME, "product", "Nombre", name, name, "Obligatorio.");
        addRow(2, Field.CATEGORY, "tag", "Categoría", category, category, "Obligatoria. Puede escribir una nueva.");
        addRow(3, Field.PRICE, "coins", "Precio (₡)", price, price,
                "Mayor que cero, punto decimal y máximo dos decimales.");
        addRow(4, Field.QUANTITY, "units", "Cantidad", quantity, quantity, "Entero mayor o igual a cero; 0 = agotado.");
    }

    private void addRow(int row, Field field, String icon, String text, Control input, Node display, String hint) {
        input.setId(idPrefix + "-" + field.name().toLowerCase());
        input.setMaxWidth(Double.MAX_VALUE);
        StackPane tile = Ui.iconTile(icon, 22, "field-icon-tile");
        Label label = Ui.label(text, "field-label");
        Label mark = Ui.label(" *", "required-mark");
        HBox labelBox = new HBox(label, mark);
        labelBox.setAlignment(Pos.CENTER_LEFT);
        // Altura fija de 40 px (la del campo) para que la etiqueta quede centrada con el campo y no
        // con el conjunto campo + mensaje.
        labelBox.setMinHeight(40);
        labelBox.setPrefHeight(40);
        labelBox.setMaxHeight(40);
        Label message = Ui.label(hint, "hint");
        message.setId(idPrefix + "-" + field.name().toLowerCase() + "-message");
        message.setWrapText(true);
        messages.put(field, message);
        hints.put(field, hint);
        VBox fieldBox = new VBox(3, display, message);
        GridPane.setValignment(tile, VPos.TOP);
        GridPane.setValignment(labelBox, VPos.TOP);
        grid.addRow(row, tile, labelBox, fieldBox);
        GridPane.setMargin(tile, new Insets(0, 0, 8, 0));
    }

    public Node root() {
        return grid;
    }

    /** Actualiza las sugerencias sin alterar el texto escrito por el usuario. */
    public void setCategorySuggestions(Collection<String> suggestions) {
        String typed = category.getEditor().getText();
        category.getItems().setAll(suggestions);
        category.getEditor().setText(typed);
    }

    public TextField codeField() {
        return code;
    }

    public void focusFirst() {
        (codeEditable ? code : name).requestFocus();
    }

    /** Envía el formulario al pulsar Enter en cualquier campo. */
    public void onSubmit(Runnable action) {
        for (TextInputControl input : new TextInputControl[] {code, name, price, quantity, category.getEditor()}) {
            ((TextField) input).setOnAction(event -> action.run());
        }
    }

    public void load(Product product) {
        fixedCode = product.codigo();
        code.setText(String.valueOf(product.codigo()));
        name.setText(product.nombre());
        category.getEditor().setText(product.categoria());
        category.setValue(product.categoria());
        price.setText(Formats.editablePrice(product.precio()));
        quantity.setText(String.valueOf(product.cantidad()));
        clearMessages();
    }

    public void clear() {
        code.clear();
        name.clear();
        category.setValue(null);
        category.getEditor().clear();
        price.clear();
        quantity.clear();
        clearMessages();
    }

    public void clearMessages() {
        messages.forEach((field, label) -> showHint(field));
    }

    public void setError(Field field, String message) {
        Label label = messages.get(field);
        label.setText(message);
        label.getStyleClass().setAll("label", "field-error");
        Control input = input(field);
        if (!input.getStyleClass().contains("invalid")) {
            input.getStyleClass().add("invalid");
        }
    }

    private void showHint(Field field) {
        Label label = messages.get(field);
        label.setText(hints.get(field));
        label.getStyleClass().setAll("label", "hint");
        input(field).getStyleClass().remove("invalid");
    }

    private Control input(Field field) {
        return switch (field) {
            case CODE -> code;
            case NAME -> name;
            case CATEGORY -> category;
            case PRICE -> price;
            case QUANTITY -> quantity;
        };
    }

    /**
     * Valida cada campo con {@link ProductValidator} y marca los errores junto a cada uno. Devuelve el
     * producto solo si todos los campos son válidos; en otro caso no se construye nada.
     */
    public Optional<Product> read() {
        clearMessages();
        // Integer.valueOf evita que el operador ternario desempaquete un null (código inválido).
        Integer parsedCode = codeEditable
                ? check(Field.CODE, ProductValidator::parseCode, code.getText())
                : Integer.valueOf(fixedCode);
        String parsedName = check(Field.NAME, text -> { ProductValidator.validateName(text); return text; }, name.getText());
        String parsedCategory = check(Field.CATEGORY, text -> { ProductValidator.validateCategory(text); return text; },
                category.getEditor().getText());
        BigDecimal parsedPrice = check(Field.PRICE, ProductValidator::parsePrice, price.getText());
        Integer parsedQuantity = check(Field.QUANTITY, ProductValidator::parseQuantity, quantity.getText());
        if (parsedCode == null || parsedName == null || parsedCategory == null
                || parsedPrice == null || parsedQuantity == null) {
            return Optional.empty();
        }
        return Optional.of(new Product(parsedCode, parsedName, parsedCategory, parsedPrice, parsedQuantity));
    }

    public long errorCount() {
        return messages.values().stream().filter(label -> label.getStyleClass().contains("field-error")).count();
    }

    private <T> T check(Field field, Function<String, T> parser, String text) {
        try {
            return parser.apply(text);
        } catch (IllegalArgumentException error) {
            setError(field, error.getMessage());
            return null;
        }
    }
}
