package com.avlmarket.ui.evidence;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Utilidad de pruebas gráficas: ejecuta acciones en el hilo de JavaFX sobre la aplicación real,
 * interactúa con sus controles (texto y {@code fire()} de botones) y guarda capturas de la escena
 * renderizada. No forma parte de la aplicación entregada ni de la suite de Surefire.
 */
final class FxDriver {

    private final Path outputDir;
    private final List<String> log = new ArrayList<>();
    private int failures;
    private Scene scene;

    FxDriver(Path outputDir) throws IOException {
        // -Devidence.dir=... permite repetir un generador (regresión) sin sobrescribir las evidencias históricas.
        String override = System.getProperty("evidence.dir");
        this.outputDir = override == null ? outputDir : Path.of(override);
        Files.createDirectories(this.outputDir);
        // Un error inesperado del generador termina la JVM con código 2 en lugar de dejarla colgada
        // (el hilo de JavaFX la mantendría viva).
        Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            System.out.println("FAIL GENERADOR — excepción no controlada: " + error);
            Platform.exit();
            System.exit(2);
        });
        Platform.setImplicitExit(false);
        CompletableFuture<Void> started = new CompletableFuture<>();
        Platform.startup(() -> started.complete(null));
        started.join();
    }

    void scene(Scene scene) {
        this.scene = scene;
    }

    Scene scene() {
        return scene;
    }

    <T> T fx(Callable<T> action) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        });
        try {
            return result.get(20, TimeUnit.SECONDS);
        } catch (Exception error) {
            throw new IllegalStateException("Fallo en el hilo de JavaFX", error);
        }
    }

    void fxRun(Runnable action) {
        fx(() -> {
            action.run();
            return null;
        });
    }

    /** Espera a que JavaFX procese pulsos de diseño y renderizado. */
    void settle(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        fxRun(() -> { });
    }

    @SuppressWarnings("unchecked")
    <T extends Node> T node(String id) {
        return fx(() -> {
            Node found = scene.lookup("#" + id);
            if (found == null) {
                throw new IllegalStateException("No existe el nodo #" + id);
            }
            return (T) found;
        });
    }

    boolean exists(String id) {
        return fx(() -> {
            Node found = scene.lookup("#" + id);
            return found != null && found.isVisible();
        });
    }

    void type(String id, String text) {
        TextInputControl field = node(id);
        fxRun(() -> {
            field.requestFocus();
            field.setText(text);
        });
    }

    void click(String id) {
        ButtonBase button = node(id);
        fxRun(button::fire);
        settle(250);
    }

    void capture(String fileName) {
        WritableImage image = fx(() -> scene.snapshot(null));
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        buffered.setRGB(0, 0, width, height, pixels, 0, width);
        try {
            ImageIO.write(buffered, "png", outputDir.resolve(fileName).toFile());
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
        record("CAPTURA " + fileName + " (" + width + "x" + height + ")");
    }

    void check(String id, boolean condition, String description) {
        String line = (condition ? "PASS " : "FAIL ") + id + " — " + description;
        if (!condition) {
            failures++;
        }
        record(line);
    }

    void record(String line) {
        log.add(line);
        System.out.println(line);
    }

    int failures() {
        return failures;
    }

    void writeLog(String fileName, String header) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(header);
        lines.add("");
        lines.addAll(log);
        lines.add("");
        lines.add("Resultado: " + (failures == 0 ? "todas las comprobaciones PASS" : failures + " comprobaciones FAIL"));
        Files.write(outputDir.resolve(fileName), lines, StandardCharsets.UTF_8);
    }

    static void exit(int code) {
        PrintStream out = System.out;
        out.flush();
        Platform.exit();
        System.exit(code);
    }
}
