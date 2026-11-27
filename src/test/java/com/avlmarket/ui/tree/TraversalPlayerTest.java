package com.avlmarket.ui.tree;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** M07.3: reproducción paso a paso de un recorrido real (Anterior, Siguiente, Reiniciar). */
class TraversalPlayerTest {

    @Test
    void stepsForwardAndBackwardOverTheGivenSequence() {
        TraversalPlayer player = new TraversalPlayer(List.of(20, 10, 30));
        assertEquals(-1, player.position());
        assertEquals(OptionalInt.empty(), player.current());
        assertTrue(player.visited().isEmpty());

        assertTrue(player.next());
        assertEquals(OptionalInt.of(20), player.current());
        assertTrue(player.next());
        assertTrue(player.next());
        assertEquals(List.of(20, 10, 30), player.visited());
        assertTrue(player.isFinished());
        assertFalse(player.next(), "No avanza más allá del último nodo");

        assertTrue(player.previous());
        assertEquals(OptionalInt.of(10), player.current());
        player.reset();
        assertEquals(-1, player.position());
        assertFalse(player.previous(), "Desde el inicio no retrocede");
    }

    @Test
    void emptySequenceIsSafe() {
        TraversalPlayer player = new TraversalPlayer(List.of());
        assertFalse(player.next());
        assertFalse(player.previous());
        assertFalse(player.isFinished());
        assertTrue(player.visited().isEmpty());
    }

    @Test
    void sequenceIsAnImmutableCopy() {
        java.util.ArrayList<Integer> source = new java.util.ArrayList<>(List.of(1, 2));
        TraversalPlayer player = new TraversalPlayer(source);
        source.add(3);
        assertEquals(List.of(1, 2), player.sequence());
        assertThrows(UnsupportedOperationException.class, () -> player.sequence().add(4));
    }
}
