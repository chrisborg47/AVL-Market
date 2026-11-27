package com.avlmarket.model;

import com.avlmarket.validation.ProductValidator;

import java.math.BigDecimal;

/** Producto inmutable identificado por un código numérico que nunca cambia. */
public record Product(int codigo, String nombre, String categoria, BigDecimal precio, int cantidad) {

    public Product {
        ProductValidator.validateProduct(codigo, nombre, categoria, precio, cantidad);
        nombre = nombre.trim();
        categoria = categoria.trim();
    }

    public boolean isAgotado() {
        return cantidad == 0;
    }

    public BigDecimal valorExistencias() {
        return precio.multiply(BigDecimal.valueOf(cantidad));
    }

    public Product actualizarComercialmente(String nuevoNombre, String nuevaCategoria,
                                             BigDecimal nuevoPrecio, int nuevaCantidad) {
        return new Product(codigo, nuevoNombre, nuevaCategoria, nuevoPrecio, nuevaCantidad);
    }
}
