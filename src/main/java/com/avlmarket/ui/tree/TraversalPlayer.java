package com.avlmarket.ui.tree;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Reproducción paso a paso de un recorrido real del núcleo (lista de códigos en el orden de visita).
 * No recalcula el recorrido: solo avanza o retrocede sobre la secuencia recibida. Independiente de
 * JavaFX.
 */
public final class TraversalPlayer {

    private final List<Integer> sequence;
    private int position = -1; // -1 = ningún nodo visitado todavía

    public TraversalPlayer(List<Integer> sequence) {
        this.sequence = List.copyOf(Objects.requireNonNull(sequence));
    }

    public List<Integer> sequence() {
        return sequence;
    }

    /** Avanza un paso; devuelve false si ya estaba en el último. */
    public boolean next() {
        if (position + 1 >= sequence.size()) {
            return false;
        }
        position++;
        return true;
    }

    /** Retrocede un paso; desde el primero vuelve al estado inicial. */
    public boolean previous() {
        if (position < 0) {
            return false;
        }
        position--;
        return true;
    }

    public void reset() {
        position = -1;
    }

    /** Índice del paso actual (0..n-1) o -1 si no ha comenzado. */
    public int position() {
        return position;
    }

    public OptionalInt current() {
        return position < 0 ? OptionalInt.empty() : OptionalInt.of(sequence.get(position));
    }

    /** Códigos visitados hasta el paso actual, inclusive. */
    public List<Integer> visited() {
        return sequence.subList(0, position + 1);
    }

    public boolean isFinished() {
        return !sequence.isEmpty() && position == sequence.size() - 1;
    }
}
