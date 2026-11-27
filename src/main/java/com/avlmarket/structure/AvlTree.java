package com.avlmarket.structure;

import com.avlmarket.model.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Índice AVL propio de productos, ordenado exclusivamente por {@link Product#codigo()}.
 * Las operaciones de búsqueda, inserción, eliminación y actualización son O(log n).
 */
public final class AvlTree {
    private AvlNode root;
    private int nodeCount;
    private long rotationCount;

    /** Inserta un producto. Devuelve false si ya existe su código, sin modificar el árbol. */
    public boolean insert(Product product) {
        Objects.requireNonNull(product, "El producto no puede ser nulo.");
        InsertionResult result = insert(root, product);
        if (!result.inserted()) {
            return false;
        }
        root = result.node();
        nodeCount++;
        return true;
    }

    /** Busca directamente por código, sin recorrer el árbol completo. */
    public Optional<Product> findByCode(int code) {
        AvlNode current = root;
        while (current != null) {
            int currentCode = current.product().codigo();
            if (code == currentCode) {
                return Optional.of(current.product());
            }
            current = code < currentCode ? current.left() : current.right();
        }
        return Optional.empty();
    }

    /** Elimina por código. Devuelve false cuando el producto no existe. */
    public boolean remove(int code) {
        RemovalResult result = remove(root, code);
        if (!result.removed()) {
            return false;
        }
        root = result.node();
        nodeCount--;
        return true;
    }

    /** Actualiza datos comerciales conservando código, conexiones, alturas y rotaciones. */
    public boolean updateCommercial(int code, String nombre, String categoria,
                                    BigDecimal precio, int cantidad) {
        AvlNode node = findNode(code);
        if (node == null) {
            return false;
        }
        Product updated = node.product().actualizarComercialmente(nombre, categoria, precio, cantidad);
        node.setProduct(updated);
        return true;
    }

    public int nodeCount() {
        return nodeCount;
    }

    public int height() {
        return heightOf(root);
    }

    public long rotationCount() {
        return rotationCount;
    }

    public OptionalInt balanceFactorOf(int code) {
        AvlNode node = findNode(code);
        return node == null ? OptionalInt.empty() : OptionalInt.of(balanceFactor(node));
    }

    /** Recorrido en orden: izquierda, raíz, derecha. */
    public List<Product> inOrder() {
        List<Product> products = new ArrayList<>(nodeCount);
        inOrder(root, products);
        return List.copyOf(products);
    }

    /** Recorrido preorden: raíz, izquierda, derecha. */
    public List<Product> preOrder() {
        List<Product> products = new ArrayList<>(nodeCount);
        preOrder(root, products);
        return List.copyOf(products);
    }

    /** Recorrido postorden: izquierda, derecha, raíz. */
    public List<Product> postOrder() {
        List<Product> products = new ArrayList<>(nodeCount);
        postOrder(root, products);
        return List.copyOf(products);
    }

    /** Genera una vista inmutable completa. Su complejidad es O(n). */
    public Optional<AvlNodeSnapshot> rootSnapshot() {
        return Optional.ofNullable(snapshotOf(root));
    }

    /**
     * Comprueba orden global, unicidad, alturas, balance y conteo sin alterar el árbol.
     * Complejidad O(n).
     */
    public AvlVerificationResult verifyIntegrity() {
        VerificationState state = new VerificationState();
        VerificationMetrics metrics = verify(root, null, null, state);
        boolean countConsistent = metrics.count() == nodeCount;
        if (!countConsistent) {
            state.violations.add("El conteo almacenado no coincide con el conteo calculado.");
        }
        boolean valid = state.ordered && state.unique && state.heightsCorrect
                && state.balancesValid && countConsistent;
        return new AvlVerificationResult(valid, state.ordered, state.unique,
                state.heightsCorrect, state.balancesValid, countConsistent,
                metrics.count(), metrics.height(), state.violations);
    }

    private InsertionResult insert(AvlNode node, Product product) {
        if (node == null) {
            return new InsertionResult(new AvlNode(product), true);
        }
        int comparison = Integer.compare(product.codigo(), node.product().codigo());
        if (comparison == 0) {
            return new InsertionResult(node, false);
        }
        if (comparison < 0) {
            InsertionResult child = insert(node.left(), product);
            if (!child.inserted()) {
                return new InsertionResult(node, false);
            }
            node.setLeft(child.node());
        } else {
            InsertionResult child = insert(node.right(), product);
            if (!child.inserted()) {
                return new InsertionResult(node, false);
            }
            node.setRight(child.node());
        }
        return new InsertionResult(rebalance(node), true);
    }

    private RemovalResult remove(AvlNode node, int code) {
        if (node == null) {
            return new RemovalResult(null, false);
        }
        int comparison = Integer.compare(code, node.product().codigo());
        if (comparison < 0) {
            RemovalResult child = remove(node.left(), code);
            if (!child.removed()) {
                return new RemovalResult(node, false);
            }
            node.setLeft(child.node());
        } else if (comparison > 0) {
            RemovalResult child = remove(node.right(), code);
            if (!child.removed()) {
                return new RemovalResult(node, false);
            }
            node.setRight(child.node());
        } else {
            if (node.left() == null) {
                return new RemovalResult(node.right(), true);
            }
            if (node.right() == null) {
                return new RemovalResult(node.left(), true);
            }
            AvlNode successor = smallest(node.right());
            node.setProduct(successor.product());
            RemovalResult child = remove(node.right(), successor.product().codigo());
            node.setRight(child.node());
        }
        return new RemovalResult(rebalance(node), true);
    }

    private AvlNode rebalance(AvlNode node) {
        updateHeight(node);
        int balance = balanceFactor(node);
        if (balance > 1) {
            if (balanceFactor(node.left()) < 0) {
                node.setLeft(rotateLeft(node.left()));
            }
            return rotateRight(node);
        }
        if (balance < -1) {
            if (balanceFactor(node.right()) > 0) {
                node.setRight(rotateRight(node.right()));
            }
            return rotateLeft(node);
        }
        return node;
    }

    private AvlNode rotateRight(AvlNode pivot) {
        AvlNode newRoot = pivot.left();
        AvlNode transferred = newRoot.right();
        newRoot.setRight(pivot);
        pivot.setLeft(transferred);
        updateHeight(pivot);
        updateHeight(newRoot);
        rotationCount++;
        return newRoot;
    }

    private AvlNode rotateLeft(AvlNode pivot) {
        AvlNode newRoot = pivot.right();
        AvlNode transferred = newRoot.left();
        newRoot.setLeft(pivot);
        pivot.setRight(transferred);
        updateHeight(pivot);
        updateHeight(newRoot);
        rotationCount++;
        return newRoot;
    }

    private static AvlNode smallest(AvlNode node) {
        AvlNode current = node;
        while (current.left() != null) {
            current = current.left();
        }
        return current;
    }

    private AvlNode findNode(int code) {
        AvlNode current = root;
        while (current != null) {
            int currentCode = current.product().codigo();
            if (code == currentCode) {
                return current;
            }
            current = code < currentCode ? current.left() : current.right();
        }
        return null;
    }

    private static int heightOf(AvlNode node) {
        return node == null ? 0 : node.height();
    }

    private static int balanceFactor(AvlNode node) {
        return node == null ? 0 : heightOf(node.left()) - heightOf(node.right());
    }

    private static void updateHeight(AvlNode node) {
        node.setHeight(1 + Math.max(heightOf(node.left()), heightOf(node.right())));
    }

    private static void inOrder(AvlNode node, List<Product> products) {
        if (node == null) return;
        inOrder(node.left(), products);
        products.add(node.product());
        inOrder(node.right(), products);
    }

    private static void preOrder(AvlNode node, List<Product> products) {
        if (node == null) return;
        products.add(node.product());
        preOrder(node.left(), products);
        preOrder(node.right(), products);
    }

    private static void postOrder(AvlNode node, List<Product> products) {
        if (node == null) return;
        postOrder(node.left(), products);
        postOrder(node.right(), products);
        products.add(node.product());
    }

    private static AvlNodeSnapshot snapshotOf(AvlNode node) {
        if (node == null) return null;
        return new AvlNodeSnapshot(node.product().codigo(), node.height(), balanceFactor(node),
                snapshotOf(node.left()), snapshotOf(node.right()));
    }

    private static VerificationMetrics verify(AvlNode node, Integer minimumExclusive,
                                              Integer maximumExclusive, VerificationState state) {
        if (node == null) return new VerificationMetrics(0, 0);
        int code = node.product().codigo();
        if ((minimumExclusive != null && code <= minimumExclusive)
                || (maximumExclusive != null && code >= maximumExclusive)) {
            state.ordered = false;
            state.violations.add("Orden BST inválido en el código " + code + ".");
        }
        if (!state.seenCodes.add(code)) {
            state.unique = false;
            state.violations.add("Código duplicado detectado: " + code + ".");
        }
        VerificationMetrics left = verify(node.left(), minimumExclusive, code, state);
        VerificationMetrics right = verify(node.right(), code, maximumExclusive, state);
        int calculatedHeight = 1 + Math.max(left.height(), right.height());
        if (node.height() != calculatedHeight) {
            state.heightsCorrect = false;
            state.violations.add("Altura almacenada incorrecta en el código " + code + ".");
        }
        int balance = left.height() - right.height();
        if (balance < -1 || balance > 1) {
            state.balancesValid = false;
            state.violations.add("Factor de balance inválido en el código " + code + ".");
        }
        return new VerificationMetrics(left.count() + right.count() + 1, calculatedHeight);
    }

    private record InsertionResult(AvlNode node, boolean inserted) {
    }

    private record RemovalResult(AvlNode node, boolean removed) {
    }

    private record VerificationMetrics(int count, int height) {
    }

    private static final class VerificationState {
        private final Set<Integer> seenCodes = new HashSet<>();
        private final List<String> violations = new ArrayList<>();
        private boolean ordered = true;
        private boolean unique = true;
        private boolean heightsCorrect = true;
        private boolean balancesValid = true;
    }
}
