package com.avlmarket.ui.view;

import com.avlmarket.model.Product;
import com.avlmarket.service.DuplicateProductException;
import com.avlmarket.service.InventoryService;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Formats;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * CU-01: registro de productos. Flujo elegido: tras un registro exitoso se permanece en el formulario
 * (limpio y con el foco en Código) para facilitar registros consecutivos; un aviso confirma el
 * producto registrado y ofrece ir al inventario.
 */
public final class RegisterView implements AppView {

    private final AppShell shell;
    private final InventoryService service;
    private final ProductForm form;
    private final VBox status = new VBox();
    private final ScrollPane root;

    public RegisterView(AppShell shell, InventoryService service) {
        this.shell = shell;
        this.service = service;
        this.form = new ProductForm("register", true, Categories.suggestions(service));

        Button back = Ui.button("Volver al inventario", "back", false, "link-button");
        back.setId("register-back");
        back.setOnAction(event -> shell.navigate(View.INVENTORY));
        HBox header = Ui.pageHeader("add", "green", "Registrar producto", View.REGISTER.subtitle(), back);

        VBox formColumn = new VBox(16, Ui.label("Datos del producto", "card-title"), form.root());
        HBox.setHgrow(formColumn, Priority.ALWAYS);
        VBox illustration = new VBox(Assets.view("originales/supermarket.png", 300, 230));
        illustration.setAlignment(Pos.CENTER);
        illustration.setMinWidth(0);
        HBox formAndArt = new HBox(28, formColumn, illustration);
        // La ilustración se oculta en ventanas estrechas para priorizar el formulario.
        formAndArt.widthProperty().addListener((obs, old, width) -> {
            boolean wide = width.doubleValue() > 980;
            illustration.setVisible(wide);
            illustration.setManaged(wide);
        });

        status.setId("register-status");
        Button clear = Ui.button("Limpiar", "close", false, "action-secondary");
        clear.setId("register-clear");
        clear.setOnAction(event -> {
            form.clear();
            showInitialStatus();
            form.focusFirst();
        });
        Button submit = Ui.button("Registrar producto", "save", true, "action-register");
        submit.setId("register-submit");
        submit.setOnAction(event -> submit());
        form.onSubmit(this::submit);
        HBox buttons = new HBox(12, Ui.hSpacer(), clear, submit);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox card = Ui.card(formAndArt, status, buttons);
        card.setSpacing(18);
        VBox page = new VBox(18, header, card);
        page.setId("view-register");
        root = new ScrollPane(page);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        showInitialStatus();
    }

    private void submit() {
        Product product = form.read().orElse(null);
        if (product == null) {
            long errors = form.errorCount();
            String detail = "Revise " + (errors == 1 ? "el campo marcado" : "los " + errors + " campos marcados")
                    + ". El inventario no se modificó.";
            showStatus(Ui.banner(Ui.Tone.ERROR, "No se registró el producto", detail));
            shell.toasts().error("Registro rechazado", detail);
            return;
        }
        try {
            service.register(product);
        } catch (DuplicateProductException duplicate) {
            form.setError(ProductForm.Field.CODE, "El código " + duplicate.code() + " ya está registrado ("
                    + duplicate.existing().nombre() + ").");
            showStatus(Ui.banner(Ui.Tone.ERROR, "Código duplicado", duplicate.getMessage()));
            shell.toasts().error("Código duplicado", duplicate.getMessage());
            return;
        }
        form.clear();
        form.focusFirst();
        Button goToInventory = Ui.button("Ver inventario", "product", false, "action-secondary");
        goToInventory.setId("register-view-inventory");
        goToInventory.setOnAction(event -> shell.navigate(View.INVENTORY));
        HBox success = Ui.banner(Ui.Tone.SUCCESS, "Producto registrado",
                "Código " + product.codigo() + " · " + product.nombre() + " · " + Formats.crc(product.precio())
                        + " · " + Formats.units(product.cantidad())
                        + (product.isAgotado() ? " (agotado)" : "") + ". El AVL se rebalanceó automáticamente.");
        success.getChildren().add(goToInventory);
        showStatus(success);
        shell.toasts().success("Producto registrado", "Código " + product.codigo() + " · " + product.nombre());
    }

    private void showInitialStatus() {
        showStatus(Ui.banner(Ui.Tone.INFO, "Campos obligatorios (*)",
                "El código debe ser único. Use punto decimal en el precio (por ejemplo 1250.50). "
                        + "Los datos se guardan solo en memoria durante esta sesión."));
    }

    private void showStatus(HBox banner) {
        banner.setId("register-banner");
        status.getChildren().setAll(banner);
    }

    @Override
    public void onShow() {
        form.setCategorySuggestions(Categories.suggestions(service));
        form.focusFirst();
    }

    @Override
    public Node root() {
        return root;
    }
}
