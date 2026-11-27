package com.avlmarket.structure;

import com.avlmarket.model.Product;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Utilidades exclusivas de pruebas (M06.3).
 *
 * <p>Incluye un verificador estructural independiente de {@link AvlTree#verifyIntegrity()}: trabaja
 * solo sobre el snapshot público y recalcula alturas, factores y orden por su cuenta. También ofrece
 * corrupción controlada del árbol mediante reflexión, sin añadir métodos ni setters a producción.</p>
 */
final class AvlTestSupport {

    private AvlTestSupport() {
    }

    static Product product(int code) {
        return new Product(code, "Producto " + code, "Pruebas", new BigDecimal("10.00"), code % 7);
    }

    static AvlTree populated(int... codes) {
        AvlTree tree = new AvlTree();
        for (int code : codes) {
            assertTrue(tree.insert(product(code)), "Inserción inesperadamente rechazada: " + code);
        }
        return tree;
    }

    static List<Integer> codes(List<Product> products) {
        return products.stream().map(Product::codigo).toList();
    }

    /** Verificación con el método de producción: todas las banderas deben ser verdaderas. */
    static void assertProductionVerifierValid(AvlTree tree) {
        AvlVerificationResult result = tree.verifyIntegrity();
        assertTrue(result.valid(), () -> "Violaciones: " + result.violations());
        assertTrue(result.ordered() && result.unique() && result.heightsCorrect()
                && result.balancesValid() && result.countConsistent());
        assertTrue(result.violations().isEmpty());
        assertEquals(tree.nodeCount(), result.calculatedNodeCount());
        assertEquals(tree.height(), result.calculatedHeight());
    }

    /**
     * Verificación independiente: recorre el snapshot, recalcula cada altura y factor, comprueba
     * |FB| ≤ 1, orden estrictamente ascendente del inorden y conteo. No usa verifyIntegrity().
     */
    static void assertIndependentlyValid(AvlTree tree) {
        AvlNodeSnapshot root = tree.rootSnapshot().orElse(null);
        List<Integer> inOrderCodes = new ArrayList<>();
        int height = checkSnapshot(root, inOrderCodes);
        assertEquals(height, tree.height(), "Altura pública distinta de la recalculada");
        assertEquals(inOrderCodes.size(), tree.nodeCount(), "Conteo distinto del número de nodos");
        for (int i = 1; i < inOrderCodes.size(); i++) {
            assertTrue(inOrderCodes.get(i - 1) < inOrderCodes.get(i),
                    "Orden no estrictamente ascendente en la posición " + i);
        }
        assertEquals(inOrderCodes, codes(tree.inOrder()), "inOrder() no coincide con el snapshot");
    }

    /** Ambas verificaciones (producción + independiente). */
    static void assertFullyValid(AvlTree tree) {
        assertProductionVerifierValid(tree);
        assertIndependentlyValid(tree);
    }

    private static int checkSnapshot(AvlNodeSnapshot node, List<Integer> inOrderCodes) {
        if (node == null) {
            return 0;
        }
        int left = checkSnapshot(node.izquierdo(), inOrderCodes);
        inOrderCodes.add(node.codigo());
        int right = checkSnapshot(node.derecho(), inOrderCodes);
        int height = 1 + Math.max(left, right);
        int balance = left - right;
        assertEquals(height, node.altura(), "Altura almacenada incorrecta en " + node.codigo());
        assertEquals(balance, node.factorBalance(), "Factor reportado incorrecto en " + node.codigo());
        assertTrue(balance >= -1 && balance <= 1, "Desbalance en " + node.codigo() + ": " + balance);
        return height;
    }

    // ---------------------------------------------------------------------------------------------
    // Corrupción controlada (solo pruebas negativas de verifyIntegrity).
    // ---------------------------------------------------------------------------------------------

    static AvlNode rootOf(AvlTree tree) {
        return (AvlNode) read(tree, "root");
    }

    static void setRoot(AvlTree tree, AvlNode root) {
        write(tree, "root", root);
    }

    static void setStoredCount(AvlTree tree, int count) {
        write(tree, "nodeCount", count);
    }

    /** Nodo construido a mano con altura explícita (puede ser deliberadamente incorrecta). */
    static AvlNode node(int code, int height, AvlNode left, AvlNode right) {
        AvlNode node = new AvlNode(product(code));
        node.setLeft(left);
        node.setRight(right);
        node.setHeight(height);
        return node;
    }

    private static Object read(AvlTree tree, String fieldName) {
        try {
            Field field = AvlTree.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(tree);
        } catch (ReflectiveOperationException exception) {
            return fail("No se pudo leer el campo " + fieldName, exception);
        }
    }

    private static void write(AvlTree tree, String fieldName, Object value) {
        try {
            Field field = AvlTree.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(tree, value);
        } catch (ReflectiveOperationException exception) {
            fail("No se pudo escribir el campo " + fieldName, exception);
        }
    }
}
