package com.avlmarket.ui.tree;

import com.avlmarket.structure.AvlNodeSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Distribución gráfica determinista del AVL, independiente de JavaFX (se prueba en Surefire).
 *
 * <p>Algoritmo: la coordenada horizontal sigue el <b>recorrido inorden</b> y la vertical la
 * <b>profundidad</b>. Cada nodo ocupa una columna propia: su centro es el borde derecho del nodo
 * anterior en inorden más una separación fija más la mitad de su propio ancho. Consecuencias:</p>
 * <ul>
 *   <li>Ningún par de nodos se superpone (los intervalos horizontales son disjuntos).</li>
 *   <li>Todo el subárbol izquierdo queda a la izquierda del padre y el derecho a su derecha, por la
 *       propiedad de orden del ABB; las ramas nunca se invierten.</li>
 *   <li>La misma estructura produce siempre la misma distribución.</li>
 * </ul>
 * <p>Complejidad O(n) en tiempo y memoria; la recursión tiene profundidad igual a la altura
 * (≈ 1,44·log₂ n en un AVL).</p>
 */
public final class TreeLayout {

    public static final double NODE_HEIGHT = 58;
    public static final double MIN_NODE_WIDTH = 58;
    public static final double LEVEL_SPACING = 80;
    public static final double MARGIN = 30;
    /** Separación horizontal: más amplia en árboles pequeños para que sean más legibles. */
    public static final double WIDE_GAP = 22;
    public static final double COMPACT_GAP = 12;
    public static final int COMPACT_THRESHOLD = 31;

    public enum Side { ROOT, LEFT, RIGHT }

    /** Nodo posicionado; coordenadas del centro en el sistema del lienzo (sin escala). */
    public record PlacedNode(int code, int height, int balanceFactor, int depth, int inOrderIndex,
                             double centerX, double centerY, double width, Side side, Integer parentCode) {

        public double minX() {
            return centerX - width / 2;
        }

        public double maxX() {
            return centerX + width / 2;
        }

        public boolean isRoot() {
            return side == Side.ROOT;
        }
    }

    /** Conexión padre-hijo, de centro a centro (se dibuja detrás de los nodos). */
    public record Edge(int parentCode, int childCode, Side side, double x1, double y1, double x2, double y2) {
    }

    private final List<PlacedNode> nodes;
    private final List<Edge> edges;
    private final Map<Integer, PlacedNode> byCode;
    private final double width;
    private final double height;
    private final double gap;

    private TreeLayout(List<PlacedNode> nodes, List<Edge> edges, double width, double height, double gap) {
        this.nodes = Collections.unmodifiableList(nodes);
        this.edges = Collections.unmodifiableList(edges);
        this.width = width;
        this.height = height;
        this.gap = gap;
        Map<Integer, PlacedNode> index = new HashMap<>();
        nodes.forEach(node -> index.put(node.code(), node));
        this.byCode = index;
    }

    public static TreeLayout of(AvlNodeSnapshot root) {
        int count = count(root);
        double gap = count <= COMPACT_THRESHOLD ? WIDE_GAP : COMPACT_GAP;
        Builder builder = new Builder(gap);
        builder.place(root, 0, Side.ROOT, null);
        List<Edge> edges = new ArrayList<>();
        for (PlacedNode node : builder.nodes) {
            if (node.parentCode() != null) {
                PlacedNode parent = builder.byCode.get(node.parentCode());
                edges.add(new Edge(parent.code(), node.code(), node.side(),
                        parent.centerX(), parent.centerY(), node.centerX(), node.centerY()));
            }
        }
        double width = builder.nodes.isEmpty() ? 2 * MARGIN : builder.cursor - gap + MARGIN;
        double height = builder.nodes.isEmpty() ? 2 * MARGIN
                : 2 * MARGIN + NODE_HEIGHT + builder.maxDepth * LEVEL_SPACING;
        return new TreeLayout(builder.nodes, edges, width, height, gap);
    }

    /** Ancho del nodo según los dígitos del código (los códigos admiten hasta 10 dígitos). */
    public static double nodeWidth(int code) {
        int digits = String.valueOf(code).length();
        return Math.max(MIN_NODE_WIDTH, 20 + digits * 9.5);
    }

    public List<PlacedNode> nodes() {
        return nodes;
    }

    public List<Edge> edges() {
        return edges;
    }

    public Optional<PlacedNode> node(int code) {
        return Optional.ofNullable(byCode.get(code));
    }

    public Optional<PlacedNode> root() {
        return nodes.stream().filter(PlacedNode::isRoot).findFirst();
    }

    public double width() {
        return width;
    }

    public double height() {
        return height;
    }

    public double gap() {
        return gap;
    }

    public boolean isEmpty() {
        return nodes.isEmpty();
    }

    private static int count(AvlNodeSnapshot node) {
        return node == null ? 0 : 1 + count(node.izquierdo()) + count(node.derecho());
    }

    /** Construcción en un solo recorrido inorden. */
    private static final class Builder {
        private final double gap;
        private final List<PlacedNode> nodes = new ArrayList<>();
        private final Map<Integer, PlacedNode> byCode = new HashMap<>();
        private double cursor = MARGIN;
        private int maxDepth;
        private int index;

        Builder(double gap) {
            this.gap = gap;
        }

        void place(AvlNodeSnapshot node, int depth, Side side, Integer parentCode) {
            if (node == null) {
                return;
            }
            place(node.izquierdo(), depth + 1, Side.LEFT, node.codigo());
            double nodeWidth = nodeWidth(node.codigo());
            double centerX = cursor + nodeWidth / 2;
            double centerY = MARGIN + NODE_HEIGHT / 2 + depth * LEVEL_SPACING;
            PlacedNode placed = new PlacedNode(node.codigo(), node.altura(), node.factorBalance(), depth, index++,
                    centerX, centerY, nodeWidth, side, parentCode);
            nodes.add(placed);
            byCode.put(node.codigo(), placed);
            cursor += nodeWidth + gap;
            maxDepth = Math.max(maxDepth, depth);
            place(node.derecho(), depth + 1, Side.RIGHT, node.codigo());
        }
    }
}
