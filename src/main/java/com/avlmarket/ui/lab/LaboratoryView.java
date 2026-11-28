package com.avlmarket.ui.lab;

import com.avlmarket.laboratory.LaboratoryCheck;
import com.avlmarket.laboratory.LaboratoryResult;
import com.avlmarket.laboratory.LaboratoryScenario;
import com.avlmarket.laboratory.LaboratoryService;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.common.Ui;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.AppView;
import com.avlmarket.ui.tree.TraversalPlayer;
import com.avlmarket.ui.tree.TreeCanvas;
import com.avlmarket.ui.tree.TreeLayout;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Laboratorio académico (M07.5). Presenta los escenarios de {@link LaboratoryService}, los ejecuta en un
 * hilo de fondo (un {@link Task} por ejecución; la interfaz nunca se bloquea) y muestra únicamente los
 * resultados que produce el servicio. Cada escenario usa su propio árbol AVL: el inventario comercial
 * no interviene.
 */
public final class LaboratoryView implements AppView {

    /** Árboles con más nodos no se dibujan automáticamente (se ofrecen bajo demanda). */
    private static final int AUTO_RENDER_LIMIT = 63;
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");

    private final AppShell shell;
    private final LaboratoryService laboratory;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "avl-laboratorio");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<String, LaboratoryResult> results = new LinkedHashMap<>();
    private final Map<String, Button> items = new LinkedHashMap<>();
    private final Map<String, Label> itemStatus = new LinkedHashMap<>();
    private final ScrollPane root;

    private final Label title = Ui.label("", "card-title");
    private final Label testCase = Ui.label("", "count-chip");
    private final Label description = Ui.wrapping("", "muted");
    private final Label input = Ui.wrapping("", "detail-value");
    private final Label operations = Ui.wrapping("", "detail-value");
    private final Label expected = Ui.wrapping("", "detail-value");
    private final Label summary = Ui.label("", "count-chip");
    private final Button run = Ui.button("Ejecutar prueba", "play", true, "action-register");
    private final Button runAll = Ui.button("Ejecutar todas", "play", true, "action-primary");
    private final Button reset = Ui.button("Reiniciar resultados", "refresh", false, "action-secondary");
    private final ProgressBar progress = new ProgressBar(0);
    private final Label progressLabel = Ui.label("", "muted");
    private final VBox statusBox = new VBox();
    private final GridPane metrics = new GridPane();
    private final TabPane tabs = new TabPane();
    private final TreeCanvas canvas = new TreeCanvas();
    private final StackPane treeArea = new StackPane();
    private final Label renderInfo = Ui.wrapping("", "muted");
    private final Button renderTree = Ui.button("Visualizar árbol", "tree", false, "action-secondary");
    private final TableView<LaboratoryCheck> checks = new TableView<>();
    private final VBox traversals = new VBox(10);
    private final ListView<String> log = new ListView<>();
    private final ToggleGroup orderGroup = new ToggleGroup();
    private final Button previous = Ui.button("Anterior", "chevron-left", false, "action-secondary");
    private final Button next = Ui.button("Siguiente", "chevron-right", false, "action-secondary");
    private final Button restart = Ui.button("Reiniciar", "refresh", false, "action-secondary");
    private final Label stepLabel = Ui.label("", "muted");
    private TraversalPlayer player = new TraversalPlayer(List.of());
    private String selectedId;
    private boolean running;
    private Long renderMillis;

    public LaboratoryView(AppShell shell, LaboratoryService laboratory) {
        this.shell = shell;
        this.laboratory = laboratory;

        summary.setId("lab-summary");
        runAll.setId("lab-run-all");
        reset.setId("lab-reset");
        runAll.setOnAction(event -> runAll());
        reset.setOnAction(event -> resetResults());
        HBox header = Ui.pageHeader("lab", null, "Laboratorio de pruebas",
                "Escenarios sobre árboles AVL independientes", runAll);

        HBox isolation = Ui.banner(Ui.Tone.INFO, null,
                "Aislado del inventario comercial: cada escenario usa un árbol AVL nuevo; los productos, las estadísticas "
                        + "y el árbol del inventario no cambian. Demuestra propiedades; no sustituye las pruebas JUnit.");
        isolation.setId("lab-isolation");

        VBox list = scenarioList();
        ScrollPane listScroll = new ScrollPane(list);
        listScroll.setFitToWidth(true);
        listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        summary.setMaxWidth(Double.MAX_VALUE);
        summary.setWrapText(true);
        summary.setMinHeight(Region.USE_PREF_SIZE);
        reset.setMaxWidth(Double.MAX_VALUE);
        VBox left = new VBox(8, summary, reset, listScroll);
        VBox.setVgrow(listScroll, Priority.ALWAYS);
        left.setMinWidth(290);
        left.setPrefWidth(300);
        left.setMaxWidth(310);

        VBox resultCard = resultCard();
        VBox.setVgrow(resultCard, Priority.ALWAYS);
        VBox detail = new VBox(12, scenarioCard(), resultCard);
        detail.setId("lab-detail");
        HBox.setHgrow(detail, Priority.ALWAYS);
        detail.setMinWidth(445);

        HBox body = new HBox(16, left, detail);
        VBox.setVgrow(body, Priority.ALWAYS);
        VBox page = new VBox(12, header, isolation, body);
        page.setId("view-laboratory");
        // Altura suficiente para que el árbol resultante y las tablas sean legibles; la vista se desplaza
        // automáticamente hasta el resultado al terminar una ejecución.
        page.setMinHeight(1040);
        root = new ScrollPane(page);
        root.setFitToWidth(true);
        root.setFitToHeight(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        select(laboratory.scenarios().get(0).id());
        updateSummary();
    }

    // ------------------------------------------------------------------ construcción

    private VBox scenarioList() {
        VBox list = new VBox(6);
        list.setId("lab-scenarios");
        list.setPadding(new Insets(2, 6, 2, 2));
        LaboratoryScenario.Category current = null;
        for (LaboratoryScenario scenario : laboratory.scenarios()) {
            if (scenario.category() != current) {
                current = scenario.category();
                Label group = Ui.label(categoryName(current), "lab-group");
                list.getChildren().add(group);
            }
            Label status = Ui.label("Pendiente", "lab-pill", "lab-pill-pending");
            status.setId("lab-item-status-" + scenario.id());
            status.setMinWidth(Region.USE_PREF_SIZE);
            itemStatus.put(scenario.id(), status);
            // Dos filas de altura fija: caso + estado, y título (sin ajuste de línea dentro del botón).
            HBox firstRow = new HBox(8, Ui.label(scenario.testCase(), "lab-item-case"), Ui.hSpacer(), status);
            firstRow.setAlignment(Pos.CENTER_LEFT);
            VBox content = new VBox(2, firstRow, Ui.label(scenario.title(), "lab-item-title"));
            Button item = new Button(null, content);
            item.getStyleClass().add("lab-item");
            item.setId("lab-item-" + scenario.id());
            item.setMaxWidth(Double.MAX_VALUE);
            content.prefWidthProperty().bind(item.widthProperty().subtract(28));
            item.setOnAction(event -> select(scenario.id()));
            items.put(scenario.id(), item);
            list.getChildren().add(item);
        }
        return list;
    }

    private VBox scenarioCard() {
        title.setId("lab-title");
        testCase.setId("lab-case");
        run.setId("lab-run");
        run.setOnAction(event -> runSelected());
        progress.setId("lab-progress");
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.setVisible(false);
        progress.setManaged(false);
        progressLabel.setId("lab-progress-label");
        HBox.setHgrow(progress, Priority.ALWAYS);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(6);
        input.setId("lab-input");
        operations.setId("lab-operations");
        expected.setId("lab-expected");
        grid.addRow(0, Ui.label("Entradas", "detail-key"), input);
        grid.addRow(1, Ui.label("Operaciones", "detail-key"), operations);
        grid.addRow(2, Ui.label("Esperado", "detail-key"), expected);
        grid.getChildren().stream().filter(node -> GridPane.getColumnIndex(node) == 0)
                .forEach(node -> ((Label) node).setMinWidth(Region.USE_PREF_SIZE));

        // FlowPane: en anchos reducidos el botón pasa a la línea siguiente en lugar de recortar el título.
        title.setMinWidth(Region.USE_PREF_SIZE);
        testCase.setMinWidth(Region.USE_PREF_SIZE);
        HBox titleRow = new HBox(10, title, testCase);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        titleRow.setMinHeight(42);
        FlowPane top = new FlowPane(16, 8, titleRow, run);
        top.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(12, progress, progressLabel);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.managedProperty().bind(progress.managedProperty());
        actions.visibleProperty().bind(progress.visibleProperty());
        grid.getStyleClass().add("lab-scenario-grid");
        VBox card = Ui.card(top, description, grid, actions);
        card.setSpacing(8);
        card.setStyle("-fx-padding: 14 18 14 18;");
        card.setId("lab-scenario-card");
        return card;
    }

    private VBox resultCard() {
        statusBox.setId("lab-status");
        metrics.setId("lab-metrics");
        metrics.getStyleClass().add("detail-box");

        renderTree.setId("lab-render-tree");
        renderTree.setOnAction(event -> renderCurrentTree());
        renderInfo.setId("lab-render-info");
        treeArea.getChildren().add(canvas.view());
        treeArea.setMinHeight(250);
        VBox.setVgrow(treeArea, Priority.ALWAYS);
        canvas.view().setId("lab-tree-scroll");

        HBox orders = new HBox(6);
        for (String order : List.of("Inorden", "Preorden", "Postorden")) {
            ToggleButton toggle = new ToggleButton(order);
            toggle.getStyleClass().add("traversal-toggle");
            toggle.setToggleGroup(orderGroup);
            toggle.setUserData(order);
            toggle.setId("lab-order-" + order.toLowerCase());
            orders.getChildren().add(toggle);
        }
        orderGroup.getToggles().get(0).setSelected(true);
        orderGroup.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                old.setSelected(true);
                return;
            }
            loadPlayer();
        });
        previous.setId("lab-step-previous");
        next.setId("lab-step-next");
        restart.setId("lab-step-reset");
        stepLabel.setId("lab-step-label");
        stepLabel.setMinWidth(Region.USE_PREF_SIZE);
        previous.setOnAction(event -> step(player::previous));
        next.setOnAction(event -> step(player::next));
        restart.setOnAction(event -> step(() -> {
            player.reset();
            return true;
        }));
        // FlowPane: en anchos reducidos los controles pasan a una segunda línea en lugar de recortarse.
        orders.getChildren().forEach(node -> ((ToggleButton) node).setMinWidth(Region.USE_PREF_SIZE));
        FlowPane stepper = new FlowPane(8, 6, orders, stepLabel, previous, next, restart);
        stepper.setAlignment(Pos.CENTER_LEFT);
        HBox treeTools = new HBox(10, renderInfo, Ui.hSpacer(), renderTree);
        treeTools.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(renderInfo, Priority.ALWAYS);
        VBox treeTab = new VBox(8, treeTools, treeArea, stepper);
        treeTab.setPadding(new Insets(10, 2, 2, 2));

        buildChecksTable();
        log.setId("lab-log");
        traversals.setId("lab-traversals");
        ScrollPane traversalScroll = new ScrollPane(traversals);
        traversalScroll.setFitToWidth(true);
        traversalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        tabs.setId("lab-tabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().setAll(
                tab("Árbol resultante", treeTab, "lab-tab-tree"),
                tab("Comprobaciones", checks, "lab-tab-checks"),
                tab("Recorridos", traversalScroll, "lab-tab-traversals"),
                tab("Operaciones", log, "lab-tab-log"));
        tabs.setMinHeight(250);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        treeArea.setMinHeight(140);

        metrics.setMinWidth(Region.USE_PREF_SIZE);
        metrics.setMaxWidth(Region.USE_PREF_SIZE);
        VBox card = Ui.card(statusBox, metrics, tabs);
        card.setSpacing(10);
        card.setStyle("-fx-padding: 14 18 14 18;");
        card.setId("lab-result-card");
        return card;
    }

    private static Tab tab(String text, Node content, String id) {
        Tab tab = new Tab(text, content);
        tab.setId(id);
        return tab;
    }

    private void buildChecksTable() {
        checks.setId("lab-checks-table");
        checks.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        checks.setPlaceholder(Ui.label("Sin comprobaciones: el escenario no se ha ejecutado.", "muted"));
        TableColumn<LaboratoryCheck, String> what = textColumn("Comprobación", LaboratoryCheck::description, 300);
        TableColumn<LaboratoryCheck, String> exp = textColumn("Esperado", LaboratoryCheck::expected, 150);
        TableColumn<LaboratoryCheck, String> act = textColumn("Obtenido", LaboratoryCheck::actual, 150);
        TableColumn<LaboratoryCheck, LaboratoryCheck> state = new TableColumn<>("Estado");
        state.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        state.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LaboratoryCheck check, boolean empty) {
                super.updateItem(check, empty);
                setText(null);
                setGraphic(empty || check == null ? null : statusPill(check.passed() ? "PASS" : "FAIL"));
            }
        });
        state.setPrefWidth(90);
        state.setMinWidth(80);
        checks.getColumns().setAll(List.of(what, exp, act, state));
        checks.getColumns().forEach(column -> column.setSortable(false));
        checks.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(LaboratoryCheck check, boolean empty) {
                super.updateItem(check, empty);
                pseudoClassStateChanged(FAILED, !empty && check != null && !check.passed());
            }
        });
    }

    private static TableColumn<LaboratoryCheck, String> textColumn(String title, java.util.function.Function<LaboratoryCheck, String> value,
                                                                   double width) {
        TableColumn<LaboratoryCheck, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(value.apply(data.getValue())));
        column.setPrefWidth(width);
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                setText(empty ? null : text);
                setTooltip(empty || text == null || text.length() < 40 ? null : new javafx.scene.control.Tooltip(text));
            }
        });
        return column;
    }

    // ------------------------------------------------------------------ selección y presentación

    private void select(String id) {
        selectedId = id;
        items.forEach((key, button) -> {
            button.getStyleClass().remove("lab-item-selected");
            if (key.equals(id)) {
                button.getStyleClass().add("lab-item-selected");
            }
        });
        LaboratoryScenario scenario = laboratory.scenario(id).orElseThrow();
        title.setText(scenario.title());
        testCase.setText(scenario.testCase());
        description.setText(scenario.description());
        input.setText(scenario.input());
        operations.setText(String.join(" → ", scenario.operations()));
        expected.setText(scenario.expected());
        show(Optional.ofNullable(results.get(id)));
    }

    private void show(Optional<LaboratoryResult> maybe) {
        renderMillis = null;
        if (maybe.isEmpty()) {
            HBox pending = Ui.banner(Ui.Tone.INFO, "Pendiente",
                    "El escenario todavía no se ha ejecutado en esta sesión. Pulse «Ejecutar prueba».");
            pending.setId("lab-status-banner");
            statusBox.getChildren().setAll(pending);
            metrics.setVisible(false);
            metrics.setManaged(false);
            tabs.setVisible(false);
            tabs.setManaged(false);
            canvas.render(TreeLayout.of(null));
            checks.getItems().clear();
            return;
        }
        LaboratoryResult result = maybe.get();
        statusBox.getChildren().setAll(statusBanner(result));
        checks.getItems().setAll(result.checks());
        tabs.getTabs().get(1).setText("Comprobaciones (" + result.passedChecks() + "/" + result.checks().size() + ")");
        fillTraversals(result);
        log.getItems().setAll(result.log());
        metrics.setVisible(true);
        metrics.setManaged(true);
        tabs.setVisible(true);
        tabs.setManaged(true);
        if (result.nodeCount() <= AUTO_RENDER_LIMIT) {
            renderCurrentTree();
        } else {
            canvas.render(TreeLayout.of(null));
            renderInfo.setText("Árbol de " + com.avlmarket.ui.common.Formats.count(result.nodeCount()) + " nodos: por rendimiento no se dibuja "
                    + "automáticamente. El resumen, las comprobaciones y los recorridos completos están disponibles.");
            renderTree.setVisible(true);
            renderTree.setManaged(true);
            renderTree.setDisable(running);
        }
        fillMetrics(result);
        loadPlayer();
    }

    private HBox statusBanner(LaboratoryResult result) {
        HBox banner = switch (result.status()) {
            case PASS -> Ui.banner(Ui.Tone.SUCCESS, "PASS · " + result.passedChecks() + " de " + result.checks().size()
                    + " comprobaciones satisfactorias", "Todos los valores obtenidos del AVL coinciden con los esperados.");
            case FAIL -> {
                List<LaboratoryCheck> failed = result.failedChecks();
                String first = failed.isEmpty() ? "El escenario no realizó comprobaciones."
                        : failed.get(0).description() + ": esperado «" + failed.get(0).expected() + "», obtenido «"
                        + failed.get(0).actual() + "».";
                yield Ui.banner(Ui.Tone.ERROR, "FAIL · " + failed.size() + " de " + result.checks().size()
                        + " comprobaciones no coinciden", first);
            }
            case ERROR -> Ui.banner(Ui.Tone.ERROR, "ERROR · ejecución interrumpida por una excepción inesperada",
                    result.error() + " (se conservan " + result.checks().size() + " comprobaciones previas).");
        };
        banner.setId("lab-status-banner");
        return banner;
    }

    private void fillMetrics(LaboratoryResult result) {
        metrics.getChildren().clear();
        metric(0, "Nodos", String.valueOf(result.nodeCount()), "lab-metric-nodes");
        metric(1, "Altura", String.valueOf(result.height()), "lab-metric-height");
        metric(2, "Raíz", result.rootCode() == null ? "—" : String.valueOf(result.rootCode()), "lab-metric-root");
        metric(3, "Rotaciones", String.valueOf(result.rotations()), "lab-metric-rotations");
        metric(4, "Escenario", duration(result), "lab-metric-duration");
        metric(5, "Renderizado", renderMillis == null ? "no dibujado" : renderMillis + " ms", "lab-metric-render");
    }

    private void metric(int column, String key, String value, String id) {
        Label valueLabel = Ui.label(value, "detail-value");
        valueLabel.setId(id);
        VBox box = new VBox(1, Ui.label(key, "detail-key"), valueLabel);
        box.setMinWidth(Region.USE_PREF_SIZE);
        metrics.add(box, column, 0);
    }

    private void renderCurrentTree() {
        LaboratoryResult result = results.get(selectedId);
        if (result == null) {
            return;
        }
        long start = System.nanoTime();
        TreeLayout layout = TreeLayout.of(result.snapshot());
        canvas.render(layout);
        renderMillis = (System.nanoTime() - start) / 1_000_000;
        renderInfo.setText(result.nodeCount() <= AUTO_RENDER_LIMIT
                ? "Árbol resultante real (código, altura y FB por nodo). Use los recorridos para resaltar el orden de visita."
                : "Árbol de " + result.nodeCount() + " nodos dibujado a escala real y centrado en la raíz; use el "
                + "desplazamiento o Ctrl + rueda para explorarlo.");
        renderTree.setVisible(false);
        renderTree.setManaged(false);
        canvas.setZoom(1.0);
        layout.root().ifPresent(rootNode -> canvas.reveal(rootNode.code()));
        fillMetrics(result);
        loadPlayer();
    }

    private void fillTraversals(LaboratoryResult result) {
        traversals.getChildren().setAll(
                sequence("Inorden (izq. → raíz → der.)", result.inOrder(), "lab-seq-inorder"),
                sequence("Preorden (raíz → izq. → der.)", result.preOrder(), "lab-seq-preorder"),
                sequence("Postorden (izq. → der. → raíz)", result.postOrder(), "lab-seq-postorder"));
    }

    private static VBox sequence(String name, List<Integer> codes, String id) {
        FlowPane chips = new FlowPane(5, 5);
        chips.setId(id);
        for (Integer code : codes) {
            chips.getChildren().add(Ui.label(String.valueOf(code), "sequence-chip"));
        }
        return new VBox(6, Ui.label(name + " · " + codes.size() + " nodos", "field-label"), chips);
    }

    private void loadPlayer() {
        LaboratoryResult result = results.get(selectedId);
        List<Integer> sequence = List.of();
        if (result != null && canvas.drawnNodeCount() > 0) {
            String order = (String) orderGroup.getSelectedToggle().getUserData();
            sequence = switch (order) {
                case "Preorden" -> result.preOrder();
                case "Postorden" -> result.postOrder();
                default -> result.inOrder();
            };
        }
        player = new TraversalPlayer(sequence);
        renderStep();
    }

    private void step(java.util.function.BooleanSupplier action) {
        action.getAsBoolean();
        renderStep();
    }

    private void renderStep() {
        int total = player.sequence().size();
        int position = player.position();
        stepLabel.setText(total == 0 ? "Recorrido no disponible" : "Paso " + (position + 1) + " de " + total);
        previous.setDisable(running || position < 0);
        next.setDisable(running || total == 0 || player.isFinished());
        restart.setDisable(running || position < 0);
        Integer current = player.current().isPresent() ? player.current().getAsInt() : null;
        canvas.highlightTraversal(player.visited(), current);
    }

    private void updateItem(String id) {
        Label pill = itemStatus.get(id);
        LaboratoryResult result = results.get(id);
        pill.getStyleClass().removeIf(style -> style.startsWith("lab-pill-"));
        if (result == null) {
            pill.setText("Pendiente");
            pill.getStyleClass().add("lab-pill-pending");
        } else {
            pill.setText(result.status().name());
            pill.getStyleClass().add("lab-pill-" + result.status().name().toLowerCase());
        }
    }

    private void markRunning(String id) {
        Label pill = itemStatus.get(id);
        pill.getStyleClass().removeIf(style -> style.startsWith("lab-pill-"));
        pill.getStyleClass().add("lab-pill-running");
        pill.setText("En ejecución");
    }

    private void updateSummary() {
        long pass = results.values().stream().filter(r -> r.status() == LaboratoryResult.Status.PASS).count();
        long fail = results.values().stream().filter(r -> r.status() == LaboratoryResult.Status.FAIL).count();
        long error = results.values().stream().filter(r -> r.status() == LaboratoryResult.Status.ERROR).count();
        int total = laboratory.scenarios().size();
        summary.setText(results.isEmpty() ? "0 de " + total + " ejecutados"
                : results.size() + " de " + total + " ejecutados · " + pass + " PASS · " + fail + " FAIL · " + error + " ERROR");
    }

    // ------------------------------------------------------------------ ejecución en segundo plano

    private void setRunning(boolean value, String message) {
        running = value;
        run.setDisable(value);
        runAll.setDisable(value);
        reset.setDisable(value);
        renderTree.setDisable(value);
        items.values().forEach(item -> item.setDisable(value));
        progress.setVisible(value);
        progress.setManaged(value);
        // Durante una ejecución el texto está enlazado al mensaje de la tarea y no puede asignarse.
        if (!progressLabel.textProperty().isBound()) {
            progressLabel.setText(message);
        }
        renderStep();
    }

    private void runSelected() {
        if (running) {
            return; // evita ejecuciones concurrentes accidentales
        }
        String id = selectedId;
        LaboratoryScenario scenario = laboratory.scenario(id).orElseThrow();
        Task<LaboratoryResult> task = new Task<>() {
            @Override
            protected LaboratoryResult call() {
                updateProgress(-1, 1);
                return laboratory.run(id, (done, total) -> {
                    updateProgress(done, total);
                    updateMessage("Insertados " + done + " de " + total);
                });
            }
        };
        progress.progressProperty().bind(task.progressProperty());
        progressLabel.textProperty().bind(task.messageProperty());
        setRunning(true, "");
        markRunning(id);
        statusBox.getChildren().setAll(Ui.banner(Ui.Tone.INFO, "En ejecución", "Ejecutando «" + scenario.title()
                + "» en un árbol AVL independiente…"));
        task.setOnSucceeded(event -> finish(() -> {
            LaboratoryResult result = task.getValue();
            results.put(id, result);
            updateItem(id);
            shell.toasts().info("Laboratorio: " + scenario.title(), result.status().name() + " · " + result.passedChecks()
                    + "/" + result.checks().size() + " comprobaciones · " + duration(result));
            if (id.equals(selectedId)) {
                show(Optional.of(result));
                Platform.runLater(() -> root.setVvalue(1.0)); // muestra el resultado recién obtenido
            }
        }));
        task.setOnFailed(event -> finish(() -> {
            updateItem(id);
            shell.toasts().error("Laboratorio: error inesperado", String.valueOf(task.getException()));
            show(Optional.ofNullable(results.get(id)));
        }));
        executor.submit(task);
    }

    private void runAll() {
        if (running) {
            return;
        }
        List<LaboratoryScenario> all = laboratory.scenarios();
        Task<List<LaboratoryResult>> task = new Task<>() {
            @Override
            protected List<LaboratoryResult> call() {
                List<LaboratoryResult> done = new ArrayList<>();
                for (int i = 0; i < all.size(); i++) {
                    LaboratoryScenario scenario = all.get(i);
                    updateMessage("Escenario " + (i + 1) + " de " + all.size() + ": " + scenario.title());
                    updateProgress(i, all.size());
                    Platform.runLater(() -> markRunning(scenario.id()));
                    LaboratoryResult result = laboratory.run(scenario.id()); // árbol nuevo en cada escenario
                    done.add(result);
                    Platform.runLater(() -> {
                        results.put(scenario.id(), result);
                        updateItem(scenario.id());
                        updateSummary();
                    });
                }
                updateProgress(all.size(), all.size());
                return done;
            }
        };
        progress.progressProperty().bind(task.progressProperty());
        progressLabel.textProperty().bind(task.messageProperty());
        setRunning(true, "");
        task.setOnSucceeded(event -> finish(() -> {
            show(Optional.ofNullable(results.get(selectedId)));
            showSummaryDialog(task.getValue());
        }));
        task.setOnFailed(event -> finish(() -> shell.toasts().error("Laboratorio: error inesperado",
                String.valueOf(task.getException()))));
        executor.submit(task);
    }

    /** Restaura los controles siempre, también tras errores. */
    private void finish(Runnable action) {
        progress.progressProperty().unbind();
        progressLabel.textProperty().unbind();
        try {
            action.run();
        } finally {
            setRunning(false, "");
            items.keySet().forEach(this::updateItem);
            updateSummary();
        }
    }

    private void resetResults() {
        if (running) {
            return;
        }
        results.clear();
        items.keySet().forEach(this::updateItem);
        updateSummary();
        show(Optional.empty());
        shell.toasts().info("Laboratorio reiniciado", "Todos los escenarios vuelven a estado pendiente. El inventario no cambió.");
    }

    private void showSummaryDialog(List<LaboratoryResult> all) {
        GridPane table = new GridPane();
        table.setId("lab-summary-table");
        table.setHgap(18);
        table.setVgap(6);
        table.addRow(0, Ui.label("Caso", "detail-key"), Ui.label("Escenario", "detail-key"),
                Ui.label("Estado", "detail-key"), Ui.label("Comprobaciones", "detail-key"), Ui.label("Duración", "detail-key"));
        int row = 1;
        long pass = 0;
        for (LaboratoryResult result : all) {
            if (result.status() == LaboratoryResult.Status.PASS) {
                pass++;
            }
            table.addRow(row++, Ui.label(result.scenario().testCase()), Ui.label(result.scenario().title()),
                    statusPill(result.status().name()), Ui.label(result.passedChecks() + "/" + result.checks().size()),
                    Ui.label(duration(result)));
        }
        long checksTotal = all.stream().mapToLong(r -> r.checks().size()).sum();
        long checksPassed = all.stream().mapToLong(LaboratoryResult::passedChecks).sum();
        Label headline = Ui.label(pass + " de " + all.size() + " escenarios PASS · " + checksPassed + " de " + checksTotal
                + " comprobaciones satisfactorias", "card-title");
        headline.setId("lab-summary-headline");
        Button close = Ui.button("Cerrar", "close", false, "action-secondary");
        close.setId("lab-summary-close");
        close.setOnAction(event -> shell.modals().close());
        HBox header = new HBox(10, Assets.icon("lab", true, 22), Ui.label("Resumen de «Ejecutar todas»"));
        header.getStyleClass().addAll("modal-header", "modal-header-primary");
        VBox body = new VBox(12, headline, Ui.wrapping("Cada escenario se ejecutó en su propio árbol AVL nuevo. El inventario "
                + "comercial no se modificó.", "muted"), table);
        body.getStyleClass().add("modal-body");
        HBox footer = new HBox(close);
        footer.getStyleClass().add("modal-footer");
        VBox dialog = new VBox(header, body, footer);
        dialog.getStyleClass().add("modal-card");
        dialog.setId("lab-summary-dialog");
        dialog.setPrefWidth(760);
        shell.modals().open(dialog, shell.modals()::close, close);
    }

    private static Label statusPill(String status) {
        Label pill = Ui.label(status, "lab-pill", "lab-pill-" + status.toLowerCase());
        pill.setMinWidth(Region.USE_PREF_SIZE);
        return pill;
    }

    /** Duración real medida; por debajo de 1 ms se indica «< 1 ms» en lugar de un 0 engañoso. */
    private static String duration(LaboratoryResult result) {
        return result.durationMillis() == 0 ? "< 1 ms" : result.durationMillis() + " ms";
    }

    private static String categoryName(LaboratoryScenario.Category category) {
        return switch (category) {
            case ROTATION -> "Rotaciones";
            case DELETION -> "Eliminaciones";
            case VALIDATION -> "Validaciones";
            case BULK -> "Carga masiva";
        };
    }

    // ------------------------------------------------------------------ AppView y verificación

    public boolean isRunning() {
        return running;
    }

    public Optional<LaboratoryResult> result(String id) {
        return Optional.ofNullable(results.get(id));
    }

    public TreeCanvas canvas() {
        return canvas;
    }

    @Override
    public Node root() {
        return root;
    }
}
