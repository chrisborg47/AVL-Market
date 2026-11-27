package com.avlmarket.service;

/** RN-10: no se actualizan ni eliminan productos inexistentes. */
public final class ProductNotFoundException extends InventoryException {

    public ProductNotFoundException(int code) {
        super(code, "No existe un producto con el código " + code + " en el inventario.");
    }
}
