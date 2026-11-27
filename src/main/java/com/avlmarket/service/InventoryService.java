package com.avlmarket.service;

import com.avlmarket.model.Product;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.structure.AvlTree;
import com.avlmarket.structure.AvlVerificationResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Coordinación del inventario comercial. Contiene la única instancia de {@link AvlTree} que actúa
 * como fuente de verdad (RN-11, RN-12): no existe ninguna lista o mapa paralelo. El almacenamiento es
 * exclusivamente en memoria y el servicio no depende de JavaFX.
 *
 * <p>Contratos:</p>
 * <ul>
 *   <li>Reglas de negocio incumplidas → {@link DuplicateProductException} o
 *       {@link ProductNotFoundException}.</li>
 *   <li>Datos inválidos → {@link IllegalArgumentException} de las validaciones de {@link Product}.</li>
 *   <li>Toda operación rechazada deja el árbol intacto (RN-14) y no notifica a los oyentes.</li>
 *   <li>Solo las operaciones exitosas notifican un {@link InventoryChange}.</li>
 * </ul>
 */
public final class InventoryService {

    private final AvlTree tree = new AvlTree();
    private final List<InventoryListener> listeners = new CopyOnWriteArrayList<>();

    /** RF-01: registra un producto ya validado. O(log n). */
    public Product register(Product product) {
        Objects.requireNonNull(product, "El producto no puede ser nulo.");
        if (!tree.insert(product)) {
            throw new DuplicateProductException(tree.findByCode(product.codigo()).orElseThrow());
        }
        notifyListeners(new InventoryChange(InventoryChange.Type.REGISTERED, product));
        return product;
    }

    /** RF-02: búsqueda por clave en el AVL. O(log n). */
    public Optional<Product> findByCode(int code) {
        return tree.findByCode(code);
    }

    /**
     * RF-04: actualiza nombre, categoría, precio y cantidad sin cambiar el código ni la estructura.
     * O(log n). Los datos inválidos producen {@link IllegalArgumentException} sin cambios parciales.
     */
    public Product update(int code, String nombre, String categoria, BigDecimal precio, int cantidad) {
        if (!tree.updateCommercial(code, nombre, categoria, precio, cantidad)) {
            throw new ProductNotFoundException(code);
        }
        Product updated = tree.findByCode(code).orElseThrow();
        notifyListeners(new InventoryChange(InventoryChange.Type.UPDATED, updated));
        return updated;
    }

    /**
     * RF-03: elimina por código con rebalanceo automático. Devuelve el producto eliminado. La
     * confirmación pertenece a la interfaz (RN-09); este método se invoca solo tras confirmar.
     */
    public Product remove(int code) {
        Product existing = tree.findByCode(code).orElseThrow(() -> new ProductNotFoundException(code));
        if (!tree.remove(code)) {
            throw new ProductNotFoundException(code);
        }
        notifyListeners(new InventoryChange(InventoryChange.Type.REMOVED, existing));
        return existing;
    }

    /** RF-05: inventario ordenado por código mediante recorrido inorden. O(n). Lista inmutable. */
    public List<Product> productsInOrder() {
        return tree.inOrder();
    }

    /** RF-09: recorrido preorden real del AVL (raíz, izquierda, derecha). O(n). Lista inmutable. */
    public List<Product> productsPreOrder() {
        return tree.preOrder();
    }

    /** RF-09: recorrido postorden real del AVL (izquierda, derecha, raíz). O(n). Lista inmutable. */
    public List<Product> productsPostOrder() {
        return tree.postOrder();
    }

    public int productCount() {
        return tree.nodeCount();
    }

    public boolean isEmpty() {
        return tree.nodeCount() == 0;
    }

    public int treeHeight() {
        return tree.height();
    }

    public long rotationCount() {
        return tree.rotationCount();
    }

    public Optional<AvlNodeSnapshot> treeSnapshot() {
        return tree.rootSnapshot();
    }

    /** RF-07: verificación integral de solo lectura. O(n). */
    public AvlVerificationResult verifyIntegrity() {
        return tree.verifyIntegrity();
    }

    public void addListener(InventoryListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public void removeListener(InventoryListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(InventoryChange change) {
        for (InventoryListener listener : listeners) {
            listener.inventoryChanged(change);
        }
    }
}
