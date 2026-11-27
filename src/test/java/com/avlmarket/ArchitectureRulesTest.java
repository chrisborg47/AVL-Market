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
    private static final List<String> CORE_LAYERS = List.of("model", "validation", "structure", "service", "laboratory");

    private static List<Path> coreFiles() throws IOException {
        List<Path> files = new java.util.ArrayList<>();
        for (String layer : CORE_LAYERS) {
            files.addAll(javaFiles(MAIN.resolve(layer)));
        }
        return files;
    }

    private static List<Path> javaFiles(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of(); // la existencia de cada capa obligatoria se exige en expectedLayersExist
        }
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
    void domainValidationStructureAndServiceDoNotDependOnJavaFx() throws IOException {
        for (String layer : CORE_LAYERS) {
            for (Path file : javaFiles(MAIN.resolve(layer))) {
                assertFalse(read(file).contains("javafx"), "Dependencia JavaFX en " + file);
            }
        }
    }

    @Test
    void expectedLayersExist() {
        for (String layer : List.of("model", "validation", "structure", "service", "laboratory", "ui")) {
            assertTrue(Files.isDirectory(MAIN.resolve(layer)), "Falta el paquete " + layer);
        }
    }

    @Test
    void userInterfaceUsesTheServiceInsteadOfOwningAnInventoryTree() throws IOException {
        for (Path file : javaFiles(MAIN.resolve("ui"))) {
            String source = read(file);
            assertFalse(source.contains("new AvlTree"), "La interfaz no debe crear árboles de inventario: " + file);
            assertFalse(source.contains("import com.avlmarket.structure.AvlTree;"),
                    "La interfaz accede al inventario mediante InventoryService: " + file);
        }
    }

    @Test
    void moneyInUserInterfaceIsNeverConvertedToFloatingPoint() throws IOException {
        // La interfaz usa double para geometría (alturas, anchos). Lo prohibido es convertir importes:
        // parseo de texto a coma flotante y doubleValue()/floatValue() en líneas que tratan dinero.
        for (Path file : javaFiles(MAIN.resolve("ui"))) {
            String source = read(file);
            for (String forbidden : List.of("parseDouble", "parseFloat", "Double.valueOf(", "Float.valueOf(",
                    "new BigDecimal(0.", "String.format(\"%.2f")) {
                assertFalse(source.contains(forbidden), forbidden + " en " + file);
            }
            for (String line : source.split("\\R")) {
                boolean converts = line.contains("doubleValue()") || line.contains("floatValue()");
                boolean money = line.matches("(?i).*(precio|price|bigdecimal|valor|crc|amount).*");
                assertFalse(converts && money, "Conversión de importe a coma flotante en " + file + ": " + line.trim());
            }
        }
    }

    @Test
    void onlyTheServiceOwnsTheCommercialInventoryTree() throws IOException {
        // M07.5 (ampliación autorizada): además del único árbol comercial de InventoryService, solo el
        // contexto de ejecución del laboratorio crea árboles, aislados y propios de cada escenario.
        Path commercialOwner = Path.of("service", "InventoryService.java");
        Path laboratoryOwner = Path.of("laboratory", "ScenarioContext.java");
        long commercialOwners = 0;
        for (Path file : javaFiles(MAIN)) {
            String source = read(file);
            if (!source.contains("new AvlTree(")) {
                continue;
            }
            if (file.endsWith(commercialOwner)) {
                commercialOwners++;
            } else {
                assertTrue(file.endsWith(laboratoryOwner), "Árbol AVL creado fuera de InventoryService o del laboratorio: " + file);
            }
        }
        assertTrue(commercialOwners == 1, "Debe existir exactamente un AvlTree comercial en producción");
    }

    @Test
    void laboratoryTreesAreScenarioScopedAndIsolatedFromTheInventory() throws IOException {
        String context = read(MAIN.resolve(Path.of("laboratory", "ScenarioContext.java")));
        assertTrue(context.contains("private final AvlTree tree = new AvlTree();"),
                "Cada contexto de escenario crea su propio árbol (campo de instancia)");
        assertFalse(context.matches("(?s).*static[^;=]*AvlTree.*"), "Ningún árbol de laboratorio compartido (static)");
        for (Path file : javaFiles(MAIN.resolve("laboratory"))) {
            String source = read(file);
            assertFalse(source.contains("com.avlmarket.service") || source.contains("InventoryService")
                            || source.contains("StatisticsService"),
                    "El laboratorio no puede conocer el inventario comercial: " + file);
            assertFalse(source.contains("javafx"), "Laboratorio sin dependencias de JavaFX: " + file);
        }
    }

    @Test
    void productionHasNoPersistence() throws IOException {
        List<String> forbidden = List.of("FileOutputStream", "FileWriter", "Files.write", "Files.newBufferedWriter",
                "ObjectOutputStream", "java.util.prefs", "java.sql", "RandomAccessFile");
        for (Path file : javaFiles(MAIN)) {
            String source = read(file);
            for (String api : forbidden) {
                assertFalse(source.contains(api), "API de persistencia " + api + " en " + file);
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
        // Las capas de dominio y negocio no usan coma flotante en absoluto. La interfaz usa double solo
        // para geometría de JavaFX y se controla en moneyInUserInterfaceIsNeverConvertedToFloatingPoint.
        for (Path file : coreFiles()) {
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
