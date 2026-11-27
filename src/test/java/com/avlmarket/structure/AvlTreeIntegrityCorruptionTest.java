package com.avlmarket.structure;

import org.junit.jupiter.api.Test;

import static com.avlmarket.structure.AvlTestSupport.node;
import static com.avlmarket.structure.AvlTestSupport.populated;
import static com.avlmarket.structure.AvlTestSupport.product;
import static com.avlmarket.structure.AvlTestSupport.rootOf;
import static com.avlmarket.structure.AvlTestSupport.setRoot;
import static com.avlmarket.structure.AvlTestSupport.setStoredCount;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CP-17 / CA-09: cobertura negativa de {@link AvlTree#verifyIntegrity()}.
 *
 * <p>Los árboles se corrompen de forma controlada solo desde esta prueba: los setters de
 * {@code AvlNode} son de paquete y los campos privados de {@code AvlTree} se escriben con reflexión.
 * Producción no recibió métodos nuevos.</p>
 */
class AvlTreeIntegrityCorruptionTest {

    @Test
    void detectsGlobalOrderViolationDeepInTheTree() {
        // 25 está a la izquierda de 20 bajo el nodo 10: localmente 10 < 25, pero viola el límite 20.
        AvlNode left = node(10, 2, null, node(25, 1, null, null));
        AvlNode root = node(20, 3, left, node(30, 1, null, null));
        AvlTree tree = treeWith(root, 4);

        AvlVerificationResult result = tree.verifyIntegrity();

        assertFalse(result.valid());
        assertFalse(result.ordered());
        assertTrue(result.unique());
        assertTrue(result.heightsCorrect());
        assertTrue(result.balancesValid());
        assertTrue(result.countConsistent());
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("Orden") && v.contains("25")));
    }

    @Test
    void detectsIncorrectStoredHeight() {
        AvlTree tree = populated(20, 10, 30);
        rootOf(tree).left().setHeight(3); // la hoja 10 debería tener altura 1

        AvlVerificationResult result = tree.verifyIntegrity();

        assertFalse(result.valid());
        assertFalse(result.heightsCorrect());
        assertTrue(result.ordered());
        assertTrue(result.unique());
        assertTrue(result.balancesValid(), "El balance se evalúa con alturas recalculadas");
        assertEquals(2, result.calculatedHeight());
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("Altura") && v.contains("10")));
        assertEquals(3, rootOf(tree).left().height(), "La verificación no debe reparar el árbol");
    }

    @Test
    void detectsInvalidBalanceFactorEvenWithCorrectStoredHeights() {
        // Cadena 10 -> 20 -> 30 con alturas almacenadas correctas, pero FB(10) = -2.
        AvlNode chain = node(10, 3, null, node(20, 2, null, node(30, 1, null, null)));
        AvlTree tree = treeWith(chain, 3);

        AvlVerificationResult result = tree.verifyIntegrity();

        assertFalse(result.valid());
        assertFalse(result.balancesValid());
        assertTrue(result.heightsCorrect());
        assertTrue(result.ordered());
        assertTrue(result.countConsistent());
        assertEquals(3, result.calculatedHeight());
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("balance") && v.contains("10")));
    }

    @Test
    void detectsDuplicateKeys() {
        AvlTree tree = populated(20, 10, 30);
        rootOf(tree).right().setProduct(product(20)); // dos nodos con el código 20

        AvlVerificationResult result = tree.verifyIntegrity();

        assertFalse(result.valid());
        assertFalse(result.unique());
        assertFalse(result.ordered(), "Un duplicado también viola el orden estricto");
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("duplicado") && v.contains("20")));
    }

    @Test
    void detectsStoredCountInconsistency() {
        AvlTree tree = populated(20, 10, 30);
        setStoredCount(tree, 5);

        AvlVerificationResult result = tree.verifyIntegrity();

        assertFalse(result.valid());
        assertFalse(result.countConsistent());
        assertTrue(result.ordered() && result.unique() && result.heightsCorrect() && result.balancesValid());
        assertEquals(3, result.calculatedNodeCount());
        assertEquals(5, tree.nodeCount(), "La verificación no debe corregir el contador");
    }

    @Test
    void reportsEveryViolationKindAtOnceWithoutRepairing() {
        AvlTree tree = populated(20, 10, 30);
        AvlNode root = rootOf(tree);
        root.right().setProduct(product(5));   // orden inválido: 5 a la derecha de 20
        root.left().setProduct(product(5));    // clave 5 duplicada
        root.setHeight(7);                     // altura incorrecta
        root.right().setRight(node(40, 2, null, node(50, 1, null, null))); // desbalance en el hijo derecho
        setStoredCount(tree, 1);

        AvlVerificationResult first = tree.verifyIntegrity();
        AvlVerificationResult second = tree.verifyIntegrity();

        assertFalse(first.valid());
        assertFalse(first.ordered());
        assertFalse(first.unique());
        assertFalse(first.heightsCorrect());
        assertFalse(first.balancesValid());
        assertFalse(first.countConsistent());
        assertEquals(first, second, "La consulta es de solo lectura e idempotente");
        assertEquals(7, rootOf(tree).height());
        assertEquals(1, tree.nodeCount());
    }

    @Test
    void validTreeReportsNoViolations() {
        AvlTree tree = populated(50, 30, 70, 20, 40, 60, 80);
        AvlVerificationResult result = tree.verifyIntegrity();
        assertTrue(result.valid());
        assertTrue(result.violations().isEmpty());
        assertEquals(7, result.calculatedNodeCount());
        assertEquals(3, result.calculatedHeight());
    }

    private static AvlTree treeWith(AvlNode root, int storedCount) {
        AvlTree tree = new AvlTree();
        setRoot(tree, root);
        setStoredCount(tree, storedCount);
        return tree;
    }
}
