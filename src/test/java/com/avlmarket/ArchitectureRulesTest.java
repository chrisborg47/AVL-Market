package com.avlmarket;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CP-24 (revisión estática automatizada, parcial): reglas de arquitectura sobre el código de
 * producción. Maven ejecuta las pruebas desde la raíz del proyecto.
 */
class ArchitectureRulesTest {

    private static final Path MAIN = Path.of("src", "main", "java", "com", "avlmarket");

    private static List<Path> javaFiles(Path directory) throws IOException {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test
    void productionSourcesAreReachable() {
        assertTrue(Files.isDirectory(MAIN), "Ejecutar desde la raíz del proyecto: " + MAIN.toAbsolutePath());
    }

    @Test
    void domainValidationAndStructureDoNotDependOnJavaFx() throws IOException {
        for (String layer : List.of("model", "validation", "structure")) {
            for (Path file : javaFiles(MAIN.resolve(layer))) {
                assertFalse(read(file).contains("javafx"), "Dependencia JavaFX en " + file);
            }
        }
    }

    @Test
    void productionDoesNotUseLibraryOrderedStructuresAsAvlSubstitute() throws IOException {
        List<String> forbidden = List.of("TreeMap", "TreeSet", "ConcurrentSkipList", "NavigableMap",
                "NavigableSet", "SortedMap", "SortedSet");
        for (Path file : javaFiles(MAIN)) {
            String source = read(file);
            for (String type : forbidden) {
                assertFalse(source.contains(type), type + " en producción: " + file);
            }
        }
    }

    @Test
    void moneyIsNeverRepresentedWithFloatingPoint() throws IOException {
        for (Path file : javaFiles(MAIN)) {
            String source = read(file);
            assertFalse(source.matches("(?s).*\\b(double|float|Double|Float)\\b.*"),
                    "Tipo de coma flotante en " + file);
        }
    }

    @Test
    void avlNodeStaysPackagePrivate() {
        String node = read(MAIN.resolve(Path.of("structure", "AvlNode.java")));
        assertTrue(node.contains("\nfinal class AvlNode"), "AvlNode debe seguir siendo de paquete");
    }
}
