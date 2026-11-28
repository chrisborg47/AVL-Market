package com.avlmarket.ui.tree;

import javafx.geometry.Bounds;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Cursor;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.transform.Scale;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

/**
 * Dibujo JavaFX de un {@link TreeLayout}. Solo consume la distribución calculada a partir de los
 * snapshots inmutables; nunca accede a nodos internos del AVL. Las aristas se agregan en una capa
 * inferior y los nodos en una superior. Incluye zoom con área desplazable.
 */
public final class TreeCanvas {

    public static final double MIN_ZOOM = 0.02;
    public static final double MAX_ZOOM = 2.0;

    private static final Color ROOT_FILL = Color.web("#E4F0FB");
    private static final Color ROOT_STROKE = Color.web("#247BCD");
    private static final Color NODE_FILL = Color.web("#E8F7E9");
    private static final Color NODE_STROKE = Color.web("#258C43");
    private static final Color INVALID_FILL = Color.web("#FDEEEF");
    private static final Color INVALID_STROKE = Color.web("#DC454F");
    private static final Color EDGE = Color.web("#008D91");
    private static final Color TEXT = Color.web("#123B60");
    private static final Color CURRENT_FILL = Color.web("#008D91");
    private static final Color VISITED_FILL = Color.web("#CDEDEE");
    private static final Font CODE_FONT = Font.font("Segoe UI", FontWeight.BOLD, 15);
    private static final Font DETAIL_FONT = Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11);

    private final Pane drawing = new Pane();
    private final Group edgeLayer = new Group();
    private final Group nodeLayer = new Group();
    private final Scale scale = new Scale(1, 1, 0, 0);
    private final ScrollPane scroll;
    private StackPane centered;
    private final Map<Integer, NodeShape> shapes = new HashMap<>();
    private TreeLayout layout = TreeLayout.of(null);
    private IntConsumer onSelect = code -> { };
    private int rebuilds;
    private double dragStartX;
    private double dragStartY;
    private double dragStartH;
    private double dragStartV;
    private boolean dragCandidate;
    private boolean dragging;
    private boolean suppressClick;

    public TreeCanvas() {
        drawing.setId("tree-drawing");
        drawing.getChildren().addAll(edgeLayer, nodeLayer);
        drawing.getTransforms().add(scale);
        Group zoomGroup = new Group(drawing);
        centered = new StackPane(zoomGroup);
        scroll = new ScrollPane(centered);
        scroll.setId("tree-scroll");
        scroll.setPannable(true);
        // El contenido se centra cuando es menor que el área visible.
        centered.minWidthProperty().bind(scroll.widthProperty().subtract(4));
        centered.minHeightProperty().bind(scroll.heightProperty().subtract(4));
        scroll.addEventFilter(javafx.scene.input.ScrollEvent.SCROLL, event -> {
            if (event.isControlDown()) {
                setZoom(zoom() * (event.getDeltaY() > 0 ? 1.15 : 1 / 1.15));
                event.consume();
            }
        });
        // ScrollPane.pannable no actualiza de forma fiable los límites cuando el contenido se escala.
        // El pan explícito usa el exceso real del lienzo y no se activa si el árbol cabe en el viewport.
        scroll.addEventFilter(MouseEvent.MOUSE_PRESSED, this::startPan);
        scroll.addEventFilter(MouseEvent.MOUSE_DRAGGED, this::dragPan);
        scroll.addEventFilter(MouseEvent.MOUSE_RELEASED, this::finishPan);
        scroll.addEventFilter(MouseEvent.MOUSE_MOVED, event -> updatePanCursor());
    }

    public ScrollPane view() {
        return scroll;
    }

    public void onSelect(IntConsumer listener) {
        this.onSelect = listener;
    }

    /** Reconstruye el dibujo completo. Se invoca solo cuando cambia la estructura. */
    public void render(TreeLayout newLayout) {
        this.layout = newLayout;
        rebuilds++;
        shapes.clear();
        edgeLayer.getChildren().clear();
        nodeLayer.getChildren().clear();
        drawing.setPrefSize(newLayout.width(), newLayout.height());
        drawing.setMinSize(newLayout.width(), newLayout.height());
        drawing.setMaxSize(newLayout.width(), newLayout.height());

        for (TreeLayout.Edge edge : newLayout.edges()) {
            Line line = new Line(edge.x1(), edge.y1(), edge.x2(), edge.y2());
            line.setStroke(EDGE);
            line.setStrokeWidth(2.4);
            line.setId("tree-edge-" + edge.parentCode() + "-" + edge.childCode());
            edgeLayer.getChildren().add(line);
        }
        for (TreeLayout.PlacedNode node : newLayout.nodes()) {
            NodeShape shape = new NodeShape(node);
            shapes.put(node.code(), shape);
            nodeLayer.getChildren().add(shape.group);
        }
    }

    public TreeLayout layout() {
        return layout;
    }

    /** Cantidad de reconstrucciones completas realizadas (verificación de redibujos innecesarios). */
    public int rebuildCount() {
        return rebuilds;
    }

    public int drawnNodeCount() {
        return nodeLayer.getChildren().size();
    }

    public int drawnEdgeCount() {
        return edgeLayer.getChildren().size();
    }

    /** Textos dibujados de un nodo (código, altura y factor), para verificar correspondencia. */
    public List<String> drawnTexts(int code) {
        NodeShape shape = shapes.get(code);
        return shape == null ? List.of() : List.of(shape.codeText.getText(), shape.heightText.getText(),
                shape.balanceText.getText());
    }

    /** Límites dibujados de un nodo en coordenadas del lienzo sin escala. */
    public Bounds drawnBounds(int code) {
        return shapes.get(code).body.getBoundsInParent();
    }

    public void select(int code) {
        shapes.values().forEach(shape -> shape.setSelected(shape.node.code() == code));
    }

    /** Marca el nodo actual y los visitados de un recorrido; códigos inexistentes se ignoran. */
    public void highlightTraversal(List<Integer> visited, Integer current) {
        shapes.values().forEach(shape -> shape.setTraversal(false, false));
        for (Integer code : visited) {
            NodeShape shape = shapes.get(code);
            if (shape != null) {
                shape.setTraversal(true, code.equals(current));
            }
        }
        if (current != null) {
            reveal(current);
        }
    }

    public double zoom() {
        return scale.getX();
    }

    public void setZoom(double value) {
        double clamped = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, value));
        scale.setX(clamped);
        scale.setY(clamped);
        javafx.application.Platform.runLater(this::updatePanCursor);
    }

    /** Indica si existe contenido fuera del viewport; los árboles pequeños no requieren pan. */
    public boolean canPan() {
        return horizontalOverflow() > 0.5 || verticalOverflow() > 0.5;
    }

    private double horizontalOverflow() {
        double content = Math.max(centered.getBoundsInLocal().getWidth(), layout.width() * zoom());
        return Math.max(0, content - scroll.getViewportBounds().getWidth());
    }

    private double verticalOverflow() {
        double content = Math.max(centered.getBoundsInLocal().getHeight(), layout.height() * zoom());
        return Math.max(0, content - scroll.getViewportBounds().getHeight());
    }

    private void startPan(MouseEvent event) {
        if (!canPan()) {
            dragCandidate = false;
            return;
        }
        dragStartX = event.getSceneX();
        dragStartY = event.getSceneY();
        dragStartH = scroll.getHvalue();
        dragStartV = scroll.getVvalue();
        dragCandidate = true;
        dragging = false;
    }

    private void dragPan(MouseEvent event) {
        if (!dragCandidate) {
            return;
        }
        double dx = event.getSceneX() - dragStartX;
        double dy = event.getSceneY() - dragStartY;
        if (!dragging && Math.hypot(dx, dy) < 4) {
            return;
        }
        dragging = true;
        suppressClick = true;
        double horizontal = horizontalOverflow();
        double vertical = verticalOverflow();
        if (horizontal > 0) {
            scroll.setHvalue(clamp(dragStartH - dx / horizontal));
        }
        if (vertical > 0) {
            scroll.setVvalue(clamp(dragStartV - dy / vertical));
        }
        scroll.setCursor(Cursor.CLOSED_HAND);
        event.consume();
    }

    private void finishPan(MouseEvent event) {
        if (!dragCandidate) {
            return;
        }
        boolean moved = dragging;
        dragCandidate = false;
        dragging = false;
        updatePanCursor();
        if (moved) {
            event.consume();
            // MouseClicked se entrega en el mismo pulso después de MouseReleased.
            javafx.application.Platform.runLater(() -> suppressClick = false);
        }
    }

    private void updatePanCursor() {
        if (!dragging) {
            scroll.setCursor(canPan() ? Cursor.OPEN_HAND : Cursor.DEFAULT);
        }
    }

    /** Ajusta la escala para ver el árbol completo (vista general); nunca amplía más allá de 100 %. */
    public void fit() {
        double availableWidth = Math.max(100, scroll.getViewportBounds().getWidth() - 8);
        double availableHeight = Math.max(100, scroll.getViewportBounds().getHeight() - 8);
        setZoom(Math.min(1.0, Math.min(availableWidth / layout.width(), availableHeight / layout.height())));
        scroll.layout();
        scroll.setHvalue(0.5);
        scroll.setVvalue(0);
    }

    /**
     * Desplaza el área visible para centrar un nodo. Si la escala acaba de cambiar, el ScrollPane aún
     * no conoce los nuevos límites del contenido: se fuerza el layout y se repite en el siguiente pulso.
     */
    public void reveal(int code) {
        scroll.layout();
        applyReveal(code);
        javafx.application.Platform.runLater(() -> applyReveal(code));
    }

    private void applyReveal(int code) {
        layout.node(code).ifPresent(node -> {
            double contentWidth = layout.width() * zoom();
            double contentHeight = layout.height() * zoom();
            double viewWidth = scroll.getViewportBounds().getWidth();
            double viewHeight = scroll.getViewportBounds().getHeight();
            if (contentWidth > viewWidth) {
                scroll.setHvalue(clamp((node.centerX() * zoom() - viewWidth / 2) / (contentWidth - viewWidth)));
            }
            if (contentHeight > viewHeight) {
                scroll.setVvalue(clamp((node.centerY() * zoom() - viewHeight / 2) / (contentHeight - viewHeight)));
            }
        });
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private static String signed(int balance) {
        return balance > 0 ? "+" + balance : balance < 0 ? "−" + Math.abs(balance) : "0";
    }

    private static Color balanceColor(int balance) {
        if (balance == 0) {
            return Color.web("#258C43");
        }
        if (balance == 1 || balance == -1) {
            return balance > 0 ? Color.web("#247BCD") : Color.web("#123B60");
        }
        return Color.web("#DC454F");
    }

    /** Representación de un nodo: píldora (círculo si el código es corto) con tres líneas. */
    private final class NodeShape {
        private final TreeLayout.PlacedNode node;
        private final Group group = new Group();
        private final Rectangle body;
        private final Text codeText;
        private final Text heightText;
        private final Text balanceText;
        private final boolean invalid;

        NodeShape(TreeLayout.PlacedNode node) {
            this.node = node;
            this.invalid = Math.abs(node.balanceFactor()) > 1;
            double w = node.width();
            double h = TreeLayout.NODE_HEIGHT;
            body = new Rectangle(node.centerX() - w / 2, node.centerY() - h / 2, w, h);
            body.setArcWidth(h);
            body.setArcHeight(h);
            codeText = text(String.valueOf(node.code()), CODE_FONT, node.centerY() - 12);
            heightText = text("h=" + node.height(), DETAIL_FONT, node.centerY() + 4);
            balanceText = text("FB=" + signed(node.balanceFactor()), DETAIL_FONT, node.centerY() + 17);
            group.getChildren().addAll(body, codeText, heightText, balanceText);
            group.setId("tree-node-" + node.code());
            group.setOnMouseClicked(event -> {
                if (suppressClick) {
                    event.consume();
                    return;
                }
                onSelect.accept(node.code());
                event.consume();
            });
            group.setCursor(Cursor.DEFAULT);
            setTraversal(false, false);
        }

        private Text text(String value, Font font, double centerY) {
            Text text = new Text(value);
            text.setFont(font);
            text.setTextOrigin(VPos.CENTER);
            text.setTextAlignment(TextAlignment.CENTER);
            text.setWrappingWidth(node.width());
            text.setX(node.centerX() - node.width() / 2);
            text.setY(centerY);
            text.setMouseTransparent(true);
            return text;
        }

        void setSelected(boolean selected) {
            body.setStrokeWidth(selected ? 4.5 : node.isRoot() ? 3 : 2);
            if (selected) {
                body.setStroke(Color.web("#008D91"));
                body.getStrokeDashArray().setAll(6.0, 4.0);
            } else {
                body.setStroke(invalid ? INVALID_STROKE : node.isRoot() ? ROOT_STROKE : NODE_STROKE);
                body.getStrokeDashArray().clear();
            }
        }

        void setTraversal(boolean visited, boolean current) {
            Color fill = invalid ? INVALID_FILL : node.isRoot() ? ROOT_FILL : NODE_FILL;
            if (visited) {
                fill = current ? CURRENT_FILL : VISITED_FILL;
            }
            body.setFill(fill);
            Color textColor = current ? Color.WHITE : TEXT;
            codeText.setFill(textColor);
            heightText.setFill(current ? Color.WHITE : Color.web("#4F6B82"));
            balanceText.setFill(current ? Color.WHITE : balanceColor(node.balanceFactor()));
            setSelected(false);
        }
    }
}
