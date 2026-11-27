package com.avlmarket.structure;

import com.avlmarket.model.Product;

/** Nodo interno, encapsulado por {@link AvlTree}. */
final class AvlNode {
    private Product product;
    private AvlNode left;
    private AvlNode right;
    private int height = 1;

    AvlNode(Product product) {
        this.product = product;
    }

    Product product() {
        return product;
    }

    void setProduct(Product product) {
        this.product = product;
    }

    AvlNode left() {
        return left;
    }

    void setLeft(AvlNode left) {
        this.left = left;
    }

    AvlNode right() {
        return right;
    }

    void setRight(AvlNode right) {
        this.right = right;
    }

    int height() {
        return height;
    }

    void setHeight(int height) {
        this.height = height;
    }
}
