package com.avlmarket.ui.shell;

import com.avlmarket.ui.common.Modals;
import com.avlmarket.ui.common.Toasts;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Estructura principal única: encabezado, sidebar y área central intercambiable, más las capas de
 * notificaciones y diálogos modales. La ventana, el encabezado y el sidebar se conservan durante
 * toda la sesión; solo cambia el contenido central.
 */
public final class AppShell extends StackPane {

    private final AppHeader header = new AppHeader();
    private final Sidebar sidebar = new Sidebar(this::navigate);
    private final StackPane content = new StackPane();
    private final Toasts toasts = new Toasts();
    private final Modals modals = new Modals();
    private final Map<View, Supplier<AppView>> factories = new EnumMap<>(View.class);
    private final Map<View, AppView> views = new EnumMap<>(View.class);
    private View current;

    public AppShell() {
        setId("app-root");
        content.getStyleClass().add("content-area");
        content.setId("content-area");
        BorderPane layout = new BorderPane();
        layout.setTop(header);
        layout.setLeft(sidebar);
        // La barra de resultados ocupa su propio espacio bajo el contenido: no se superpone a nada.
        VBox center = new VBox(content, toasts.layer());
        VBox.setVgrow(content, Priority.ALWAYS);
        layout.setCenter(center);
        getChildren().addAll(layout, modals.layer());
    }

    /** Registra la fábrica de una vista; se crea una sola vez, la primera vez que se muestra. */
    public void register(View view, Supplier<AppView> factory) {
        factories.put(view, Objects.requireNonNull(factory));
    }

    public void navigate(View target) {
        if (modals.isOpen()) {
            return;
        }
        Supplier<AppView> factory = factories.get(target);
        if (factory == null) {
            throw new IllegalStateException("Vista no registrada: " + target);
        }
        AppView view = views.computeIfAbsent(target, ignored -> factory.get());
        if (current != null && current != target) {
            views.get(current).onHide();
        }
        content.getChildren().setAll(view.root());
        current = target;
        sidebar.setActive(target);
        header.setModule(target);
        view.onShow();
    }

    public View current() {
        return current;
    }

    /** Vista ya creada (para verificaciones); vacío si todavía no se ha mostrado. */
    public java.util.Optional<AppView> view(View view) {
        return java.util.Optional.ofNullable(views.get(view));
    }

    public Sidebar sidebar() {
        return sidebar;
    }

    public AppHeader header() {
        return header;
    }

    public Toasts toasts() {
        return toasts;
    }

    public Modals modals() {
        return modals;
    }
}
