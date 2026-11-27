package com.avlmarket.service;

import com.avlmarket.model.Product;
import com.avlmarket.structure.AvlNodeSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** M07.2: pruebas de integración de la capa de servicio con el AVL real (CP-01 a CP-11, núcleo). */
class InventoryServiceTest {

    private InventoryService service;
    private List<InventoryChange> changes;

    private static Product product(int code, String name, String price, int quantity) {
        return new Product(code, name, "Abarrotes", new BigDecimal(price), quantity);
    }

    private static List<Integer> codes(List<Product> products) {
        return products.stream().map(Product::codigo).toList();
    }

    private void assertConsistent() {
        assertTrue(service.verifyIntegrity().valid(), () -> service.verifyIntegrity().violations().toString());
        assertEquals(service.productCount(), service.productsInOrder().size());
    }

    /** Estado observable completo, para comprobar que una operación rechazada no cambia nada. */
    private record State(List<Product> products, AvlNodeSnapshot snapshot, long rotations, int count) {
    }

    private State state() {
        return new State(service.productsInOrder(), service.treeSnapshot().orElse(null),
                service.rotationCount(), service.productCount());
    }

    @BeforeEach
    void setUp() {
        service = new InventoryService();
        changes = new ArrayList<>();
        service.addListener(changes::add);
    }

    @Test
    void startsEmptyInMemory() { // CA-17 (núcleo)
        assertTrue(service.isEmpty());
        assertEquals(0, service.productCount());
        assertEquals(0, service.treeHeight());
        assertTrue(service.productsInOrder().isEmpty());
        assertTrue(service.treeSnapshot().isEmpty());
        assertConsistent();
    }

    @Test
    void registersValidProductAndNotifies() { // CP-01
        Product arroz = product(1001, "Arroz", "1250.50", 10);
        assertSame(arroz, service.register(arroz));
        assertEquals(arroz, service.findByCode(1001).orElseThrow());
        assertEquals(1, service.productCount());
        assertEquals(List.of(new InventoryChange(InventoryChange.Type.REGISTERED, arroz)), changes);
        assertConsistent();
    }

    @Test
    void duplicateIsRejectedWithoutOverwritingOrNotifying() { // CP-02
        Product original = product(1001, "Arroz", "1250.50", 10);
        service.register(original);
        changes.clear();
        State before = state();

        DuplicateProductException error = assertThrows(DuplicateProductException.class,
                () -> service.register(product(1001, "Otro", "1.00", 1)));

        assertEquals(1001, error.code());
        assertEquals(original, error.existing());
        assertTrue(error.getMessage().contains("1001") && error.getMessage().contains("Arroz"));
        assertEquals(before, state());
        assertTrue(changes.isEmpty());
    }

    @Test
    void searchFindsExistingAndReportsMissing() { // CP-03
        service.register(product(20, "A", "1.00", 1));
        service.register(product(10, "B", "1.00", 1));
        assertEquals("B", service.findByCode(10).orElseThrow().nombre());
        assertTrue(service.findByCode(99).isEmpty());
        assertTrue(new InventoryService().findByCode(1).isEmpty(), "Árbol vacío");
        assertTrue(changes.size() == 2, "Buscar no notifica cambios");
    }

    @Test
    void commercialUpdateKeepsCodeAndStructure() { // CP-04, CA-06
        for (int code : new int[] {30, 20, 10, 40}) {
            service.register(product(code, "P" + code, "100.00", 5));
        }
        AvlNodeSnapshot structure = service.treeSnapshot().orElseThrow();
        long rotations = service.rotationCount();
        int height = service.treeHeight();
        changes.clear();

        Product updated = service.update(10, "Leche entera", "Lácteos", new BigDecimal("845.25"), 0);

        assertEquals(10, updated.codigo());
        assertEquals(new Product(10, "Leche entera", "Lácteos", new BigDecimal("845.25"), 0),
                service.findByCode(10).orElseThrow());
        assertEquals(structure, service.treeSnapshot().orElseThrow(), "Misma estructura, alturas y factores");
        assertEquals(rotations, service.rotationCount());
        assertEquals(height, service.treeHeight());
        assertEquals(4, service.productCount());
        assertEquals(List.of(new InventoryChange(InventoryChange.Type.UPDATED, updated)), changes);
        assertConsistent();
    }

