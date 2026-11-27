package com.avlmarket.structure;

import com.avlmarket.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.avlmarket.structure.AvlTestSupport.assertFullyValid;
import static com.avlmarket.structure.AvlTestSupport.codes;
import static com.avlmarket.structure.AvlTestSupport.populated;
import static com.avlmarket.structure.AvlTestSupport.product;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CP-07, CP-08, CP-09, CP-22: escenarios de eliminación adicionales de M06.3. */
class AvlTreeDeletionScenariosTest {

    /** Eliminar 40 deja a 30 con FB +2 e hijo izquierdo 20 con FB -1: caso LR (2 rotaciones). */
    @Test
    void deletionTriggersLeftRightRotation() {
        AvlTree tree = populated(30, 20, 40, 25);
        assertEquals(0L, tree.rotationCount());
        assertTrue(tree.remove(40));
        AvlNodeSnapshot root = tree.rootSnapshot().orElseThrow();
        assertEquals(25, root.codigo());
        assertEquals(20, root.izquierdo().codigo());
        assertEquals(30, root.derecho().codigo());
        assertEquals(2L, tree.rotationCount());
        assertEquals(2, tree.height());
        assertEquals(List.of(20, 25, 30), codes(tree.inOrder()));
        assertEquals(List.of(25, 20, 30), codes(tree.preOrder()));
        assertEquals(List.of(20, 30, 25), codes(tree.postOrder()));
        assertFullyValid(tree);
    }

    /** Eliminar 10 deja a 20 con FB -2 e hijo derecho 30 con FB +1: caso RL (2 rotaciones). */
    @Test
    void deletionTriggersRightLeftRotation() {
        AvlTree tree = populated(20, 10, 30, 25);
        assertEquals(0L, tree.rotationCount());
        assertTrue(tree.remove(10));
        AvlNodeSnapshot root = tree.rootSnapshot().orElseThrow();
        assertEquals(25, root.codigo());
        assertEquals(20, root.izquierdo().codigo());
        assertEquals(30, root.derecho().codigo());
        assertEquals(2L, tree.rotationCount());
        assertEquals(List.of(20, 25, 30), codes(tree.inOrder()));
        assertFullyValid(tree);
    }

    /**
     * Árbol de 12 nodos construido en orden por niveles (sin rotaciones). Eliminar 25 desbalancea 30
     * (rotación RR local) y la reducción de altura propaga un desbalance LL a la raíz 20.
     */
    @Test
    void deletionRebalancesAtMultipleLevels() {
        AvlTree tree = populated(20, 10, 30, 5, 15, 25, 35, 3, 7, 17, 40, 1);
        assertEquals(0L, tree.rotationCount());
        assertEquals(5, tree.height());
        assertFullyValid(tree);

        assertTrue(tree.remove(25));

        assertEquals(2L, tree.rotationCount(), "Se esperan dos rotaciones simples en niveles distintos");
        AvlNodeSnapshot root = tree.rootSnapshot().orElseThrow();
        assertEquals(10, root.codigo());
        assertEquals(5, root.izquierdo().codigo());
        assertEquals(20, root.derecho().codigo());
        assertEquals(35, root.derecho().derecho().codigo());
        assertEquals(30, root.derecho().derecho().izquierdo().codigo());
        assertEquals(4, tree.height());
        assertEquals(11, tree.nodeCount());
        assertEquals(List.of(1, 3, 5, 7, 10, 15, 17, 20, 30, 35, 40), codes(tree.inOrder()));
        assertEquals(List.of(10, 5, 3, 1, 7, 20, 15, 17, 35, 30, 40), codes(tree.preOrder()));
        assertFullyValid(tree);
    }

    /** Elimina todos los códigos de una carga de 1..200, alternando extremos y centro, hasta vaciar. */
    @Test
    void successiveDeletionsUntilEmptyKeepTreeValid() {
        AvlTree tree = new AvlTree();
        List<Integer> remaining = new ArrayList<>();
        for (int code = 1; code <= 200; code++) {
            tree.insert(product(code));
            remaining.add(code);
        }
        int step = 0;
        while (!remaining.isEmpty()) {
            int index = switch (step++ % 3) {
                case 0 -> 0;
                case 1 -> remaining.size() - 1;
                default -> remaining.size() / 2;
            };
            int code = remaining.remove(index);
            assertTrue(tree.remove(code));
            assertFalse(tree.remove(code), "Una segunda eliminación debe rechazarse");
            assertTrue(tree.findByCode(code).isEmpty());
            assertEquals(remaining.size(), tree.nodeCount());
            assertEquals(remaining, codes(tree.inOrder()));
            assertFullyValid(tree);
        }
        assertEquals(0, tree.height());
        assertTrue(tree.rootSnapshot().isEmpty());
        assertTrue(tree.rotationCount() > 0, "El contador de rotaciones es acumulativo");
        assertTrue(tree.insert(product(1)), "El árbol vaciado debe seguir siendo utilizable");
        assertFullyValid(tree);
    }

    /** El nodo interno recibe el registro completo del sucesor; ningún otro producto cambia. */
    @Test
    void successorReplacementPreservesAllCommercialData() {
        AvlTree tree = new AvlTree();
        List<Product> originals = List.of(
                new Product(50, "Arroz", "Abarrotes", new BigDecimal("1250.50"), 10),
                new Product(30, "Frijoles", "Abarrotes", new BigDecimal("980.00"), 0),
                new Product(70, "Leche", "Lácteos", new BigDecimal("845.25"), 24),
                new Product(20, "Azúcar", "Abarrotes", new BigDecimal("1100.00"), 3),
                new Product(40, "Café", "Bebidas", new BigDecimal("4200.90"), 9),
                new Product(60, "Queso", "Lácteos", new BigDecimal("3200.00"), 5),
                new Product(80, "Pan", "Panadería", new BigDecimal("1500.75"), 12),
                new Product(65, "Yogur", "Lácteos", new BigDecimal("650.10"), 7));
        originals.forEach(product -> assertTrue(tree.insert(product)));
        assertEquals(0L, tree.rotationCount());
        AvlNodeSnapshot before = tree.rootSnapshot().orElseThrow();
        assertEquals(50, before.codigo());
        assertTrue(before.izquierdo() != null && before.derecho() != null, "La raíz debe tener dos hijos");

        assertTrue(tree.remove(50)); // sucesor inorden: 60 (con hijo derecho 65)

        AvlNodeSnapshot after = tree.rootSnapshot().orElseThrow();
        assertEquals(60, after.codigo(), "La raíz debe contener ahora el registro del sucesor");
        assertEquals(new Product(60, "Queso", "Lácteos", new BigDecimal("3200.00"), 5),
                tree.findByCode(60).orElseThrow());
        assertTrue(tree.findByCode(50).isEmpty());
        assertEquals(7, tree.nodeCount());
        for (Product original : originals) {
            if (original.codigo() != 50) {
                assertEquals(original, tree.findByCode(original.codigo()).orElseThrow(),
                        "Registro alterado: " + original.codigo());
            }
        }
        assertEquals(List.of(20, 30, 40, 60, 65, 70, 80), codes(tree.inOrder()));
        assertFullyValid(tree);
    }
}
