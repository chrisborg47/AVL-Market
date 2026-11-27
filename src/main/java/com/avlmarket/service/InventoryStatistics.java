package com.avlmarket.service;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Resultado inmutable de las ocho estadísticas obligatorias (CU-08, RF-08).
 *
 * @param totalProducts    EST-01: productos registrados
 * @param totalUnits       EST-02: unidades disponibles (suma {@code long}: supera Integer.MAX_VALUE sin desbordar)
 * @param soldOutProducts  EST-03: productos con cantidad cero
 * @param totalValue       EST-04: Σ precio × cantidad, exacto con BigDecimal (CRC)
 * @param treeHeight       EST-05: altura del AVL (vacío = 0)
 * @param nodeCount        EST-06: nodos del AVL
 * @param balanced         EST-07: todos los nodos con factor en {−1, 0, +1} (verificación real)
 * @param integrityValid   verificación integral completa (orden, unicidad, alturas, balance, conteo)
 * @param rotations        EST-08: rotaciones elementales acumuladas en la sesión (no se reinician)
 */
public record InventoryStatistics(int totalProducts, long totalUnits, int soldOutProducts, BigDecimal totalValue,
                                  int treeHeight, int nodeCount, boolean balanced, boolean integrityValid,
                                  long rotations) {

    public InventoryStatistics {
        Objects.requireNonNull(totalValue, "El valor total no puede ser nulo.");
    }

    /** Productos con existencias (cantidad mayor que cero). */
    public int availableProducts() {
        return totalProducts - soldOutProducts;
    }
}
