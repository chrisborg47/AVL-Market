package com.avlmarket.service;

import com.avlmarket.model.Product;

/** RN-01 / CA-02: el código ya existe; el registro existente no se sobrescribe. */
public final class DuplicateProductException extends InventoryException {

    private final Product existing;

    public DuplicateProductException(Product existing) {
        super(existing.codigo(), "Ya existe un producto con el código " + existing.codigo()
                + " (" + existing.nombre() + "). El registro existente no se modificó.");
        this.existing = existing;
    }

    public Product existing() {
        return existing;
    }
}
