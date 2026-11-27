package com.avlmarket.laboratory;

import java.util.Objects;

/**
 * Comprobación de un escenario: compara un valor esperado, definido de forma independiente en el
 * escenario, con el valor obtenido realmente del AVL. El resultado nunca se ajusta al esperado.
 *
 * @param description qué se comprueba
 * @param expected    valor esperado (texto)
 * @param actual      valor obtenido realmente (texto)
 * @param passed      {@code expected.equals(actual)}
 */
public record LaboratoryCheck(String description, String expected, String actual, boolean passed) {

    public LaboratoryCheck {
        Objects.requireNonNull(description);
        Objects.requireNonNull(expected);
        Objects.requireNonNull(actual);
    }

    /** Crea la comprobación calculando {@code passed} a partir de la igualdad textual real. */
    public static LaboratoryCheck of(String description, Object expected, Object actual) {
        String expectedText = String.valueOf(expected);
        String actualText = String.valueOf(actual);
        return new LaboratoryCheck(description, expectedText, actualText, expectedText.equals(actualText));
    }
}
