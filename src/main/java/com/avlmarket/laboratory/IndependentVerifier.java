package com.avlmarket.laboratory;

import com.avlmarket.structure.AvlNodeSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Verificación estructural independiente de {@code AvlTree.verifyIntegrity()}: trabaja solo sobre el
 * snapshot público, recalcula cada altura y cada factor de balance y comprueba que el inorden sea
 * estrictamente ascendente. Sirve como segunda opinión en el laboratorio.
 */
public final class IndependentVerifier {

    /** Resultado del recálculo independiente. */
    public record Report(boolean valid, int count, int height, List<String> problems) {
        public Report {
            problems = List.copyOf(problems);
        }
    }

    private IndependentVerifier() {
    }

    public static Report verify(AvlNodeSnapshot root) {
        List<String> problems = new ArrayList<>();
        List<Integer> inOrder = new ArrayList<>();
        int height = walk(root, inOrder, problems);
        for (int i = 1; i < inOrder.size(); i++) {
            if (inOrder.get(i - 1) >= inOrder.get(i)) {
                problems.add("Inorden no ascendente entre " + inOrder.get(i - 1) + " y " + inOrder.get(i));
            }
        }
        return new Report(problems.isEmpty(), inOrder.size(), height, problems);
    }

    private static int walk(AvlNodeSnapshot node, List<Integer> inOrder, List<String> problems) {
        if (node == null) {
            return 0;
        }
        int left = walk(node.izquierdo(), inOrder, problems);
        inOrder.add(node.codigo());
        int right = walk(node.derecho(), inOrder, problems);
        int height = 1 + Math.max(left, right);
        int balance = left - right;
        if (node.altura() != height) {
            problems.add("Altura de " + node.codigo() + ": almacenada " + node.altura() + ", recalculada " + height);
        }
        if (node.factorBalance() != balance) {
            problems.add("FB de " + node.codigo() + ": reportado " + node.factorBalance() + ", recalculado " + balance);
        }
        if (balance < -1 || balance > 1) {
            problems.add("Desbalance en " + node.codigo() + ": FB " + balance);
        }
        return height;
    }
}
