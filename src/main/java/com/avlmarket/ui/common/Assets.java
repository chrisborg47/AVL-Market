package com.avlmarket.ui.common;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cargador único de recursos gráficos desde el classpath ({@code /assets/...}).
 *
 * <p>Las imágenes se cargan de forma síncrona y a una resolución de 2x respecto del tamaño de
 * presentación (nitidez en pantallas con escalado). Un recurso inexistente o corrupto produce un
 * error inmediato en lugar de un hueco silencioso en la interfaz.</p>
 */
public final class Assets {

    private static final String ROOT = "/assets/";
    private static final String STYLESHEET = "/css/theme.css";
    private static final double OVERSAMPLE = 2.0;
    private static final Map<String, Image> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> LOADED = ConcurrentHashMap.newKeySet();

    private Assets() {
    }

    /** Ruta de un icono PNG del paquete: variante de color o blanca. */
    public static String iconPath(String name, boolean white) {
        return "icons/png/" + name + (white ? "-white" : "-color") + ".png";
    }

    public static ImageView icon(String name, boolean white, double size) {
        return view(iconPath(name, white), size, size);
    }

    /** Vista proporcional: la imagen cabe en el rectángulo indicado sin deformarse. */
    public static ImageView view(String path, double fitWidth, double fitHeight) {
        Image image = image(path, fitWidth * OVERSAMPLE, fitHeight * OVERSAMPLE);
        ImageView view = new ImageView(image);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        if (fitWidth > 0) {
            view.setFitWidth(fitWidth);
        }
        if (fitHeight > 0) {
            view.setFitHeight(fitHeight);
        }
        return view;
    }

    /**
     * Vista recortada a una región del propio asset, expresada en fracciones (0..1). Se usa para
     * omitir márgenes transparentes; no altera proporciones.
     */
    public static ImageView cropped(String path, double x0, double y0, double x1, double y1, double fitHeight) {
        double cropHeightFraction = y1 - y0;
        Image image = image(path, 0, fitHeight * OVERSAMPLE / cropHeightFraction);
        ImageView view = new ImageView(image);
        double w = image.getWidth();
        double h = image.getHeight();
        view.setViewport(new Rectangle2D(w * x0, h * y0, w * (x1 - x0), h * (y1 - y0)));
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitHeight(fitHeight);
        return view;
    }

    /** Imagen a resolución original (p. ej. icono de ventana). */
    public static Image original(String path) {
        return image(path, 0, 0);
    }

    public static String stylesheet() {
        URL url = Assets.class.getResource(STYLESHEET);
        if (url == null) {
            throw new IllegalStateException("No se encontró la hoja de estilos " + STYLESHEET);
        }
        return url.toExternalForm();
    }

    /** Rutas efectivamente cargadas durante la sesión (verificación de recursos). */
    public static List<String> loadedPaths() {
        return LOADED.stream().sorted().toList();
    }

    private static Image image(String path, double requestedWidth, double requestedHeight) {
        long w = Math.round(Math.max(0, requestedWidth));
        long h = Math.round(Math.max(0, requestedHeight));
        String key = path + "@" + w + "x" + h;
        return CACHE.computeIfAbsent(key, ignored -> load(path, w, h));
    }

    private static Image load(String path, double width, double height) {
        URL url = Assets.class.getResource(ROOT + path);
        if (url == null) {
            throw new IllegalStateException("Recurso gráfico inexistente: " + ROOT + path);
        }
        Image image = new Image(url.toExternalForm(), width, height, true, true, false);
        if (image.isError()) {
            throw new IllegalStateException("No se pudo cargar " + path, image.getException());
        }
        LOADED.add(path);
        return image;
    }
}
