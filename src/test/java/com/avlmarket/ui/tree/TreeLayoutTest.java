package com.avlmarket.ui.tree;

import com.avlmarket.model.Product;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.structure.AvlTree;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M07.3: distribución gráfica del AVL, probada sin JavaFX. Cada escenario usa un AvlTree
 * independiente; los valores esperados se derivan recorriendo el snapshot, no del algoritmo.
 */
class TreeLayoutTest {

    private static AvlTree tree(int... codes) {
        AvlTree tree = new AvlTree();
        for (int code : codes) {
            assertTrue(tree.insert(new Product(code, "P" + code, "Pruebas", BigDecimal.ONE, 1)));
        }
        return tree;
    }

    private static TreeLayout layout(AvlTree tree) {
        return TreeLayout.of(tree.rootSnapshot().orElse(null));
    }

    /** Recorre el snapshot de forma independiente y devuelve los pares (padre, hijo, lado). */
    private static void collect(AvlNodeSnapshot node, int depth, List<int[]> edges, List<int[]> nodes) {
        if (node == null) {
            return;
        }
        nodes.add(new int[] {node.codigo(), node.altura(), node.factorBalance(), depth});
        if (node.izquierdo() != null) {
            edges.add(new int[] {node.codigo(), node.izquierdo().codigo(), 0});
        }
        if (node.derecho() != null) {
            edges.add(new int[] {node.codigo(), node.derecho().codigo(), 1});
        }
        collect(node.izquierdo(), depth + 1, edges, nodes);
        collect(node.derecho(), depth + 1, edges, nodes);
    }

    /** Comprueba correspondencia completa con el snapshot y ausencia de superposiciones. */
    private static void assertFaithful(AvlTree tree, TreeLayout layout) {
        List<int[]> expectedEdges = new ArrayList<>();
        List<int[]> expectedNodes = new ArrayList<>();
        collect(tree.rootSnapshot().orElse(null), 0, expectedEdges, expectedNodes);

        assertEquals(expectedNodes.size(), layout.nodes().size(), "Un nodo dibujado por nodo del snapshot");
        for (int[] expected : expectedNodes) {
            TreeLayout.PlacedNode placed = layout.node(expected[0]).orElseThrow();
            assertEquals(expected[1], placed.height(), "Altura de " + expected[0]);
            assertEquals(expected[2], placed.balanceFactor(), "FB de " + expected[0]);
            assertEquals(expected[3], placed.depth(), "Profundidad de " + expected[0]);
            assertEquals(TreeLayout.MARGIN + TreeLayout.NODE_HEIGHT / 2 + expected[3] * TreeLayout.LEVEL_SPACING,
                    placed.centerY(), 1e-9, "Nivel vertical de " + expected[0]);
        }

        assertEquals(expectedEdges.size(), layout.edges().size(), "Una conexión por relación padre-hijo");
        Set<String> drawn = new HashSet<>();
        layout.edges().forEach(edge -> drawn.add(edge.parentCode() + ">" + edge.childCode() + ":" + edge.side()));
        for (int[] edge : expectedEdges) {
            TreeLayout.Side side = edge[2] == 0 ? TreeLayout.Side.LEFT : TreeLayout.Side.RIGHT;
            assertTrue(drawn.contains(edge[0] + ">" + edge[1] + ":" + side), "Falta la conexión " + edge[0] + "→" + edge[1]);
            TreeLayout.PlacedNode parent = layout.node(edge[0]).orElseThrow();
            TreeLayout.PlacedNode child = layout.node(edge[1]).orElseThrow();
            if (side == TreeLayout.Side.LEFT) {
                assertTrue(child.maxX() < parent.minX(), "Hijo izquierdo a la izquierda del padre");
            } else {
                assertTrue(child.minX() > parent.maxX(), "Hijo derecho a la derecha del padre");
            }
            assertTrue(child.centerY() > parent.centerY(), "Hijo por debajo del padre");
        }
        for (TreeLayout.Edge edge : layout.edges()) {
            TreeLayout.PlacedNode parent = layout.node(edge.parentCode()).orElseThrow();
            TreeLayout.PlacedNode child = layout.node(edge.childCode()).orElseThrow();
            assertEquals(parent.centerX(), edge.x1(), 1e-9);
            assertEquals(parent.centerY(), edge.y1(), 1e-9);
            assertEquals(child.centerX(), edge.x2(), 1e-9);
            assertEquals(child.centerY(), edge.y2(), 1e-9);
        }

        // Sin superposiciones: los intervalos horizontales ordenados no se tocan (separación ≥ gap).
        List<TreeLayout.PlacedNode> byX = new ArrayList<>(layout.nodes());
        byX.sort(Comparator.comparingDouble(TreeLayout.PlacedNode::centerX));
        for (int i = 1; i < byX.size(); i++) {
            assertTrue(byX.get(i).minX() - byX.get(i - 1).maxX() >= layout.gap() - 1e-9,
                    "Superposición entre " + byX.get(i - 1).code() + " y " + byX.get(i).code());
        }
        // El orden horizontal es el inorden real (códigos ascendentes de izquierda a derecha).
        List<Integer> leftToRight = byX.stream().map(TreeLayout.PlacedNode::code).toList();
        assertEquals(tree.inOrder().stream().map(Product::codigo).toList(), leftToRight);
        // Todos los nodos quedan dentro del lienzo.
        for (TreeLayout.PlacedNode node : layout.nodes()) {
            assertTrue(node.minX() >= TreeLayout.MARGIN - 1e-9 && node.maxX() <= layout.width() - TreeLayout.MARGIN + 1e-9);
            assertTrue(node.centerY() + TreeLayout.NODE_HEIGHT / 2 <= layout.height() - TreeLayout.MARGIN + 1e-9);
        }
    }

