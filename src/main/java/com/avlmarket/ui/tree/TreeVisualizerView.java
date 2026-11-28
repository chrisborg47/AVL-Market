package com.avlmarket.ui.tree;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryChange;
import com.avlmarket.service.InventoryService;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.structure.AvlVerificationResult;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.shell.View;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * CU-06 / CU-07: visualización del AVL real, recorridos y verificación integral.
 *
 * <p>Actualización: solo los cambios estructurales (registro y eliminación) invalidan el dibujo. Si la
 * vista está oculta, se reconstruye una sola vez al volver a mostrarse; si está visible, los cambios
 * de un mismo pulso de JavaFX se agrupan en una única reconstrucción. Las actualizaciones comerciales
 * no redibujan el árbol (no alteran su estructura).</p>
 */
public final class TreeVisualizerView implements AppView {

    public enum Traversal {
        INORDER("Inorden", "Izq. → raíz → der.: códigos en orden ascendente."),
        PREORDER("Preorden", "Raíz → izq. → der.: cada nodo antes que sus subárboles."),
        POSTORDER("Postorden", "Izq. → der. → raíz: cada nodo después de sus subárboles.");

        private final String title;
        private final String description;

        Traversal(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    /** Escala mínima con la que se ajustan automáticamente árboles de hasta {@link #READABLE_FIT_LIMIT} nodos. */
    private static final double MIN_READABLE_ZOOM = 0.75;
    private static final int READABLE_FIT_LIMIT = 63;

    private final InventoryService service;
    private final TreeCanvas canvas = new TreeCanvas();
    private final ScrollPane root;
    private final StackPane drawingArea = new StackPane();
    private final VBox emptyState;
    private final Label zoomLabel = Ui.label("100 %", "muted");
    private final Label nodesValue = metricValue("tree-metric-nodes");
    private final Label heightValue = metricValue("tree-metric-height");
    private final Label rootValue = metricValue("tree-metric-root");
    private final Label rootBalanceValue = metricValue("tree-metric-root-balance");
    private final Label rotationsValue = metricValue("tree-metric-rotations");
    private final VBox verificationBody = new VBox(8);
    private final VBox inspectorBody = new VBox(6);
    private final Label traversalDescription = Ui.wrapping("", "muted");
    private final Label stepLabel = Ui.label("", "muted");
    private final FlowPane sequence = new FlowPane(6, 6);
    private final ToggleGroup traversalGroup = new ToggleGroup();
    private final Button previous = Ui.button("Anterior", "chevron-left", false, "action-secondary");
    private final Button next = Ui.button("Siguiente", "chevron-right", false, "action-secondary");
    private final Button restart = Ui.button("Reiniciar", "refresh", false, "action-secondary");

    private boolean showing;
    private boolean structureDirty = true;
    private boolean rebuildScheduled;
    private boolean autoZoomPending;
    private Traversal traversal = Traversal.INORDER;
    private TraversalPlayer player = new TraversalPlayer(List.of());
    private Integer selectedCode;

    public TreeVisualizerView(AppShell shell, InventoryService service) {
        this.service = service;

        Button verify = Ui.button("Verificar balance", "shield", true, "action-register");
        verify.setId("tree-verify");
        verify.setOnAction(event -> showVerification(service.verifyIntegrity()));
        HBox header = Ui.pageHeader("tree", null, "Árbol AVL",
                "Visualización del árbol real · clave: código de producto", verify);

        Button registerFromEmpty = Ui.button("Registrar producto", "add", true, "action-register");
        registerFromEmpty.setId("tree-empty-register");
        registerFromEmpty.setOnAction(event -> shell.navigate(View.REGISTER));
        emptyState = new VBox(10,
                Assets.view("originales/tree.png", 120, 120),
                Ui.label("El árbol AVL está vacío", "empty-title"),
                Ui.label("Altura 0 · 0 nodos · balance válido (un árbol vacío está balanceado).", "muted"),
                registerFromEmpty);
        emptyState.getStyleClass().add("empty-state");
        emptyState.setId("tree-empty");
        drawingArea.getChildren().addAll(canvas.view(), emptyState);
        VBox.setVgrow(drawingArea, Priority.ALWAYS);
        canvas.onSelect(this::inspect);
        canvas.view().viewportBoundsProperty().addListener((obs, old, bounds) -> applyAutoZoom());

        VBox canvasCard = Ui.card(canvasToolbar(), legend(), drawingArea);
        canvasCard.setSpacing(10);
        VBox.setVgrow(canvasCard, Priority.ALWAYS);
        canvasCard.setMinHeight(330);

        VBox left = new VBox(16, canvasCard, traversalCard());
        HBox.setHgrow(left, Priority.ALWAYS);
        left.setMinWidth(420);

        VBox side = new VBox(16, metricsCard(), verificationCard(), inspectorCard());
        side.setMinWidth(290);
        side.setPrefWidth(310);
        side.setMaxWidth(330);

        HBox body = new HBox(18, left, side);
        VBox.setVgrow(body, Priority.ALWAYS);
        VBox page = new VBox(16, header, body);
        page.setId("view-tree");
        page.setMinHeight(600);
        root = new ScrollPane(page);
        root.setFitToWidth(true);
        // La página debe conservar su altura preferida: al expandir verificación/inspector, el
        // ScrollPane exterior permite llegar a recorridos sin desplazar encabezado, sidebar ni estado.
        root.setFitToHeight(false);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        service.addListener(this::onInventoryChanged);
        showVerificationPending("Pulse «Verificar balance» para comprobar todos los nodos.");
        showInspectorHint();
    }

    // ------------------------------------------------------------------ construcción de la interfaz

    private FlowPane canvasToolbar() {
        Button zoomOut = iconButton("zoom-out", "tree-zoom-out", () -> setZoom(canvas.zoom() / 1.25));
        Button zoomIn = iconButton("zoom-in", "tree-zoom-in", () -> setZoom(canvas.zoom() * 1.25));
        Button fit = Ui.button("Vista general", "fit", false, "action-secondary");
        fit.setId("tree-fit");
        fit.setOnAction(event -> {
            canvas.fit();
            updateZoomLabel();
        });
        Button actual = Ui.button("100 %", null, false, "action-secondary");
        actual.setId("tree-zoom-reset");
        actual.setOnAction(event -> {
            setZoom(1.0);
            canvas.layout().root().ifPresent(node -> canvas.reveal(node.code()));
        });
        zoomLabel.setId("tree-zoom-label");
        zoomLabel.setMinWidth(54);
        // En anchos reducidos los controles de zoom pasan a una segunda línea en lugar de recortar el título.
        Label titleLabel = Ui.label("Estructura del árbol", "card-title");
        titleLabel.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        Label zoomText = Ui.label("Zoom", "muted");
        zoomText.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        HBox zoomControls = new HBox(8, zoomText, zoomOut, zoomLabel, zoomIn, fit, actual);
        zoomControls.setAlignment(Pos.CENTER_LEFT);
        HBox titleBox = new HBox(titleLabel);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        titleBox.setMinHeight(38);
        FlowPane toolbar = new FlowPane(16, 8, titleBox, zoomControls);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return toolbar;
    }

    /** Leyenda en un FlowPane: se reparte en varias líneas en ventanas estrechas en lugar de truncarse. */
    private FlowPane legend() {
        HBox balance = new HBox(8, Ui.label("FB (izq. − der.):", "hint"),
                legendText("0", "#258C43"), legendText("+1", "#247BCD"), legendText("−1", "#123B60"),
                Ui.label("todos válidos", "hint"));
        balance.setAlignment(Pos.CENTER_LEFT);
        FlowPane legend = new FlowPane(18, 4,
                legendItem("tree-legend-root", "Raíz", "#E4F0FB", "#247BCD"),
                legendItem(null, "Nodo", "#E8F7E9", "#258C43"),
                balance,
                Ui.label("Clic: inspeccionar · Arrastre: desplazar si el árbol excede el área · Ctrl + rueda: zoom", "hint"));
        legend.setId("tree-legend");
        return legend;
    }

    private static HBox legendItem(String id, String text, String fill, String stroke) {
        StackPane swatch = new StackPane();
        swatch.setMinSize(16, 16);
        swatch.setMaxSize(16, 16);
        swatch.setStyle("-fx-background-color: " + fill + "; -fx-border-color: " + stroke
                + "; -fx-border-width: 2; -fx-background-radius: 8; -fx-border-radius: 8;");
        HBox item = new HBox(6, swatch, Ui.label(text, "hint"));
        item.setAlignment(Pos.CENTER_LEFT);
        if (id != null) {
            item.setId(id);
        }
        return item;
    }

    private static Label legendText(String text, String color) {
        Label label = Ui.label(text, "hint");
        label.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
        return label;
    }

    private Button iconButton(String icon, String id, Runnable action) {
        Button button = new Button(null, Assets.icon(icon, false, 18));
        button.getStyleClass().add("action-secondary");
        button.setStyle("-fx-padding: 7 9 7 9;");
        button.setId(id);
        button.setOnAction(event -> action.run());
        return button;
    }

    private VBox metricsCard() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        metricRow(grid, 0, "layers", "Nodos", nodesValue);
        metricRow(grid, 1, "height", "Altura", heightValue);
        metricRow(grid, 2, "tree", "Raíz", rootValue);
        metricRow(grid, 3, "balance", "FB de la raíz", rootBalanceValue);
        metricRow(grid, 4, "rotate-right", "Rotaciones acumuladas", rotationsValue);
        return Ui.card(Ui.label("Métricas del árbol", "card-title"), grid);
    }

