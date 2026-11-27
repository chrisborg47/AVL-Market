package com.avlmarket.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * M07.A (corrección autorizada): códigos y cantidades textuales solo con dígitos ASCII 0-9 y sin
 * signo positivo explícito. Se conservan las validaciones existentes.
 */
class ProductValidatorIntegerTextTest {

    @ParameterizedTest
    @ValueSource(strings = {"+5", "+0", "١٢", "１２", "۱۲", "12a", "1 2", "--5"})
    void rejectsExplicitPlusAndNonAsciiDigits(String text) {
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode(text));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity(text));
    }

    @Test
    void nonAsciiDigitsGetSpecificMessage() {
        assertEquals("El código debe contener solo dígitos del 0 al 9.",
                assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode("١٢")).getMessage());
        assertEquals("La cantidad debe contener solo dígitos del 0 al 9.",
                assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity("+3")).getMessage());
    }

    @Test
    void negativeValuesKeepRangeMessagesIncludingNegativeZero() {
        assertEquals("El código debe ser un entero positivo.",
                assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode("-5")).getMessage());
        assertEquals("La cantidad debe ser un entero mayor o igual a cero.",
                assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity("-1")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseQuantity("-0"));
        assertThrows(IllegalArgumentException.class, () -> ProductValidator.parseCode("-0"));
    }

    @Test
    void overflowGetsMaximumMessage() {
        assertEquals("El código excede el máximo permitido (2147483647).",
                assertThrows(IllegalArgumentException.class,
                        () -> ProductValidator.parseCode("2147483648")).getMessage());
        assertEquals("La cantidad excede el máximo permitido (2147483647).",
                assertThrows(IllegalArgumentException.class,
                        () -> ProductValidator.parseQuantity("99999999999")).getMessage());
    }

    @Test
    void validAsciiTextIsStillAccepted() {
        assertEquals(1001, ProductValidator.parseCode(" 1001 "));
        assertEquals(7, ProductValidator.parseCode("007"));
        assertEquals(0, ProductValidator.parseQuantity("0"));
        assertEquals(Integer.MAX_VALUE, ProductValidator.parseQuantity("2147483647"));
    }
}
