package com.avlmarket.structure;

import java.util.List;

/** Resultado inmutable de una verificación completa del árbol. */
public record AvlVerificationResult(boolean valid, boolean ordered, boolean unique,
                                    boolean heightsCorrect, boolean balancesValid,
                                    boolean countConsistent, int calculatedNodeCount,
                                    int calculatedHeight, List<String> violations) {

    public AvlVerificationResult {
        violations = List.copyOf(violations);
    }
}
