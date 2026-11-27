package com.avlmarket.service;

import com.avlmarket.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M07.4: EST-01 a EST-08. Los valores esperados están calculados a mano y escritos como literales;
 * no se reutilizan las fórmulas de producción para obtenerlos.
 */
class StatisticsServiceTest {

    private InventoryService inventory;
    private StatisticsService statistics;

    private static Product product(int code, String price, int quantity) {
        return new Product(code, "P" + code, "Abarrotes", new BigDecimal(price), quantity);
    }

    @BeforeEach
    void setUp() {
        inventory = new InventoryService();
        statistics = new StatisticsService(inventory);
    }

    private void assertStats(int products, long units, int soldOut, String value, int height, int nodes,
                             boolean balanced, long rotations) {
        InventoryStatistics s = statistics.current();
        assertEquals(products, s.totalProducts(), "EST-01 productos");
        assertEquals(units, s.totalUnits(), "EST-02 unidades");
        assertEquals(soldOut, s.soldOutProducts(), "EST-03 agotados");
        assertEquals(0, new BigDecimal(value).compareTo(s.totalValue()), "EST-04 valor: " + s.totalValue());
        assertEquals(height, s.treeHeight(), "EST-05 altura");
        assertEquals(nodes, s.nodeCount(), "EST-06 nodos");
        assertEquals(balanced, s.balanced(), "EST-07 balance");
        assertEquals(rotations, s.rotations(), "EST-08 rotaciones");
    }

    @Test
    void emptyInventory() {
        assertStats(0, 0, 0, "0", 0, 0, true, 0);
        assertTrue(statistics.current().integrityValid());
        assertEquals(0, statistics.current().availableProducts());
    }

    @Test
    void oneProduct() {
        inventory.register(product(1001, "1250.50", 4));
        assertStats(1, 4, 0, "5002.00", 1, 1, true, 0);
    }

    @Test
    void severalProductsWithDecimalsAndSoldOut() {
        inventory.register(product(20, "1250.50", 3));   // 3751.50
        inventory.register(product(10, "845.25", 0));    // 0 (agotado)
        inventory.register(product(30, "0.01", 7));      // 0.07
        inventory.register(product(40, "3890.99", 2));   // 7781.98
        inventory.register(product(50, "100.10", 10));   // 1001.00
        // Total: 3751.50 + 0 + 0.07 + 7781.98 + 1001.00 = 12534.55
        assertStats(5, 22, 1, "12534.55", 3, 5, true, 1);
        assertEquals(new BigDecimal("12534.55"), statistics.current().totalValue(), "Suma exacta con escala 2");
        assertEquals(4, statistics.current().availableProducts());
    }

    @Test
    void exactSumThatWouldFailWithBinaryFloatingPoint() {
        // 0.1 + 0.2 en double es 0.30000000000000004; con BigDecimal es exactamente 0.30.
        inventory.register(product(1, "0.10", 1));
        inventory.register(product(2, "0.20", 1));
        assertEquals(new BigDecimal("0.30"), statistics.current().totalValue());
    }

    @Test
    void unitsAboveIntegerMaxValueDoNotOverflow() {
        inventory.register(product(1, "0.01", Integer.MAX_VALUE));
        inventory.register(product(2, "0.01", Integer.MAX_VALUE));
        inventory.register(product(3, "1.00", 5));
        // 2147483647 × 2 + 5 = 4294967299 ; valor = 21474836.47 × 2 + 5.00 = 42949677.94
        // Códigos 1, 2, 3 ascendentes → una rotación RR.
        assertStats(3, 4_294_967_299L, 0, "42949677.94", 2, 3, true, 1);
        assertTrue(statistics.current().totalUnits() > Integer.MAX_VALUE);
    }

    @Test
    void registrationUpdateAndRemovalAreReflected() {
        inventory.register(product(30, "100.00", 2));
        inventory.register(product(20, "50.00", 1));
        inventory.register(product(10, "10.00", 0)); // LL → 1 rotación
        assertStats(3, 3, 1, "250.00", 2, 3, true, 1);

        inventory.update(10, "P10", "Abarrotes", new BigDecimal("10.00"), 5); // deja de estar agotado
        assertStats(3, 8, 0, "300.00", 2, 3, true, 1);

        inventory.update(30, "P30", "Abarrotes", new BigDecimal("100.00"), 0); // pasa a agotado
        assertStats(3, 6, 1, "100.00", 2, 3, true, 1);

        inventory.remove(20);
        assertStats(2, 5, 1, "50.00", 2, 2, true, 1);
    }

    @Test
    void rejectedOperationsDoNotChangeOrRecomputeMetrics() {
        inventory.register(product(1, "10.00", 1));
        InventoryStatistics before = statistics.current();
        int computations = statistics.computations();

        assertThrows(DuplicateProductException.class, () -> inventory.register(product(1, "99.00", 99)));
        assertThrows(ProductNotFoundException.class, () -> inventory.remove(42));
        assertThrows(ProductNotFoundException.class,
                () -> inventory.update(42, "X", "Y", BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class,
                () -> inventory.update(1, "X", "Y", new BigDecimal("1.001"), 1));

        assertEquals(before, statistics.current());
        assertEquals(computations, statistics.computations(), "Sin cambios no se recalcula");
    }

    @Test
    void queryingWithoutChangesUsesTheCache() {
        inventory.register(product(1, "10.00", 1));
        statistics.current();
        int computations = statistics.computations();
        statistics.current();
        statistics.current();
        assertEquals(computations, statistics.computations());
        inventory.register(product(2, "10.00", 1));
        statistics.current();
        assertEquals(computations + 1, statistics.computations());
    }

    @Test
    void structuralMetricsComeFromTheRealTree() {
        for (int code = 1; code <= 1_000; code++) {
            inventory.register(product(code, "1.00", 1));
        }
        // Valores conocidos de M06.2/M06.3 para 1..1000 ascendente.
        assertStats(1_000, 1_000, 0, "1000.00", 10, 1_000, true, 990);
    }

    @Test
    void emptiedInventoryKeepsAccumulatedRotations() {
        inventory.register(product(10, "1.00", 1));
        inventory.register(product(20, "1.00", 1));
        inventory.register(product(30, "1.00", 1)); // RR → 1 rotación
        inventory.remove(10);
        inventory.remove(20);
        inventory.remove(30);
        assertStats(0, 0, 0, "0", 0, 0, true, 1);
        assertFalse(statistics.current().rotations() == 0, "El contador acumulado no se reinicia");
    }
}
