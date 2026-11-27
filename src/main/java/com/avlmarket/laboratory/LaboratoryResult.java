package com.avlmarket.laboratory;

import com.avlmarket.structure.AvlNodeSnapshot;

import java.util.List;
import java.util.Objects;

/**
 * Resultado inmutable de ejecutar un escenario sobre su propio árbol AVL.
 *
 * <p>El estado se calcula: {@link Status#ERROR} si la ejecución terminó con una excepción inesperada,
 * {@link Status#PASS} solo si hay comprobaciones y todas se cumplen, y {@link Status#FAIL} en otro
 * caso.</p>
 */
public record LaboratoryResult(LaboratoryScenario scenario, List<LaboratoryCheck> checks, List<String> log,
                               AvlNodeSnapshot snapshot, int nodeCount, int height, long rotations,
                               List<Integer> inOrder, List<Integer> preOrder, List<Integer> postOrder,
                               long durationNanos, String error) {

    public enum Status { PASS, FAIL, ERROR }

    public LaboratoryResult {
        Objects.requireNonNull(scenario);
        checks = List.copyOf(checks);
        log = List.copyOf(log);
        inOrder = List.copyOf(inOrder);
        preOrder = List.copyOf(preOrder);
        postOrder = List.copyOf(postOrder);
    }

    public Status status() {
        if (error != null) {
            return Status.ERROR;
        }
        return !checks.isEmpty() && checks.stream().allMatch(LaboratoryCheck::passed) ? Status.PASS : Status.FAIL;
    }

    public long passedChecks() {
        return checks.stream().filter(LaboratoryCheck::passed).count();
    }

    public List<LaboratoryCheck> failedChecks() {
        return checks.stream().filter(check -> !check.passed()).toList();
    }

    public Integer rootCode() {
        return snapshot == null ? null : snapshot.codigo();
    }

    public long durationMillis() {
        return durationNanos / 1_000_000;
    }
}
