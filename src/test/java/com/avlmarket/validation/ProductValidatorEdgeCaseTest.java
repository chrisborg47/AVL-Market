package com.avlmarket.validation;

import com.avlmarket.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CP-05 / CA-12: casos límite de validación añadidos en M06.3. */
class ProductValidatorEdgeCaseTest {

    @ParameterizedTest
    @ValueSource(strings = {"1E+3", "1e3", "1.5E2", "2E-2", "1E0", " 1E+3 "})
    void rejectsScientificNotationInPriceText(String text) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ProductValidator.parsePrice(text));
        assertTrue(error.getMessage().contains("notación científica"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.000", "1.001", "12.999", "0.005", "1250.500"})
    void rejectsPriceTextWithMoreThanTwoWrittenDecimals(String text) {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1,000.00", "12,50", ".50", "10.", "₡100", "100 CRC", "NaN", "Infinity", "--1", "1.2.3"})
    void rejectsMalformedPriceText(String text) {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice(text));
    }

    @Test
    void acceptsPricesWithUpToTwoDecimalsPreservingWrittenScale() {
        assertEquals(new BigDecimal("1250.50"), ProductValidator.parsePrice("1250.50"));
        assertEquals(new BigDecimal("0.01"), ProductValidator.parsePrice("0.01"));
        assertEquals(new BigDecimal("845.5"), ProductValidator.parsePrice("845.5"));
        assertEquals(new BigDecimal("1000"), ProductValidator.parsePrice(" 1000 "));
        // M07.B (decisión del estudiante): "+12.50" ya no se acepta; ver rejectsExplicitPlusSignInPriceText.
        assertEquals(new BigDecimal("12.50"), ProductValidator.parsePrice("12.50"));
        assertEquals(new BigDecimal("99999999999999999999.99"),
                ProductValidator.parsePrice("99999999999999999999.99"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"+12.50", "+1", "+0.01", " +1250.50 ", "++5"})
    void rejectsExplicitPlusSignInPriceText(String text) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ProductValidator.parsePrice(text));
        assertTrue(error.getMessage().contains("número decimal"), error.getMessage());
    }

    @Test
    void nonPositivePriceTextKeepsSpecificMessage() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ProductValidator.parsePrice("-5.00"));
        assertEquals("El precio debe ser mayor que cero.", error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice("0.00"));
    }

    @Test
    void acceptsIntegerMaxValueForCodeAndQuantity() {
        assertEquals(Integer.MAX_VALUE, ProductValidator.parseCode("2147483647"));
        assertEquals(Integer.MAX_VALUE, ProductValidator.parseQuantity("2147483647"));
        Product product = new Product(Integer.MAX_VALUE, "Límite", "Pruebas",
                new BigDecimal("99999.99"), Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, product.codigo());
        assertEquals(new BigDecimal("214748343225163.53"), product.valorExistencias(),
                "El valor de existencias no debe desbordarse");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2147483648", "99999999999999999999", "-2147483649"})
    void rejectsOverflowingCodeAndQuantityText(String text) {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode(text));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1E3", "12.0", "0x10", "", "   "})
    void rejectsNonIntegerCodeAndQuantityText(String text) {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode(text));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity(text));
    }

    @Test
    void nullTextInputsAreRejectedWithoutNullPointerException() {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode(null));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity(null));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parsePrice(null));
    }
}
