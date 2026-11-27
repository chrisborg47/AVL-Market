package com.avlmarket.ui.shell;

/** Navegación aprobada, en su orden definitivo. */
public enum View {
    DASHBOARD("Dashboard", "home", "Resumen general del sistema"),
    INVENTORY("Inventario", "product", "Productos ordenados por código"),
    REGISTER("Registrar", "add", "Añade un nuevo producto al inventario"),
    SEARCH("Buscar", "search", "Consulta un producto por su código"),
    TREE("Árbol AVL", "tree", "Visualización del árbol y recorridos"),
    STATISTICS("Estadísticas", "stats", "Métricas del árbol y del inventario"),
    LABORATORY("Laboratorio", "lab", "Pruebas y demostración del árbol AVL");

    private final String title;
    private final String icon;
    private final String subtitle;

    View(String title, String icon, String subtitle) {
        this.title = title;
        this.icon = icon;
        this.subtitle = subtitle;
    }

    public String title() {
        return title;
    }

    public String icon() {
        return icon;
    }

    public String subtitle() {
        return subtitle;
    }

    /** Identificador estable del botón de navegación (p. ej. {@code nav-inventory}). */
    public String navId() {
        return "nav-" + name().toLowerCase();
    }
}
