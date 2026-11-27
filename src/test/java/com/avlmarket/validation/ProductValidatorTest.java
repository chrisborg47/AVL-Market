package com.avlmarket.validation;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductValidatorTest {

    // Cobertura parcial de CP-01, CP-04, CP-05 y CP-06; la unicidad requiere AVL en M06.2.
    @Test
    void parsesValidTextualInputs() {
        assertEquals(1001, ProductValidator.parseCode(" 1001 "));
        assertEquals(0, ProductValidator.parseQuantity("0"));
        assertEquals(new BigDecimal("12.50"), ProductValidator.parsePrice("12.50"));
    }

    @Test
    void rejectsNonNumericAndOverflowingCodes() {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode("ABC"));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode("2147483648"));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode("0"));
    }

    @Test
    void rejectsInvalidQuantityText() {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity("2.5"));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity("-1"));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity("2147483648"));
    }

    @Test
    void rejectsInvalidPriceText() {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice(""));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice("12.999"));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice("abc"));
    }
}
