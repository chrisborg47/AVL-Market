package com.avlmarket.laboratory;

import java.util.List;
import java.util.Objects;

/**
 * Descripción de un escenario académico (metadatos inmutables).
 *
 * @param id          identificador estable (p. ej. {@code ROT-LL})
 * @param testCase    caso de prueba académico (p. ej. {@code CP-12})
 * @param title       nombre visible
 * @param description propósito del escenario
 * @param input       datos de entrada
 * @param operations  operaciones que se ejecutarán, en orden
 * @param expected    resumen del resultado esperado
 * @param category    grupo del escenario
 */
public record LaboratoryScenario(String id, String testCase, String title, String description, String input,
                                 List<String> operations, String expected, Category category) {

    public enum Category { ROTATION, DELETION, VALIDATION, BULK }

    public LaboratoryScenario {
        Objects.requireNonNull(id);
        operations = List.copyOf(operations);
    }
}
