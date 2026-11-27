package com.avlmarket.ui;

import com.avlmarket.service.InventoryService;
import com.avlmarket.service.StatisticsService;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.tree.TreeVisualizerView;
import com.avlmarket.ui.view.InventoryView;
import com.avlmarket.ui.view.ProductActions;
import com.avlmarket.ui.view.RegisterView;
import com.avlmarket.ui.view.SearchView;
import com.avlmarket.ui.view.StatisticsView;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.View;
import com.avlmarket.ui.view.DashboardView;
import com.avlmarket.ui.view.PendingModuleView;
import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.List;

/** Punto de entrada JavaFX: compone el AppShell único y abre la ventana principal. */
public final class AvlMarketApp extends Application {

    public static final String TITLE = "AVL Market — Sistema de Inventario de Supermercado (Árbol AVL)";
    public static final double PREFERRED_WIDTH = 1440;
    public static final double PREFERRED_HEIGHT = 900;
    public static final double MIN_WIDTH = 1100;
    public static final double MIN_HEIGHT = 700;

    @Override
    public void start(Stage stage) {
        // Una sola instancia del servicio (y por tanto un solo AVL) compartida por todas las vistas.
        AppShell shell = createShell(new InventoryService());
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double width = Math.min(PREFERRED_WIDTH, screen.getWidth() - 40);
        double height = Math.min(PREFERRED_HEIGHT, screen.getHeight() - 40);

        stage.setTitle(TITLE);
        stage.getIcons().setAll(windowIcons());
        stage.setScene(createScene(shell, width, height));
        stage.setMinWidth(Math.min(MIN_WIDTH, screen.getWidth()));
        stage.setMinHeight(Math.min(MIN_HEIGHT, screen.getHeight()));
        stage.centerOnScreen();
        stage.show();
    }

    /** Composición de la aplicación; también la usa el generador de evidencias en pruebas. */
    public static AppShell createShell(InventoryService service) {
        AppShell shell = new AppShell();
        // Se crea antes que las vistas: su oyente marca la caché como desactualizada antes de que
        // Dashboard y Estadísticas consulten los indicadores.
        StatisticsService statistics = new StatisticsService(service);
        ProductActions actions = new ProductActions(shell, service);
        shell.register(View.DASHBOARD, () -> new DashboardView(shell, service, statistics));
        shell.register(View.INVENTORY, () -> new InventoryView(shell, service, actions));
        shell.register(View.REGISTER, () -> new RegisterView(shell, service));
        shell.register(View.SEARCH, () -> new SearchView(shell, service, actions));
        shell.register(View.TREE, () -> new TreeVisualizerView(shell, service));
        shell.register(View.STATISTICS, () -> new StatisticsView(service, statistics));
        shell.register(View.LABORATORY, () -> new PendingModuleView(View.LABORATORY, "M07.5",
                List.of("Escenarios LL, RR, LR y RL sobre árboles independientes",
                        "Eliminaciones, validaciones y carga de 1.000 códigos con PASS/FAIL calculado")));
        shell.navigate(View.DASHBOARD);
        return shell;
    }

    public static Scene createScene(AppShell shell, double width, double height) {
        Scene scene = new Scene(shell, width, height);
        scene.getStylesheets().add(Assets.stylesheet());
        return scene;
    }

    private static List<Image> windowIcons() {
        return List.of(Assets.original("branding/app-mark.png"));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
