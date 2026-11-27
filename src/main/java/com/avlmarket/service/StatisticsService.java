package com.avlmarket.service;

import com.avlmarket.model.Product;
import com.avlmarket.structure.AvlVerificationResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Cálculo de estadísticas sobre el inventario real (sin inventario paralelo y sin JavaFX).
 *
 * <p>El resultado se guarda en caché y solo se recalcula después de un cambio exitoso notificado por
 * {@link InventoryService}; las operaciones rechazadas o canceladas no notifican y, por tanto, no
 * alteran ni recalculan los indicadores.</p>
 *
 * <p>Complejidad de un recálculo: O(n) para el recorrido inorden (EST-01 a EST-04) más O(n) para la
 * verificación integral (EST-07); EST-05, EST-06 y EST-08 son O(1) sobre los contratos del AVL.
 * Consultar sin cambios intermedios es O(1).</p>
 */
public final class StatisticsService {

    private final InventoryService inventory;
    private InventoryStatistics cached;
    private boolean dirty = true;
    private int computations;

    public StatisticsService(InventoryService inventory) {
        this.inventory = Objects.requireNonNull(inventory);
        inventory.addListener(change -> dirty = true);
    }

    /** Estadísticas actuales; recalcula solo si el inventario cambió desde el último cálculo. */
    public InventoryStatistics current() {
        if (dirty || cached == null) {
            cached = compute();
            dirty = false;
            computations++;
        }
        return cached;
    }

    /** Número de recálculos efectivos (verificación de que no se recalcula sin cambios). */
    public int computations() {
        return computations;
    }

    private InventoryStatistics compute() {
        List<Product> products = inventory.productsInOrder();
        long units = 0L;
        int soldOut = 0;
        BigDecimal value = BigDecimal.ZERO;
        for (Product product : products) {
            units += product.cantidad();
            if (product.isAgotado()) {
                soldOut++;
            }
            value = value.add(product.valorExistencias());
        }
        AvlVerificationResult verification = inventory.verifyIntegrity();
        return new InventoryStatistics(products.size(), units, soldOut, value, inventory.treeHeight(),
                inventory.productCount(), verification.balancesValid(), verification.valid(), inventory.rotationCount());
    }
}