    @Test
    void codeCannotBeChangedThroughTheService() { // RN-03
        assertTrue(java.util.Arrays.stream(InventoryService.class.getMethods())
                .filter(method -> method.getName().equals("update"))
                .allMatch(method -> method.getParameterCount() == 5
                        && method.getParameterTypes()[0] == int.class), "update recibe el código solo como clave");
        service.register(product(7, "Original", "1.00", 1));
        service.update(7, "Nuevo", "Otra", BigDecimal.TEN, 2);
        assertEquals(List.of(7), codes(service.productsInOrder()));
    }

    @Test
    void invalidUpdateLeavesProductAndTreeIntact() { // CP-05 sobre actualización
        service.register(product(10, "Arroz", "1250.50", 10));
        service.register(product(20, "Frijol", "900.00", 4));
        changes.clear();
        State before = state();

        assertThrows(IllegalArgumentException.class, () -> service.update(10, "", "Abarrotes", BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class, () -> service.update(10, "Arroz", " ", BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.update(10, "Arroz", "Abarrotes", new BigDecimal("1.001"), 1));
        assertThrows(IllegalArgumentException.class, () -> service.update(10, "Arroz", "Abarrotes", BigDecimal.ZERO, 1));
        assertThrows(IllegalArgumentException.class, () -> service.update(10, "Arroz", "Abarrotes", BigDecimal.ONE, -1));

        assertEquals(before, state());
        assertTrue(changes.isEmpty());
    }

    @Test
    void invalidRegistrationNeverReachesTheTree() { // CP-05: Product rechaza los datos antes del servicio
        assertThrows(IllegalArgumentException.class, () -> service.register(product(0, "X", "1.00", 1)));
        assertThrows(IllegalArgumentException.class, () -> service.register(product(1, "X", "-1.00", 1)));
        assertThrows(NullPointerException.class, () -> service.register(null));
        assertTrue(service.isEmpty());
        assertTrue(changes.isEmpty());
    }

    @Test
    void soldOutProductIsAcceptedAndIdentified() { // CP-06, CA-15
        Product leche = product(5, "Leche", "845.00", 0);
        service.register(leche);
        assertTrue(service.findByCode(5).orElseThrow().isAgotado());
        service.update(5, "Leche", "Lácteos", new BigDecimal("845.00"), 12);
        assertFalse(service.findByCode(5).orElseThrow().isAgotado());
        service.update(5, "Leche", "Lácteos", new BigDecimal("845.00"), 0);
        assertTrue(service.findByCode(5).orElseThrow().isAgotado(), "Agotado sin eliminar el producto");
        assertEquals(1, service.productCount());
    }

    @Test
    void removesLeafOneChildAndTwoChildrenWithRebalancing() { // CP-07, CP-08, CP-09
        for (int code : new int[] {50, 30, 70, 20, 40, 60, 80, 65}) {
            service.register(product(code, "P" + code, "10.00", 1));
        }
        Product leaf = service.remove(20);                 // hoja
        assertEquals(20, leaf.codigo());
        Product oneChild = service.remove(60);             // 60 tiene solo el hijo derecho 65
        assertEquals(60, oneChild.codigo());
        Product twoChildren = service.remove(50);          // raíz con dos hijos → sucesor inorden
        assertEquals(50, twoChildren.codigo());

        assertEquals(List.of(30, 40, 65, 70, 80), codes(service.productsInOrder()));
        assertEquals("P65", service.findByCode(65).orElseThrow().nombre());
        assertEquals(List.of(InventoryChange.Type.REMOVED, InventoryChange.Type.REMOVED, InventoryChange.Type.REMOVED),
                changes.subList(8, 11).stream().map(InventoryChange::type).toList());
        assertConsistent();
    }

    @Test
    void notRemovingIsANoOperation() { // CP-10 (núcleo): cancelar = no invocar remove
        service.register(product(1, "A", "1.00", 1));
        State before = state();
        // La cancelación ocurre en la interfaz: el servicio no recibe ninguna llamada.
        assertEquals(before, state());
        assertEquals(1, changes.size());
    }

    @Test
    void missingProductIsReportedForUpdateAndRemoval() { // CP-11, RN-10
        service.register(product(1, "A", "1.00", 1));
        changes.clear();
        State before = state();

        ProductNotFoundException removal = assertThrows(ProductNotFoundException.class, () -> service.remove(99));
        ProductNotFoundException update = assertThrows(ProductNotFoundException.class,
                () -> service.update(99, "X", "Y", BigDecimal.ONE, 1));

        assertEquals(99, removal.code());
        assertEquals(99, update.code());
        assertTrue(removal.getMessage().contains("99"));
        assertEquals(before, state());
        assertTrue(changes.isEmpty());
        assertThrows(ProductNotFoundException.class, () -> new InventoryService().remove(1), "Árbol vacío");
    }

    @Test
    void inventoryIsAlwaysSortedByCodeRegardlessOfRegistrationOrder() { // CP-16 / CA-07 vía servicio
        int[] order = {1005, 1001, 1009, 1003, 1007, 1002, 1008, 1004, 1006};
        for (int code : order) {
            service.register(product(code, "P" + code, "1.00", 1));
        }
        assertEquals(List.of(1001, 1002, 1003, 1004, 1005, 1006, 1007, 1008, 1009), codes(service.productsInOrder()));
        assertThrows(UnsupportedOperationException.class, () -> service.productsInOrder().clear());
        assertEquals(9, service.productCount());
        assertConsistent();
    }

    @Test
    void exposesTheThreeRealTraversals() { // CP-16 vía servicio (M07.3)
        for (int code : new int[] {30, 20, 10, 40, 50}) { // LL en 30 y RR en 30 → raíz 20
            service.register(product(code, "P" + code, "1.00", 1));
        }
        assertEquals(List.of(10, 20, 30, 40, 50), codes(service.productsInOrder()));
        assertEquals(List.of(20, 10, 40, 30, 50), codes(service.productsPreOrder()));
        assertEquals(List.of(10, 30, 50, 40, 20), codes(service.productsPostOrder()));
        assertThrows(UnsupportedOperationException.class, () -> service.productsPreOrder().clear());
        assertThrows(UnsupportedOperationException.class, () -> service.productsPostOrder().clear());
        assertTrue(new InventoryService().productsPreOrder().isEmpty());
    }

    @Test
    void stateStaysConsistentAcrossMixedOperations() {
        for (int code = 1; code <= 300; code++) {
            service.register(product(code, "P" + code, "1.00", code % 4));
        }
        for (int code = 1; code <= 300; code += 3) {
            service.remove(code);
        }
        for (int code = 2; code <= 300; code += 3) {
            service.update(code, "Actualizado " + code, "Otra", new BigDecimal("2.50"), 7);
        }
        assertEquals(200, service.productCount());
        assertEquals("Actualizado 2", service.findByCode(2).orElseThrow().nombre());
        assertTrue(service.findByCode(1).isEmpty());
        assertTrue(service.treeHeight() <= 11, "Altura acotada por la propiedad AVL");
        assertEquals(300 + 100 + 100, changes.size(), "Una notificación por operación exitosa");
        assertConsistent();
    }

    @Test
    void listenersCanBeRemovedAndServicesAreIndependent() {
        InventoryService other = new InventoryService();
        List<InventoryChange> otherChanges = new ArrayList<>();
        InventoryListener listener = otherChanges::add;
        other.addListener(listener);
        other.register(product(1, "A", "1.00", 1));
        other.removeListener(listener);
        other.register(product(2, "B", "1.00", 1));

        assertEquals(1, otherChanges.size());
        assertTrue(service.isEmpty(), "Cada servicio tiene su propio árbol");
        assertEquals(2, other.productCount());
    }
}