    @Test
    void emptyTreeHasNoNodesOrEdges() {
        TreeLayout layout = TreeLayout.of(null);
        assertTrue(layout.isEmpty());
        assertTrue(layout.edges().isEmpty());
        assertTrue(layout.root().isEmpty());
        assertEquals(2 * TreeLayout.MARGIN, layout.width());
    }

    @Test
    void singleNodeIsTheRootAtDepthZero() {
        AvlTree tree = tree(42);
        TreeLayout layout = layout(tree);
        TreeLayout.PlacedNode root = layout.root().orElseThrow();
        assertEquals(42, root.code());
        assertEquals(1, root.height());
        assertEquals(0, root.balanceFactor());
        assertEquals(0, root.depth());
        assertTrue(layout.edges().isEmpty());
        assertFaithful(tree, layout);
    }

    @Test
    void multiLevelTreeMatchesSnapshot() {
        AvlTree tree = tree(50, 30, 70, 20, 40, 60, 80, 10, 25, 35, 45, 5);
        TreeLayout layout = layout(tree);
        assertEquals(tree.rootSnapshot().orElseThrow().codigo(), layout.root().orElseThrow().code());
        assertTrue(layout.nodes().stream().anyMatch(node -> node.balanceFactor() != 0),
                "El escenario incluye factores ±1");
        assertFaithful(tree, layout);
    }

    @Test
    void rotationChangesTheRootAndTheDrawing() {
        AvlTree tree = tree(30, 20);
        assertEquals(30, layout(tree).root().orElseThrow().code());
        tree.insert(new Product(10, "P10", "Pruebas", BigDecimal.ONE, 1)); // LL → raíz 20
        TreeLayout after = layout(tree);
        assertEquals(20, after.root().orElseThrow().code());
        assertEquals(1L, tree.rotationCount());
        assertEquals(TreeLayout.Side.LEFT, after.node(10).orElseThrow().side());
        assertEquals(TreeLayout.Side.RIGHT, after.node(30).orElseThrow().side());
        assertFaithful(tree, after);
    }

    @Test
    void deletionIsReflectedInANewLayout() {
        AvlTree tree = tree(50, 30, 70, 20, 40, 60, 80);
        tree.remove(50); // raíz con dos hijos → sucesor 60
        TreeLayout layout = layout(tree);
        assertTrue(layout.node(50).isEmpty());
        assertEquals(60, layout.root().orElseThrow().code());
        assertFaithful(tree, layout);
    }

    @Test
    void layoutIsDeterministic() {
        AvlTree tree = tree(8, 3, 10, 1, 6, 14, 4, 7, 13);
        assertEquals(layout(tree).nodes(), layout(tree).nodes());
        assertEquals(layout(tree).edges(), layout(tree).edges());
    }

    @Test
    void longCodesGetWiderNodesWithoutOverlap() {
        AvlTree tree = tree(Integer.MAX_VALUE, 1, 1_000_000_000, 7, 999_999);
        TreeLayout layout = layout(tree);
        assertTrue(layout.node(Integer.MAX_VALUE).orElseThrow().width() > TreeLayout.MIN_NODE_WIDTH);
        assertEquals(TreeLayout.MIN_NODE_WIDTH, layout.node(7).orElseThrow().width());
        assertFaithful(tree, layout);
    }

    @Test
    void oneThousandNodesAreLaidOutWithoutOverlapQuickly() {
        AvlTree tree = new AvlTree();
        for (int code = 1; code <= 1_000; code++) {
            tree.insert(new Product(code, "P" + code, "Pruebas", BigDecimal.ONE, 1));
        }
        long start = System.nanoTime();
        TreeLayout layout = layout(tree);
        long millis = (System.nanoTime() - start) / 1_000_000;
        assertEquals(1_000, layout.nodes().size());
        assertEquals(999, layout.edges().size());
        assertEquals(tree.height() - 1, layout.nodes().stream().mapToInt(TreeLayout.PlacedNode::depth).max().orElseThrow());
        assertEquals(TreeLayout.COMPACT_GAP, layout.gap());
        assertTrue(millis < 500, "Distribución de 1.000 nodos en " + millis + " ms");
        assertFaithful(tree, layout);
    }

    @Test
    void randomTreesAreAlwaysFaithful() {
        Random random = new Random(20261127L);
        for (int round = 0; round < 20; round++) {
            AvlTree tree = new AvlTree();
            for (int i = 0; i < 200; i++) {
                int code = 1 + random.nextInt(500);
                if (random.nextInt(4) == 0) {
                    tree.remove(code);
                } else {
                    tree.insert(new Product(code, "P", "C", BigDecimal.ONE, 0));
                }
            }
            assertFaithful(tree, layout(tree));
        }
    }
}