    private static void metricRow(GridPane grid, int row, String icon, String text, Label value) {
        HBox key = new HBox(8, Assets.icon(icon, false, 18), Ui.label(text, "detail-key"));
        key.setAlignment(Pos.CENTER_LEFT);
        grid.addRow(row, key, value);
    }

    private static Label metricValue(String id) {
        Label label = Ui.label("—", "detail-value");
        label.setId(id);
        return label;
    }

    private VBox verificationCard() {
        verificationBody.setId("tree-verification");
        return Ui.card(Ui.label("Verificación integral", "card-title"), verificationBody);
    }

    private VBox inspectorCard() {
        inspectorBody.setId("tree-inspector");
        return Ui.card(Ui.label("Nodo seleccionado", "card-title"), inspectorBody);
    }

    private VBox traversalCard() {
        HBox toggles = new HBox(8);
        for (Traversal option : Traversal.values()) {
            ToggleButton toggle = new ToggleButton(option.title);
            toggle.setToggleGroup(traversalGroup);
            toggle.getStyleClass().add("traversal-toggle");
            toggle.setId("traversal-" + option.name().toLowerCase());
            toggle.setUserData(option);
            toggle.setSelected(option == traversal);
            toggles.getChildren().add(toggle);
        }
        traversalGroup.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                old.setSelected(true); // siempre hay un recorrido seleccionado
                return;
            }
            traversal = (Traversal) selected.getUserData();
            loadTraversal();
        });
        previous.setId("traversal-previous");
        next.setId("traversal-next");
        restart.setId("traversal-reset");
        previous.setOnAction(event -> step(player::previous));
        next.setOnAction(event -> step(player::next));
        restart.setOnAction(event -> step(() -> {
            player.reset();
            return true;
        }));
        stepLabel.setId("traversal-step");
        // Fila 1: título y selector de recorrido. Fila 2: explicación y controles paso a paso.
        HBox titleRow = new HBox(12, Assets.icon("list", false, 22), Ui.label("Recorridos", "card-title"), toggles);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(traversalDescription, Priority.ALWAYS);
        traversalDescription.setMaxWidth(Double.MAX_VALUE);
        // En anchos estrechos los controles se reparten en otra línea; un HBox comprimía la
        // descripción hasta convertirla visualmente en una columna de caracteres.
        traversalDescription.setPrefWidth(260);
        traversalDescription.setMaxWidth(380);
        FlowPane controls = new FlowPane(8, 8, traversalDescription, stepLabel, previous, next, restart);
        controls.setAlignment(Pos.CENTER_LEFT);
        stepLabel.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

        traversalDescription.setId("traversal-description");
        sequence.setId("traversal-sequence");
        sequence.setPadding(new Insets(2));
        ScrollPane sequenceScroll = new ScrollPane(sequence);
        sequenceScroll.setFitToWidth(true);
        sequenceScroll.setPrefHeight(66);
        sequenceScroll.setMinHeight(66);
        sequenceScroll.setMaxHeight(66);
        sequenceScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox card = Ui.card(titleRow, controls, sequenceScroll);
        card.setSpacing(8);
        card.setStyle("-fx-padding: 14 18 14 18;");
        card.setId("tree-traversals");
        return card;
    }

    // ------------------------------------------------------------------ comportamiento

    private void setZoom(double value) {
        canvas.setZoom(value);
        updateZoomLabel();
    }

    private void updateZoomLabel() {
        zoomLabel.setText(Math.round(canvas.zoom() * 100) + " %");
    }

    private void onInventoryChanged(InventoryChange change) {
        if (change.type() == InventoryChange.Type.UPDATED) {
            // Los datos comerciales no forman parte de la estructura: no se redibuja.
            if (selectedCode != null && selectedCode == change.product().codigo()) {
                inspect(selectedCode);
            }
            return;
        }
        structureDirty = true;
        showVerificationPending("El árbol cambió desde la última verificación. Pulse «Verificar balance».");
        if (showing && !rebuildScheduled) {
            rebuildScheduled = true;
            Platform.runLater(this::refreshIfDirty); // agrupa varios cambios en una reconstrucción
        }
    }

    private void refreshIfDirty() {
        rebuildScheduled = false;
        if (!structureDirty) {
            return;
        }
        structureDirty = false;
        Optional<AvlNodeSnapshot> snapshot = service.treeSnapshot();
        TreeLayout layout = TreeLayout.of(snapshot.orElse(null));
        canvas.render(layout);
        boolean empty = layout.isEmpty();
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        canvas.view().setVisible(!empty);

        nodesValue.setText(String.valueOf(service.productCount()));
        heightValue.setText(String.valueOf(service.treeHeight()));
        rootValue.setText(snapshot.map(node -> String.valueOf(node.codigo())).orElse("— (vacío)"));
        rootBalanceValue.setText(snapshot.map(node -> signed(node.factorBalance())).orElse("0"));
        rotationsValue.setText(String.valueOf(service.rotationCount()));

        if (selectedCode != null && layout.node(selectedCode).isEmpty()) {
            selectedCode = null;
            showInspectorHint();
        } else if (selectedCode != null) {
            inspect(selectedCode);
        }
        loadTraversal(); // el recorrido en curso se invalida y reinicia con los datos nuevos
        autoZoomPending = true;
        applyAutoZoom();
    }

    /** Árboles que no caben a 100 % se presentan en vista general; se aplica cuando el área tiene tamaño. */
    private void applyAutoZoom() {
        double viewWidth = canvas.view().getViewportBounds().getWidth();
        if (!autoZoomPending || viewWidth <= 0) {
            return;
        }
        autoZoomPending = false;
        TreeLayout layout = canvas.layout();
        double viewHeight = canvas.view().getViewportBounds().getHeight();
        double fitScale = Math.min(viewWidth / layout.width(), viewHeight / layout.height());
        if (fitScale >= 1.0) {
            canvas.setZoom(1.0);
        } else if (layout.nodes().size() <= READABLE_FIT_LIMIT) {
            // Árbol pequeño o mediano: se reduce, pero nunca por debajo de una escala legible.
            canvas.setZoom(Math.max(MIN_READABLE_ZOOM, fitScale));
        } else {
            // Árbol grande: a escala real centrado en la raíz; «Vista general» muestra el conjunto.
            canvas.setZoom(1.0);
        }
        updateZoomLabel();
        layout.root().ifPresent(node -> canvas.reveal(node.code()));
    }

    private void loadTraversal() {
        Function<Product, Integer> code = Product::codigo;
        List<Product> products = switch (traversal) {
            case INORDER -> service.productsInOrder();
            case PREORDER -> service.productsPreOrder();
            case POSTORDER -> service.productsPostOrder();
        };
        player = new TraversalPlayer(products.stream().map(code).toList());
        traversalDescription.setText(traversal.description
                + (products.isEmpty() ? " El árbol está vacío: el recorrido no visita ningún nodo." : ""));
        sequence.getChildren().clear();
        int index = 0;
        for (Integer value : player.sequence()) {
            Label chip = Ui.label(String.valueOf(value), "sequence-chip");
            chip.setId("sequence-" + index++);
            sequence.getChildren().add(chip);
        }
        renderStep();
    }

    private void step(java.util.function.BooleanSupplier action) {
        action.getAsBoolean();
        renderStep();
    }

    private void renderStep() {
        int position = player.position();
        for (int i = 0; i < sequence.getChildren().size(); i++) {
            Node chip = sequence.getChildren().get(i);
            chip.getStyleClass().removeAll("visited", "current");
            if (i < position) {
                chip.getStyleClass().add("visited");
            } else if (i == position) {
                chip.getStyleClass().add("current");
            }
        }
        int total = player.sequence().size();
        stepLabel.setText(total == 0 ? "Sin nodos" : position < 0 ? "Paso 0 de " + total : "Paso " + (position + 1) + " de " + total);
        previous.setDisable(position < 0);
        next.setDisable(total == 0 || player.isFinished());
        restart.setDisable(position < 0);
        Integer current = player.current().isPresent() ? player.current().getAsInt() : null;
        canvas.highlightTraversal(player.visited(), current);
        if (selectedCode != null) {
            canvas.select(selectedCode);
        }
    }

    private void inspect(int code) {
        selectedCode = code;
        canvas.select(code);
        Optional<TreeLayout.PlacedNode> placed = canvas.layout().node(code);
        Optional<Product> product = service.findByCode(code);
        if (placed.isEmpty() || product.isEmpty()) {
            showInspectorHint();
            return;
        }
        TreeLayout.PlacedNode node = placed.get();
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(6);
        detail(grid, 0, "Código", String.valueOf(code));
        detail(grid, 1, "Nombre", product.get().nombre());
        detail(grid, 2, "Categoría", product.get().categoria());
        detail(grid, 3, "Altura", String.valueOf(node.height()));
        detail(grid, 4, "FB", signed(node.balanceFactor()));
        detail(grid, 5, "Profundidad", String.valueOf(node.depth()));
        detail(grid, 6, "Posición", node.isRoot() ? "Raíz" : (node.side() == TreeLayout.Side.LEFT
                ? "Hijo izquierdo de " : "Hijo derecho de ") + node.parentCode());
        inspectorBody.getChildren().setAll(grid);
    }

    private static void detail(GridPane grid, int row, String key, String value) {
        Label keyLabel = Ui.label(key + ":", "detail-key");
        keyLabel.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE); // la clave nunca se trunca
        Label valueLabel = Ui.wrapping(value, "detail-value");
        valueLabel.setMaxWidth(150);
        grid.addRow(row, keyLabel, valueLabel);
    }

    private void showInspectorHint() {
        inspectorBody.getChildren().setAll(Ui.wrapping(
                "Haga clic en un nodo para ver su producto, altura, factor de balance y posición.", "muted"));
    }

    private void showVerificationPending(String message) {
        Label status = Ui.label("Pendiente de verificar", "pending-tag");
        status.setId("tree-verification-status");
        verificationBody.getChildren().setAll(status, Ui.wrapping(message, "muted"));
    }

    /** Muestra el resultado real de verifyIntegrity(); la consulta no modifica el árbol. */
    private void showVerification(AvlVerificationResult result) {
        Label status = Ui.label(result.valid() ? "AVL válido" : "AVL inválido",
                result.valid() ? "badge-available" : "badge-empty");
        status.setId("tree-verification-status");
        VBox checks = new VBox(5,
                check("Orden global estricto", result.ordered()),
                check("Claves únicas", result.unique()),
                check("Alturas almacenadas correctas", result.heightsCorrect()),
                check("Factores de balance en {−1, 0, +1}", result.balancesValid()),
                check("Conteo consistente", result.countConsistent()));
        checks.setId("tree-verification-checks");
        Label computed = Ui.wrapping("Recalculado: " + result.calculatedNodeCount() + " nodos, altura "
                + result.calculatedHeight() + ".", "muted");
        verificationBody.getChildren().setAll(status, checks, computed);
        result.violations().stream().limit(4)
                .forEach(violation -> verificationBody.getChildren().add(Ui.wrapping("• " + violation, "field-error")));
    }

    private static HBox check(String text, boolean ok) {
        HBox row = new HBox(8, Assets.icon(ok ? "success" : "error", false, 18), Ui.label(text));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static String signed(int balance) {
        return balance > 0 ? "+" + balance : balance < 0 ? "−" + Math.abs(balance) : "0";
    }

    // ------------------------------------------------------------------ AppView

    @Override
    public void onShow() {
        showing = true;
        refreshIfDirty();
    }

    @Override
    public void onHide() {
        showing = false;
    }

    @Override
    public Node root() {
        return root;
    }

    /** Lienzo (verificación de evidencias y pruebas gráficas). */
    public TreeCanvas canvas() {
        return canvas;
    }
}
