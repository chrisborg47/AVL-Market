package com.avlmarket.structure;

import com.avlmarket.model.Product;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static com.avlmarket.structure.AvlTestSupport.assertFullyValid;
import static com.avlmarket.structure.AvlTestSupport.codes;
import static com.avlmarket.structure.AvlTestSupport.product;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CP-20 / RNF-06 / CA-14: carga de 1.000 códigos consecutivos en ambos sentidos. */
class AvlTreeBulkLoadTest {

    private static final int TOTAL = 1_000;
    private static final List<Integer> ASCENDING = IntStream.rangeClosed(1, TOTAL).boxed().toList();

    @Test
    void ascendingLoadKeepsOrderAndBalanceAfterEveryInsertion() {
        AvlTree tree = new AvlTree();
        for (int code = 1; code <= TOTAL; code++) {
            assertTrue(tree.insert(product(code)));
            assertEquals(code, tree.nodeCount());
            assertFullyValid(tree);
        }
        assertFinalLoadState(tree);
    }

    @Test
    void descendingLoadKeepsOrderAndBalanceAfterEveryInsertion() {
        AvlTree tree = new AvlTree();
        for (int code = TOTAL; code >= 1; code--) {
            assertTrue(tree.insert(product(code)));
            assertEquals(TOTAL - code + 1, tree.nodeCount());
            assertFullyValid(tree);
        }
        assertFinalLoadState(tree);
    }

    private static void assertFinalLoadState(AvlTree tree) {
        assertEquals(TOTAL, tree.nodeCount());
        assertEquals(10, tree.height());
        assertEquals(990L, tree.rotationCount());
        assertEquals(ASCENDING, codes(tree.inOrder()));
        for (int code = 1; code <= TOTAL; code++) {
            Product found = tree.findByCode(code).orElseThrow();
            assertEquals(product(code), found, "Datos comerciales alterados en " + code);
        }
        assertTrue(tree.findByCode(0).isEmpty());
        assertTrue(tree.findByCode(TOTAL + 1).isEmpty());
        long rotations = tree.rotationCount();
        assertFalse(tree.insert(product(500)), "Duplicado aceptado tras la carga");
        assertEquals(rotations, tree.rotationCount());
        assertEquals(TOTAL, tree.nodeCount());
        assertFullyValid(tree);
    }
}
