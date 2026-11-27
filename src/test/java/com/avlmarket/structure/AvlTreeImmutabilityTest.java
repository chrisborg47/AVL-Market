package com.avlmarket.structure;

import com.avlmarket.model.Product;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static com.avlmarket.structure.AvlTestSupport.assertFullyValid;
import static com.avlmarket.structure.AvlTestSupport.codes;
import static com.avlmarket.structure.AvlTestSupport.populated;
import static com.avlmarket.structure.AvlTestSupport.product;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Encapsulación e inmutabilidad de los contratos públicos del AVL (RNF-04, RN-03, RN-14). */
class AvlTreeImmutabilityTest {

    @Test
    void previousSnapshotsSurviveInsertionsAndDeletions() {
        AvlTree tree = populated(20, 10, 30);
        AvlNodeSnapshot beforeInsert = tree.rootSnapshot().orElseThrow();
        AvlNodeSnapshot copy = new AvlNodeSnapshot(20, 2, 0,
                new AvlNodeSnapshot(10, 1, 0, null, null),
                new AvlNodeSnapshot(30, 1, 0, null, null));
        assertEquals(copy, beforeInsert);

        tree.insert(product(40));
        tree.insert(product(50)); // provoca rotación RR en el subárbol derecho
        AvlNodeSnapshot afterInsert = tree.rootSnapshot().orElseThrow();
        assertEquals(copy, beforeInsert, "Un snapshot previo no debe reflejar inserciones");
        assertNotEquals(beforeInsert, afterInsert);

        tree.remove(20);
        tree.remove(10);
        assertEquals(copy, beforeInsert, "Un snapshot previo no debe reflejar eliminaciones");
        assertNotEquals(afterInsert, tree.rootSnapshot().orElseThrow());
        assertEquals(40, afterInsert.derecho().codigo(), "El segundo snapshot tampoco cambia");
    }

    @Test
    void traversalListsAreUnmodifiableAndDetachedFromTree() {
        AvlTree tree = populated(20, 10, 30);
        List<Product> inOrder = tree.inOrder();
        List<Product> preOrder = tree.preOrder();
        List<Product> postOrder = tree.postOrder();
        for (List<Product> list : List.of(inOrder, preOrder, postOrder)) {
            assertThrows(UnsupportedOperationException.class, () -> list.add(product(99)));
            assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
            assertThrows(UnsupportedOperationException.class, () -> list.set(0, product(99)));
            assertThrows(UnsupportedOperationException.class, list::clear);
        }
        tree.insert(product(5));
        tree.remove(30);
        tree.updateCommercial(10, "Cambiado", "Otra", BigDecimal.ONE, 1);
        assertEquals(List.of(10, 20, 30), codes(inOrder), "La lista obtenida antes no debe cambiar");
        assertEquals("Producto 10", inOrder.get(0).nombre());
        assertEquals(List.of(5, 10, 20), codes(tree.inOrder()));
        assertEquals(3, tree.nodeCount());
        assertFullyValid(tree);
    }

    @Test
    void productCodeIsImmutable() {
        assertTrue(Product.class.isRecord());
        assertTrue(Arrays.stream(Product.class.getDeclaredFields())
                .filter(field -> !Modifier.isStatic(field.getModifiers()))
                .allMatch(field -> Modifier.isFinal(field.getModifiers())));
        assertTrue(Arrays.stream(Product.class.getMethods())
                .noneMatch(method -> method.getName().startsWith("set")), "Product no debe tener setters");
        assertEquals(List.of("codigo", "nombre", "categoria", "precio", "cantidad"),
                Arrays.stream(Product.class.getRecordComponents()).map(RecordComponent::getName).toList());

        AvlTree tree = populated(10);
        Product original = tree.findByCode(10).orElseThrow();
        assertTrue(tree.updateCommercial(10, "Nuevo", "Nueva", new BigDecimal("2.50"), 3));
        assertEquals(10, tree.findByCode(10).orElseThrow().codigo());
        assertEquals("Producto 10", original.nombre(), "La instancia previa no se modifica");
    }

    @Test
    void internalNodeTypeIsNotPublic() {
        assertFalse(Modifier.isPublic(AvlNode.class.getModifiers()));
        assertTrue(Arrays.stream(AvlTree.class.getMethods())
                .noneMatch(method -> method.getReturnType() == AvlNode.class
                        || Arrays.asList(method.getParameterTypes()).contains(AvlNode.class)),
                "Ningún método público debe exponer AvlNode");
    }

    @Test
    void treeInstancesAreIndependent() {
        AvlTree first = populated(30, 20, 10); // 1 rotación
        AvlTree second = new AvlTree();
        assertEquals(0L, second.rotationCount());
        assertEquals(0, second.nodeCount());

        second.insert(product(10));
        second.insert(product(20));
        second.insert(product(30)); // 1 rotación propia
        second.remove(20);
        second.updateCommercial(10, "Solo segundo", "X", BigDecimal.TEN, 0);

        assertEquals(3, first.nodeCount());
        assertEquals(1L, first.rotationCount());
        assertEquals(List.of(10, 20, 30), codes(first.inOrder()));
        assertEquals("Producto 10", first.findByCode(10).orElseThrow().nombre());
        assertEquals(2, second.nodeCount());
        assertEquals(1L, second.rotationCount());
        assertFullyValid(first);
        assertFullyValid(second);
    }

    @Test
    void invalidCommercialUpdatesLeaveNoPartialChanges() {
        AvlTree tree = populated(20, 10, 30);
        Product original = tree.findByCode(10).orElseThrow();
        AvlNodeSnapshot structure = tree.rootSnapshot().orElseThrow();
        long rotations = tree.rotationCount();

        // Cada intento combina campos válidos con uno inválido: nada debe aplicarse.
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, "Válido", "Válida", new BigDecimal("1.001"), 5));
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, "Válido", "Válida", BigDecimal.ZERO, 5));
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, "Válido", "Válida", null, 5));
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, "Válido", "Válida", BigDecimal.ONE, -1));
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, "Válido", "   ", BigDecimal.ONE, 5));
        assertThrows(IllegalArgumentException.class,
                () -> tree.updateCommercial(10, null, "Válida", BigDecimal.ONE, 5));
        assertFalse(tree.updateCommercial(99, "Válido", "Válida", BigDecimal.ONE, 5));

        assertEquals(original, tree.findByCode(10).orElseThrow());
        assertEquals(structure, tree.rootSnapshot().orElseThrow());
        assertEquals(rotations, tree.rotationCount());
        assertEquals(3, tree.nodeCount());
        assertFullyValid(tree);
    }
}
