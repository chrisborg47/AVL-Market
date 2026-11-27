package com.avlmarket.ui.evidence;

import com.avlmarket.ui.AvlMarketApp;
import com.avlmarket.ui.common.Assets;
import com.avlmarket.ui.shell.AppShell;
import com.avlmarket.ui.shell.Sidebar;
import com.avlmarket.ui.shell.View;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Evidencias de M07.1: abre el AppShell real, navega por las siete vistas usando los botones del
 * sidebar, comprueba la navegación activa y la estabilidad del sidebar, redimensiona la ventana y
 * guarda capturas en {@code docs/evidencias/m07.1/}.
 */
public final class M071ShellEvidence {

    private M071ShellEvidence() {
    }

    public static void main(String[] args) throws Exception {
        FxDriver driver = new FxDriver(Path.of("docs", "evidencias", "m07.1"));
        AppShell shell = driver.fx(() -> AvlMarketApp.createShell(new com.avlmarket.service.InventoryService()));
        Stage stage = driver.fx(() -> {
            Stage window = new Stage();
            Scene scene = AvlMarketApp.createScene(shell, AvlMarketApp.PREFERRED_WIDTH, AvlMarketApp.PREFERRED_HEIGHT);
            window.setTitle(AvlMarketApp.TITLE);
            window.getIcons().add(Assets.original("branding/app-mark.png"));
            window.setScene(scene);
            window.show();
            return window;
        });
        driver.scene(stage.getScene());
        driver.settle(900);

        Sidebar sidebar = shell.sidebar();
        driver.check("SHELL-01", driver.fx(() -> shell.current() == View.DASHBOARD), "La vista inicial es Dashboard");

        int index = 1;
        for (View view : View.values()) {
            driver.click(view.navId());
            driver.settle(300);
            boolean active = driver.fx(() -> {
                long activeCount = java.util.Arrays.stream(View.values())
                        .filter(v -> sidebar.button(v).getStyleClass().contains("active")).count();
                return shell.current() == view && activeCount == 1
                        && sidebar.button(view).getStyleClass().contains("active");
            });
            driver.check("NAV-" + index, active, "'" + view.title() + "' es la única opción activa");
            Label chip = driver.node("header-module");
            driver.check("HDR-" + index, driver.fx(() -> chip.getText().equals(view.title())),
                    "El encabezado identifica el módulo " + view.title());
            boolean sameSidebar = driver.fx(() -> driver.scene().lookup("#sidebar") == sidebar
                    && sidebar.getWidth() == Sidebar.WIDTH);
            driver.check("SIDE-" + index, sameSidebar, "Misma instancia de sidebar y ancho " + Sidebar.WIDTH);
            driver.capture(String.format("%02d-%s.png", index, view.name().toLowerCase()));
            index++;
        }

        Button activeColorProbe = sidebar.button(View.LABORATORY);
        driver.check("NAV-COLOR", driver.fx(() -> activeColorProbe.getBackground() != null
                        && activeColorProbe.getBackground().getFills().get(0).getFill().toString().startsWith("0x008d91")),
                "El indicador activo usa #008D91");

        driver.click(View.DASHBOARD.navId());
        driver.fxRun(() -> {
            stage.setWidth(AvlMarketApp.MIN_WIDTH);
            stage.setHeight(AvlMarketApp.MIN_HEIGHT);
        });
        driver.settle(600);
        driver.check("RESIZE-MIN", driver.fx(() -> sidebar.getWidth() == Sidebar.WIDTH
                        && driver.scene().getWidth() <= AvlMarketApp.MIN_WIDTH),
                "Tamaño mínimo: el sidebar conserva su ancho y el contenido se adapta");
        driver.capture("08-redimension-minima.png");

        driver.fxRun(() -> {
            stage.setWidth(1680);
            stage.setHeight(1050);
        });
        driver.settle(600);
        driver.capture("09-redimension-amplia.png");

        driver.record("");
        driver.record("Recursos gráficos cargados desde el classpath:");
        Assets.loadedPaths().forEach(path -> driver.record("  " + path));

        String header = "AVL Market — Evidencia M07.1 (AppShell). Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " | Java " + System.getProperty("java.version")
                + " | JavaFX " + System.getProperty("javafx.runtime.version");
        driver.writeLog("verificacion-m07.1.txt", header);
        FxDriver.exit(driver.failures() == 0 ? 0 : 1);
    }
}
