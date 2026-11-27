package com.avlmarket.service;

import com.avlmarket.model.Product;

/**
 * Cambio exitoso del inventario comunicado a la presentación.
 *
 * @param type    tipo de operación
 * @param product producto registrado, actualizado (versión nueva) o eliminado (versión eliminada)
 */
public record InventoryChange(Type type, Product product) {

    public enum Type { REGISTERED, UPDATED, REMOVED }
}
