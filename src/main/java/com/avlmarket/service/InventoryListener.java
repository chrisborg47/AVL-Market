package com.avlmarket.service;

/** Oyente de cambios exitosos del inventario (sincronización entre vistas). */
@FunctionalInterface
public interface InventoryListener {

    void inventoryChanged(InventoryChange change);
}
