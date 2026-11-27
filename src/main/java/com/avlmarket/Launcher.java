package com.avlmarket;

import com.avlmarket.ui.AvlMarketApp;
import javafx.application.Application;

/**
 * Lanzador para ejecutar desde un IDE o un classpath plano: una clase principal que no extiende
 * {@link Application} evita el error "JavaFX runtime components are missing" fuera del module path.
 * La ejecución recomendada es {@code .\mvnw.cmd javafx:run}.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(AvlMarketApp.class, args);
    }
}
