package com.avlmarket.ui.view;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.service.ProductNotFoundException;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Acciones de actualización y eliminación compartidas por Inventario y Buscar. Ambas se ejecutan
 * en diálogos modales y llaman al servicio solo tras la confirmación del usuario.
 */
public final class ProductActions {

    private final AppShell shell;
    private final InventoryService service;

    public ProductActions(AppShell shell, InventoryService service) {
        this.shell = shell;
        this.service = service;
    }

    /** CU-04: formulario precargado con el código bloqueado. Cancelar no modifica nada. */
    public void openUpdate(Product product) {
        ProductForm form = new ProductForm("update", false, Categories.suggestions(service));
        form.load(product);

        Label error = Ui.label("", "field-error");
        error.setId("update-error");
        error.setManaged(false);
        Button cancel = Ui.button("Cancelar", "close", false, "action-secondary");
        cancel.setId("update-cancel");
        cancel.setCancelButton(true);
        Button save = Ui.button("Guardar cambios", "save", true, "action-primary");
        save.setId("update-save");

        VBox body = new VBox(14,
                Ui.wrapping("Modifique la información comercial. El código es la clave del árbol AVL y no puede "
                        + "cambiarse; la estructura del árbol no se altera.", "muted"),
                form.root(), error);
        body.getStyleClass().add("modal-body");
        VBox dialog = dialog("modal-header-primary", "edit", "Actualizar producto · código " + product.codigo(),
                body, cancel, save);
        dialog.setId("update-dialog");
        dialog.setPrefWidth(720);

        Runnable submit = () -> form.read().ifPresentOrElse(data -> {
            try {
                Product updated = service.update(product.codigo(), data.nombre(), data.categoria(),
                        data.precio(), data.cantidad());
                shell.modals().close();
                shell.toasts().success("Producto actualizado",
                        "Código " + updated.codigo() + " · " + updated.nombre() + ". El código y la estructura del "
                                + "AVL se conservaron.");
            } catch (ProductNotFoundException missing) {
                shell.modals().close();
                shell.toasts().error("No se pudo actualizar", missing.getMessage());
            } catch (IllegalArgumentException invalid) {
                error.setText(invalid.getMessage());
                error.setManaged(true);
            }
        }, () -> shell.toasts().error("Actualización rechazada",
                "Revise los campos marcados del producto " + product.codigo() + ". No se modificó ningún dato."));
        form.onSubmit(submit);
        save.setOnAction(event -> submit.run());
        cancel.setOnAction(event -> shell.modals().close());
        shell.modals().open(dialog, shell.modals()::close, null);
        form.focusFirst();
    }

    /** CU-03 / RN-09: confirmación con código y nombre. Cancelar es una operación sin efectos. */
    public void confirmDelete(Product product) {
        Button cancel = Ui.button("Cancelar", null, false, "action-secondary");
        cancel.setId("delete-cancel");
        cancel.setCancelButton(true);
        Button confirm = Ui.button("Eliminar producto", "delete", true, "action-delete");
        confirm.setId("delete-confirm");

        VBox question = new VBox(4,
                Ui.label("¿Está seguro de que desea eliminar este producto?", "card-title"),
                Ui.wrapping("Esta acción no se puede deshacer. El árbol AVL se rebalanceará automáticamente.", "muted"));
        HBox warning = new HBox(14, Assets.icon("warning", false, 44), question);
        warning.setAlignment(Pos.CENTER_LEFT);

        GridPane details = new GridPane();
        details.getStyleClass().add("detail-box");
        addDetail(details, 0, "Código:", String.valueOf(product.codigo()));
        addDetail(details, 1, "Nombre:", product.nombre());
        addDetail(details, 2, "Categoría:", product.categoria());
        addDetail(details, 3, "Existencias:", Formats.units(product.cantidad()));
        details.setId("delete-details");

        VBox body = new VBox(16, warning, details);
        body.getStyleClass().add("modal-body");
        VBox dialog = dialog("modal-header-danger", "delete", "Confirmar eliminación", body, cancel, confirm);
        dialog.setId("delete-dialog");
        dialog.setPrefWidth(540);

        cancel.setOnAction(event -> shell.modals().close());
        confirm.setOnAction(event -> {
            shell.modals().close();
            try {
                Product removed = service.remove(product.codigo());
                shell.toasts().success("Producto eliminado",
                        "Código " + removed.codigo() + " · " + removed.nombre() + ". El AVL se rebalanceó automáticamente.");
            } catch (ProductNotFoundException missing) {
                shell.toasts().error("El producto ya no existe", missing.getMessage());
            }
        });
        shell.modals().open(dialog, shell.modals()::close, cancel);
    }

    private static void addDetail(GridPane grid, int row, String key, String value) {
        grid.addRow(row, Ui.label(key, "detail-key"), Ui.label(value, "detail-value"));
    }

    private static VBox dialog(String headerStyle, String icon, String title, VBox body, Button... buttons) {
        HBox header = new HBox(Assets.icon(icon, true, 22), Ui.label(title));
        header.getStyleClass().addAll("modal-header", headerStyle);
        HBox footer = new HBox(buttons);
        footer.getStyleClass().add("modal-footer");
        VBox dialog = new VBox(header, body, footer);
        dialog.getStyleClass().add("modal-card");
        return dialog;
    }
}
