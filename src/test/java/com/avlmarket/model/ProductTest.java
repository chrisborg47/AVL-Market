package com.avlmarket.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductTest {

    private static Product validProduct() {
        return new Product(1001, " Arroz extra ", " Abarrotes ", new BigDecimal("1250.50"), 4);
    }

    @Test
    void createsValidProductAndNormalizesText() {
        Product product = validProduct();
        assertEquals(1001, product.codigo());
        assertEquals("Arroz extra", product.nombre());
        assertEquals("Abarrotes", product.categoria());
    }

    @Test
    void rejectsZeroAndNegativeCodes() {
        assertThrows(IllegalArgumentException.class,
                () -> new Product(0, "Arroz", "Abarrotes", BigDecimal.ONE, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(-1, "Arroz", "Abarrotes", BigDecimal.ONE, 0));
    }

    @Test
    void rejectsInvalidNameAndCategory() {
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, null, "Abarrotes", BigDecimal.ONE, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, " ", "Abarrotes", BigDecimal.ONE, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", null, BigDecimal.ONE, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", "  ", BigDecimal.ONE, 0));
    }

    @Test
    void rejectsInvalidPrices() {
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", "Abarrotes", null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", "Abarrotes", BigDecimal.ZERO, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", "Abarrotes", new BigDecimal("-1.00"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", "Abarrotes", new BigDecimal("1.001"), 0));
    }

    @Test
    void acceptsTwoDecimalPriceAndZeroQuantity() {
        Product product = new Product(1, "Arroz", "Abarrotes", new BigDecimal("1.20"), 0);
        assertEquals(new BigDecimal("1.20"), product.precio());
        assertTrue(product.isAgotado());
    }

    @Test
    void distinguishesAvailableAndSoldOutProducts() {
        assertFalse(validProduct().isAgotado());
        assertTrue(new Product(2, "Leche", "Lácteos", BigDecimal.ONE, 0).isAgotado());
    }

    @Test
    void calculatesStockValueWithBigDecimal() {
        Product product = new Product(1, "Arroz", "Abarrotes", new BigDecimal("1250.50"), 4);
        assertEquals(new BigDecimal("5002.00"), product.valorExistencias());
    }

    @Test
    void commercialUpdatePreservesCode() {
        Product updated = validProduct().actualizarComercialmente(
                "Arroz integral", "Abarrotes", new BigDecimal("1400.00"), 8);
        assertEquals(1001, updated.codigo());
        assertEquals("Arroz integral", updated.nombre());
        assertEquals(new BigDecimal("11200.00"), updated.valorExistencias());
    }

    @Test
    void rejectsNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> new Product(1, "Arroz", "Abarrotes", BigDecimal.ONE, -1));
    }
}
