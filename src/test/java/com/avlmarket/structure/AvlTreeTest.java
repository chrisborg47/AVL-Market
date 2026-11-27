package com.avlmarket.structure;

import com.avlmarket.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvlTreeTest {

    private static Product product(int code) {
        return new Product(code, "Producto " + code, "Pruebas", new BigDecimal("10.00"), code % 7);
    }

    private static List<Integer> codes(List<Product> products) {
        return products.stream().map(Product::codigo).toList();
    }

    private static void assertValid(AvlTree tree) {
        AvlVerificationResult result = tree.verifyIntegrity();
        assertTrue(result.valid(), () -> "Violaciones: " + result.violations());
        assertTrue(result.ordered());
        assertTrue(result.unique());
        assertTrue(result.heightsCorrect());
        assertTrue(result.balancesValid());
        assertTrue(result.countConsistent());
    }

    // CP-12, CP-13, CP-14 y CP-15: cada escenario inicia con un árbol independiente y vacío.
    @Test
    void llRotationProducesAcademicStructure() {
        assertAcademicRotation(List.of(30, 20, 10), 1);
    }

    @Test
    void rrRotationProducesAcademicStructure() {
        assertAcademicRotation(List.of(10, 20, 30), 1);
    }

    @Test
    void lrRotationProducesAcademicStructure() {
        assertAcademicRotation(List.of(30, 10, 20), 2);
    }

    @Test
    void rlRotationProducesAcademicStructure() {
        assertAcademicRotation(List.of(10, 30, 20), 2);
    }

    @Test
    void emptyTreeExposesSafeEmptyResults() {
        AvlTree tree = new AvlTree();
        assertEquals(0, tree.nodeCount());
        assertEquals(0, tree.height());
        assertTrue(tree.inOrder().isEmpty());
        assertTrue(tree.preOrder().isEmpty());
        assertTrue(tree.postOrder().isEmpty());
        assertTrue(tree.rootSnapshot().isEmpty());
        assertTrue(tree.findByCode(1).isEmpty());
        assertValid(tree);
    }

    // CP-01, CP-02 y CP-03.
    @Test
    void insertionSearchAndDuplicateLeaveTreeConsistent() {
        AvlTree tree = new AvlTree();
        Product original = product(20);
        assertTrue(tree.insert(original));
        long rotationsBeforeDuplicate = tree.rotationCount();
        assertFalse(tree.insert(new Product(20, "Otro", "Otra", BigDecimal.ONE, 99)));
        assertEquals(original, tree.findByCode(20).orElseThrow());
        assertTrue(tree.findByCode(99).isEmpty());
        assertEquals(1, tree.nodeCount());
        assertEquals(rotationsBeforeDuplicate, tree.rotationCount());
        assertValid(tree);
    }

    // CP-04: la modificación comercial no reestructura el AVL.
    @Test
    void commercialUpdatePreservesStructuralState() {
        AvlTree tree = populated(20, 10, 30);
        AvlNodeSnapshot before = tree.rootSnapshot().orElseThrow();
        long rotationsBefore = tree.rotationCount();
        assertTrue(tree.updateCommercial(10, "Leche", "Lácteos", new BigDecimal("1250.50"), 0));
        Product updated = tree.findByCode(10).orElseThrow();
        assertEquals(10, updated.codigo());
        assertEquals("Leche", updated.nombre());
        assertTrue(updated.isAgotado());
        assertEquals(before, tree.rootSnapshot().orElseThrow());
        assertEquals(3, tree.nodeCount());
        assertEquals(rotationsBefore, tree.rotationCount());
        assertFalse(tree.updateCommercial(999, "Nada", "Nada", BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, "", "Lácteos", BigDecimal.ONE, 1));
        assertEquals(updated, tree.findByCode(10).orElseThrow());
        assertEquals(before, tree.rootSnapshot().orElseThrow());
    }

    @Test
    void removesLeafSingleChildRootAndLastNode() {
        AvlTree leafTree = populated(20, 10, 30);
        assertTrue(leafTree.remove(10)); // CP-07
        assertIterableEquals(List.of(20, 30), codes(leafTree.inOrder()));
        assertValid(leafTree);

        AvlTree oneChildTree = populated(20, 10, 30, 25);
        assertTrue(oneChildTree.remove(30)); // CP-08
        assertIterableEquals(List.of(10, 20, 25), codes(oneChildTree.inOrder()));
        assertValid(oneChildTree);

        AvlTree rootTree = populated(20, 10, 30);
        assertTrue(rootTree.remove(20));
        assertIterableEquals(List.of(10, 30), codes(rootTree.inOrder()));
        assertValid(rootTree);

        AvlTree lastTree = populated(7);
        assertTrue(lastTree.remove(7));
        assertEquals(0, lastTree.nodeCount());
        assertEquals(0, lastTree.height());
        assertValid(lastTree);
    }

    // CP-09: el sucesor completo sustituye el registro eliminado.
    @Test
    void removeTwoChildrenUsesSuccessorProductAndDecrementsOnce() {
        AvlTree tree = new AvlTree();
        tree.insert(new Product(20, "Raíz", "A", new BigDecimal("10.00"), 1));
        tree.insert(new Product(10, "Izquierdo", "A", new BigDecimal("20.00"), 2));
        tree.insert(new Product(30, "Sucesor", "B", new BigDecimal("30.50"), 3));
        tree.insert(product(25));
        assertTrue(tree.remove(20));
        Product successor = tree.findByCode(25).orElseThrow();
        assertEquals("Producto 25", successor.nombre());
        assertEquals(3, tree.nodeCount());
        assertTrue(tree.findByCode(20).isEmpty());
        assertValid(tree);
    }

    // CP-11: una operación rechazada preserva contador, estructura y rotaciones.
    @Test
    void nonexistentRemovalDoesNotChangeTree() {
        AvlTree tree = populated(20, 10, 30);
        AvlNodeSnapshot before = tree.rootSnapshot().orElseThrow();
        long rotations = tree.rotationCount();
        assertFalse(tree.remove(999));
        assertEquals(before, tree.rootSnapshot().orElseThrow());
        assertEquals(3, tree.nodeCount());
        assertEquals(rotations, tree.rotationCount());
        assertValid(tree);
    }

    // CP-22: hijo pesado con FB 0 después de eliminar 40.
    @Test
    void deletionRebalancesWhenHeavyChildHasZeroFactor() {
        AvlTree tree = populated(30, 20, 40, 10, 25);
        long rotationsBefore = tree.rotationCount();
        assertTrue(tree.remove(40));
        assertEquals(20, tree.rootSnapshot().orElseThrow().codigo());
        assertIterableEquals(List.of(10, 20, 25, 30), codes(tree.inOrder()));
        assertEquals(3, tree.height());
        assertEquals(4, tree.nodeCount());
        assertEquals(rotationsBefore + 1, tree.rotationCount());
        assertValid(tree);
    }

    // CP-16 y CP-17: recorridos y verificación global.
    @Test
    void traversalsAndSnapshotAreReadOnly() {
        AvlTree tree = populated(20, 10, 30);
        assertIterableEquals(List.of(10, 20, 30), codes(tree.inOrder()));
        assertIterableEquals(List.of(20, 10, 30), codes(tree.preOrder()));
        assertIterableEquals(List.of(10, 30, 20), codes(tree.postOrder()));
        assertThrowsUnsupported(() -> tree.inOrder().add(product(40)));
        AvlNodeSnapshot root = tree.rootSnapshot().orElseThrow();
        assertEquals(20, root.codigo());
        assertEquals(2, root.altura());
        assertEquals(0, root.factorBalance());
        assertEquals(10, root.izquierdo().codigo());
        assertEquals(30, root.derecho().codigo());
        assertValid(tree);
    }

    @Test
    void supportsIntegerMaximumValueAndIndependentTrees() {
        AvlTree first = populated(Integer.MAX_VALUE, 1);
        AvlTree second = populated(2);
        assertTrue(first.findByCode(Integer.MAX_VALUE).isPresent());
        assertEquals(2, first.nodeCount());
        assertEquals(1, second.nodeCount());
        assertValid(first);
        assertValid(second);
    }

    // CP-20: se verifica integridad, conteo y orden después de cada inserción consecutiva.
    @Test
    void loadsOneThousandConsecutiveCodesWithValidAvlProperties() {
        AvlTree tree = new AvlTree();
        for (int code = 1; code <= 1_000; code++) {
            assertTrue(tree.insert(product(code)));
            assertEquals(code, tree.nodeCount());
            assertValid(tree);
            assertIterableEquals(IntStream.rangeClosed(1, code).boxed().toList(), codes(tree.inOrder()));
        }
        assertIterableEquals(IntStream.rangeClosed(1, 1_000).boxed().toList(), codes(tree.inOrder()));
        for (int code = 1; code <= 1_000; code++) {
            assertTrue(tree.findByCode(code).isPresent());
        }
        assertEquals(10, tree.height());
        assertValid(tree);
    }

    private static AvlTree populated(int... codes) {
        AvlTree tree = new AvlTree();
        for (int code : codes) {
            assertTrue(tree.insert(product(code)));
        }
        return tree;
    }

    private static void assertAcademicRotation(List<Integer> sequence, long expectedRotations) {
        AvlTree tree = new AvlTree();
        for (int code : sequence) {
            assertTrue(tree.insert(product(code)));
            assertValid(tree);
        }
        AvlNodeSnapshot root = tree.rootSnapshot().orElseThrow();
        assertEquals(20, root.codigo());
        assertEquals(10, root.izquierdo().codigo());
        assertEquals(30, root.derecho().codigo());
        assertEquals(2, tree.height());
        assertEquals(3, tree.nodeCount());
        assertEquals(0, root.factorBalance());
        assertEquals(0, root.izquierdo().factorBalance());
        assertEquals(0, root.derecho().factorBalance());
        assertEquals(expectedRotations, tree.rotationCount());
        assertIterableEquals(List.of(10, 20, 30), codes(tree.inOrder()));
        assertIterableEquals(List.of(20, 10, 30), codes(tree.preOrder()));
        assertIterableEquals(List.of(10, 30, 20), codes(tree.postOrder()));
    }

    private static void assertThrowsUnsupported(Runnable operation) {
        assertThrows(UnsupportedOperationException.class, operation::run);
    }
}
