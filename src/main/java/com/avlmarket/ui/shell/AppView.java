package com.avlmarket.ui.shell;

import javafx.scene.Node;

/** Contenido intercambiable del área central del AppShell. */
public interface AppView {

    Node root();

    /** Se invoca cada vez que la vista pasa a ser la activa. */
    default void onShow() {
    }

    /** Se invoca cuando la vista deja de ser la activa. */
    default void onHide() {
    }
}
