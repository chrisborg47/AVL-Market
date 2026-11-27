package com.avlmarket.service;

/** Regla de negocio incumplida por una operación de inventario (RF-12). */
public class InventoryException extends RuntimeException {

    private final int code;

    protected InventoryException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** Código de producto afectado. */
    public int code() {
        return code;
    }
}
