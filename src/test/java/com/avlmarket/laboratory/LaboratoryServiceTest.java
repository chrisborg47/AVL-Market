package com.avlmarket.laboratory;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;
import com.avlmarket.service.InventoryStatistics;
import com.avlmarket.service.StatisticsService;
import com.avlmarket.structure.AvlNodeSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M07.5: laboratorio académico. Los valores esperados se afirman aquí sobre los campos obtenidos del
 * resultado (raíz, recorridos, métricas), no solo a través de las comprobaciones del propio escenario.
 */
class LaboratoryServiceTest {

    private final LaboratoryService laboratory = new LaboratoryService();

    static Stream<String> scenarioIds() {
        return new LaboratoryService().scenarios().stream().map(LaboratoryScenario::id);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("scenarioIds")
    void everyCatalogScenarioPassesWithRealChecks(String id) {
        LaboratoryResult result = laboratory.run(id);
        assertEquals(LaboratoryResult.Status.PASS, result.status(), () -> id + " falló: " + result.failedChecks());
        assertNull(result.error());
        assertTrue(result.checks().size() >= 8, "Cada escenario realiza comprobaciones significativas");
        assertEquals(result.checks().size(), result.passedChecks());
        assertTrue(result.durationNanos() > 0);
    }

    @Test
    void catalogCoversTheMandatoryAcademicCases() {
        List<String> cases = laboratory.scenarios().stream().map(LaboratoryScenario::testCase).toList();
        for (String required : List.of("CP-12", "CP-13", "CP-14", "CP-15", "CP-07", "CP-08", "CP-09", "CP-11",
                "CP-22", "CP-20")) {
            assertTrue(cases.stream().anyMatch(cp -> cp.contains(required)), "Falta " + required);
        }
        assertTrue(cases.stream().anyMatch(cp -> cp.contains("CP-02") && cp.contains("CP-05") && cp.contains("CP-06")));
    }

    @Test
    void fourRotationsProduceTheAcademicStructure() {
        record Expected(String id, long rotations) { }
        for (Expected expected : List.of(new Expected("ROT-LL", 1), new Expected("ROT-RR", 1),
                new Expected("ROT-LR", 2), new Expected("ROT-RL", 2))) {
            LaboratoryResult result = laboratory.run(expected.id());
            assertEquals(20, result.rootCode(), expected.id());
            assertEquals(10, result.snapshot().izquierdo().codigo());
            assertEquals(30, result.snapshot().derecho().codigo());
            assertEquals(2, result.height());
            assertEquals(3, result.nodeCount());
            assertEquals(expected.rotations(), result.rotations(), expected.id());
            assertEquals(List.of(10, 20, 30), result.inOrder());
            assertEquals(List.of(20, 10, 30), result.preOrder());
            assertEquals(List.of(10, 30, 20), result.postOrder());
            assertEquals(0, result.snapshot().factorBalance());
            // Verificación estructural después de cada una de las tres inserciones.
            assertEquals(3, result.checks().stream().filter(c -> c.description().startsWith("Integridad AVL tras insertar")).count());
        }
    }

    @Test
    void deletionScenariosMatchTheExpectedTrees() {
        LaboratoryResult leaf = laboratory.run("DEL-LEAF");
        assertEquals(List.of(20, 30), leaf.inOrder());
        assertEquals(20, leaf.rootCode());
        assertEquals(2, leaf.nodeCount());
        assertEquals(2, leaf.height());

        LaboratoryResult oneChild = laboratory.run("DEL-ONE");
        assertEquals(List.of(10, 20, 25), oneChild.inOrder());
        assertEquals(20, oneChild.rootCode());
        assertEquals(2, oneChild.height());

        LaboratoryResult twoChildren = laboratory.run("DEL-TWO");
        assertEquals(25, twoChildren.rootCode(), "Sucesor inorden en la raíz");
        assertEquals(List.of(10, 25, 30, 40), twoChildren.inOrder());
        assertEquals(4, twoChildren.nodeCount());
        assertEquals(3, twoChildren.height());
        assertTrue(twoChildren.checks().stream().anyMatch(c -> c.description().startsWith("Registro comercial completo")
                && c.passed() && c.actual().contains("Queso fresco 500 g") && c.actual().contains("2950.00")));

        LaboratoryResult missing = laboratory.run("DEL-MISSING");
        assertEquals(List.of(10, 20, 30), missing.inOrder());
        assertEquals(0, missing.rotations());

        LaboratoryResult rebalance = laboratory.run("DEL-REBALANCE");
        assertEquals(20, rebalance.rootCode());
        assertEquals(List.of(10, 20, 25, 30), rebalance.inOrder());
        assertEquals(4, rebalance.nodeCount());
        assertEquals(3, rebalance.height());
        assertEquals(1, rebalance.rotations(), "Inserciones sin rotación + 1 por la eliminación");
    }

    @Test
    void validationScenarioRejectsWithoutChangingTheTree() {
        LaboratoryResult result = laboratory.run("VALIDATION");
        long rejections = result.checks().stream().filter(c -> c.description().endsWith(" rechazado")).count();
        assertEquals(11, rejections, "10 entradas inválidas + actualización inválida");
        assertTrue(result.checks().stream().anyMatch(c -> c.description().startsWith("Código duplicado 20")
                && c.actual().equals("rechazado")), "El AVL rechaza el duplicado");
        assertTrue(result.checks().stream().filter(c -> c.description().endsWith(" rechazado")).allMatch(c -> c.actual().equals("rechazado")));
        assertEquals(List.of(10, 20, 30, 40), result.inOrder(), "Solo el producto agotado válido se agregó");
        assertTrue(result.log().stream().anyMatch(line -> line.contains("notación científica") && line.contains("rechazado")));
    }

    @Test
    void bulkLoadsReportRealProgressAndResults() {
        for (String id : List.of("BULK-ASC", "BULK-DESC")) {
            List<Long> progress = new ArrayList<>();
            LaboratoryResult result = laboratory.run(id, (done, total) -> {
                assertEquals(1_000, total);
                progress.add(done);
            });
            assertEquals(LaboratoryResult.Status.PASS, result.status(), () -> id + ": " + result.failedChecks());
            assertEquals(1_000, result.nodeCount());
            assertEquals(10, result.height());
            assertEquals(990, result.rotations());
            assertEquals(IntStream.rangeClosed(1, 1_000).boxed().toList(), result.inOrder());
            assertEquals(1_000L, progress.get(progress.size() - 1));
            for (int i = 1; i < progress.size(); i++) {
                assertTrue(progress.get(i) > progress.get(i - 1), "Progreso creciente");
            }
        }
    }

    @Test
    void everyRunStartsFromAnIndependentEmptyTree() {
        LaboratoryResult first = laboratory.run("ROT-LR");
        LaboratoryResult second = laboratory.run("ROT-LR");
        LaboratoryResult other = laboratory.run("ROT-RR");
        assertEquals(2, first.rotations());
        assertEquals(2, second.rotations(), "La repetición no acumula rotaciones de la ejecución anterior");
        assertEquals(1, other.rotations());
        assertEquals(first.snapshot(), second.snapshot());
        assertEquals(first.checks(), second.checks(), "Repetir produce exactamente las mismas comprobaciones");
    }

    @Test
    void wrongExpectationProducesFailAndKeepsTheRealValue() {
        LaboratoryScenario scenario = new LaboratoryScenario("TEST-FAIL", "—", "Expectativa incorrecta", "", "30, 20, 10",
                List.of(), "", LaboratoryScenario.Category.ROTATION);
        LaboratoryResult result = laboratory.run(new LaboratoryService.Definition(scenario, context -> {
            context.insertVerified(30, 20, 10);
            context.check("Raíz", "30", context.rootCode());          // deliberadamente incorrecto
            context.check("Altura", 2, context.tree().height());       // correcto
        }), null);
        assertEquals(LaboratoryResult.Status.FAIL, result.status());
        List<LaboratoryCheck> failed = result.failedChecks();
        assertEquals(1, failed.size());
        assertEquals("30", failed.get(0).expected());
        assertEquals("20", failed.get(0).actual(), "El valor obtenido se conserva; no se ajusta al esperado");
        assertEquals(20, result.rootCode());
    }

    @Test
    void unexpectedExceptionProducesErrorWithPartialChecks() {
        LaboratoryScenario scenario = new LaboratoryScenario("TEST-ERROR", "—", "Excepción", "", "", List.of(), "",
                LaboratoryScenario.Category.DELETION);
        LaboratoryResult result = laboratory.run(new LaboratoryService.Definition(scenario, context -> {
            context.insertVerified(1);
            throw new IllegalStateException("fallo simulado del escenario de prueba");
        }), null);
        assertEquals(LaboratoryResult.Status.ERROR, result.status());
        assertTrue(result.error().contains("IllegalStateException") && result.error().contains("fallo simulado"));
        assertFalse(result.checks().isEmpty(), "Se conservan las comprobaciones previas al error");
        assertTrue(result.log().stream().anyMatch(line -> line.startsWith("ERROR inesperado")));
        assertEquals(1, result.nodeCount());
    }

    @Test
    void scenarioWithoutChecksIsNeverPass() {
        LaboratoryScenario scenario = new LaboratoryScenario("TEST-EMPTY", "—", "Sin comprobaciones", "", "", List.of(), "",
                LaboratoryScenario.Category.ROTATION);
        LaboratoryResult result = laboratory.run(new LaboratoryService.Definition(scenario, context -> { }), null);
        assertEquals(LaboratoryResult.Status.FAIL, result.status());
    }

    @Test
    void checkPassesOnlyWhenTextsAreEqual() {
        assertTrue(LaboratoryCheck.of("x", 2, 2).passed());
        assertTrue(LaboratoryCheck.of("x", 990L, 990L).passed());
        assertFalse(LaboratoryCheck.of("x", "10, 20, 30", "10, 30, 20").passed());
        assertFalse(LaboratoryCheck.of("x", 1, 2).passed());
    }

    @Test
    void independentVerifierDetectsInconsistentSnapshots() {
        AvlNodeSnapshot valid = new AvlNodeSnapshot(20, 2, 0,
                new AvlNodeSnapshot(10, 1, 0, null, null), new AvlNodeSnapshot(30, 1, 0, null, null));
        assertTrue(IndependentVerifier.verify(valid).valid());
        assertEquals(3, IndependentVerifier.verify(valid).count());
        AvlNodeSnapshot wrongHeight = new AvlNodeSnapshot(20, 5, 0,
                new AvlNodeSnapshot(10, 1, 0, null, null), new AvlNodeSnapshot(30, 1, 0, null, null));
        assertFalse(IndependentVerifier.verify(wrongHeight).valid());
        AvlNodeSnapshot unordered = new AvlNodeSnapshot(20, 2, 0,
                new AvlNodeSnapshot(40, 1, 0, null, null), new AvlNodeSnapshot(30, 1, 0, null, null));
        assertFalse(IndependentVerifier.verify(unordered).valid());
        AvlNodeSnapshot chain = new AvlNodeSnapshot(10, 3, -2, null,
                new AvlNodeSnapshot(20, 2, -1, null, new AvlNodeSnapshot(30, 1, 0, null, null)));
        assertTrue(IndependentVerifier.verify(chain).problems().stream().anyMatch(p -> p.startsWith("Desbalance")));
        assertTrue(IndependentVerifier.verify(null).valid());
    }

    @Test
    void laboratoryNeverTouchesTheCommercialInventory() {
        InventoryService inventory = new InventoryService();
        StatisticsService statistics = new StatisticsService(inventory);
        for (int code : new int[] {30, 20, 10, 40, 50}) {
            inventory.register(new Product(code, "Comercial " + code, "Abarrotes", new BigDecimal("1250.50"), code % 3));
        }
        List<Product> products = inventory.productsInOrder();
        List<Product> preOrder = inventory.productsPreOrder();
        List<Product> postOrder = inventory.productsPostOrder();
        AvlNodeSnapshot snapshot = inventory.treeSnapshot().orElseThrow();
        int nodes = inventory.productCount();
        int height = inventory.treeHeight();
        long rotations = inventory.rotationCount();
        InventoryStatistics stats = statistics.current();
        int computations = statistics.computations();
        List<String> notifications = new ArrayList<>();
        inventory.addListener(change -> notifications.add(change.type().name()));

        for (LaboratoryScenario scenario : laboratory.scenarios()) {
            assertEquals(LaboratoryResult.Status.PASS, laboratory.run(scenario.id()).status());
        }

        assertEquals(products, inventory.productsInOrder());
        assertEquals(preOrder, inventory.productsPreOrder());
        assertEquals(postOrder, inventory.productsPostOrder());
        assertEquals(snapshot, inventory.treeSnapshot().orElseThrow());
        assertEquals(nodes, inventory.productCount());
        assertEquals(height, inventory.treeHeight());
        assertEquals(rotations, inventory.rotationCount());
        assertEquals(stats, statistics.current());
        assertEquals(computations, statistics.computations(), "Las estadísticas ni siquiera se recalculan");
        assertTrue(notifications.isEmpty(), "El laboratorio no produce notificaciones comerciales");
        assertTrue(inventory.findByCode(1).isEmpty() && inventory.findByCode(1000).isEmpty(),
                "Ningún producto de prueba llegó al inventario");
    }

    @Test
    void resultsAreImmutable() {
        LaboratoryResult result = laboratory.run("ROT-LL");
        assertNotNull(result.snapshot());
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> result.checks().clear());
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> result.inOrder().clear());
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> result.log().clear());
    }
}
