package com.avlmarket.structure;

/** Vista recursiva e inmutable de un nodo AVL para consumidores de solo lectura. */
public record AvlNodeSnapshot(int codigo, int altura, int factorBalance,
                              AvlNodeSnapshot izquierdo, AvlNodeSnapshot derecho) {
}
