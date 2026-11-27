package com.avlmarket.structure;

import com.avlmarket.model.Product;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;

import static com.avlmarket.structure.AvlTestSupport.assertFullyValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba diferencial reproducible: el AVL se compara operación por operación con un oráculo
 * {@link TreeMap}. El TreeMap existe solo en esta prueba (decisión aprobada en M06.3); nunca se usa
 * en producción.
 *
 * <p>Cada resultado de operación (booleano o producto buscado) se compara en todos los pasos. Las
 * propiedades estructurales O(n) (verificador de producción, verificador independiente sobre el
 * snapshot, inorden completo y datos comerciales) se comprueban cada {@value #CHECK_EVERY}
 * operaciones y al final, para mantener el tiempo de ejecución bajo.</p>
 */
class AvlTreeRandomizedOracleTest {

    private static final int OPERATIONS = 20_000;
    private static final int KEY_SPACE = 2_000;
    private static final int CHECK_EVERY = 50;
    private static final String[] CATEGORIES = {"Abarrotes", "Lácteos", "Carnes", "Frutas", "Limpieza"};

    @ParameterizedTest(name = "semilla {0}")
    @ValueSource(longs = {42L, 20261127L, 7L})
    void avlMatchesIndependentOracle(long seed) {
        Random random = new Random(seed);
        AvlTree tree = new AvlTree();
        TreeMap<Integer, Product> oracle = new TreeMap<>();
        int inserts = 0;
        int removals = 0;
        int updates = 0;
        int rejected = 0;

        for (int operation = 1; operation <= OPERATIONS; operation++) {
            int code = 1 + random.nextInt(KEY_SPACE);
            int kind = random.nextInt(100);
            long rotationsBefore = tree.rotationCount();
            String context = "semilla " + seed + ", operación " + operation + ", código " + code;

            if (kind < 40) {
                Product candidate = randomProduct(random, code);
                boolean expected = !oracle.containsKey(code);
                if (expected) {
                    oracle.put(code, candidate);
                    inserts++;
                } else {
                    rejected++;
                }
                assertEquals(expected, tree.insert(candidate), "insert: " + context);
                if (!expected) {
                    assertEquals(rotationsBefore, tree.rotationCount(), context);
                }
            } else if (kind < 75) {
                boolean expected = oracle.remove(code) != null;
                if (expected) {
                    removals++;
                } else {
                    rejected++;
                }
                assertEquals(expected, tree.remove(code), "remove: " + context);
                if (!expected) {
                    assertEquals(rotationsBefore, tree.rotationCount(), context);
                }
            } else if (kind < 90) {
                Product data = randomProduct(random, code);
                boolean expected = oracle.containsKey(code);
                if (expected) {
                    oracle.put(code, data);
                    updates++;
                } else {
                    rejected++;
                }
                assertEquals(expected, tree.updateCommercial(code, data.nombre(), data.categoria(),
                        data.precio(), data.cantidad()), "update: " + context);
                assertEquals(rotationsBefore, tree.rotationCount(), "update no rota: " + context);
            } else if (kind < 95) {
                Product before = oracle.get(code);
                if (before != null) {
                    assertThrows(IllegalArgumentException.class,
                            () -> tree.updateCommercial(code, "Inválido", "X", new BigDecimal("-1.00"), 1),
                            context);
                    rejected++;
                }
            } else {
                assertEquals(Optional.ofNullable(oracle.get(code)), tree.findByCode(code), "find: " + context);
                assertEquals(rotationsBefore, tree.rotationCount(), context);
            }

            assertEquals(oracle.size(), tree.nodeCount(), "conteo: " + context);
            assertEquals(Optional.ofNullable(oracle.get(code)), tree.findByCode(code), "estado: " + context);
            if (operation % CHECK_EVERY == 0) {
                assertMatchesOracle(tree, oracle);
            }
        }
        assertMatchesOracle(tree, oracle);
        for (int code = 1; code <= KEY_SPACE; code++) {
            assertEquals(Optional.ofNullable(oracle.get(code)), tree.findByCode(code));
        }
        assertTrue(inserts > 1_000 && removals > 1_000 && updates > 500 && rejected > 1_000,
                "La secuencia debe ejercitar todos los tipos de operación");
        // Cota teórica del AVL: h < 1.4405·log2(n + 2) − 0.3277.
        double bound = 1.4405 * (Math.log(tree.nodeCount() + 2) / Math.log(2)) - 0.3277;
        assertTrue(tree.height() < bound, "Altura " + tree.height() + " supera la cota " + bound);
    }

    private static void assertMatchesOracle(AvlTree tree, TreeMap<Integer, Product> oracle) {
        assertEquals(new ArrayList<>(oracle.values()), tree.inOrder(), "Inorden y datos comerciales");
        assertFullyValid(tree);
        for (Map.Entry<Integer, Product> entry : oracle.entrySet()) {
            assertEquals(entry.getValue(), tree.findByCode(entry.getKey()).orElseThrow());
        }
    }

    private static Product randomProduct(Random random, int code) {
        BigDecimal price = BigDecimal.valueOf(1 + random.nextInt(9_999_999), 2); // 0.01 .. 99999.99
        return new Product(code, "Producto " + code + "-" + random.nextInt(1_000),
                CATEGORIES[random.nextInt(CATEGORIES.length)], price, random.nextInt(51));
    }
}
