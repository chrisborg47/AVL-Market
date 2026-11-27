package com.avlmarket.laboratory;

import com.avlmarket.model.Product;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.structure.AvlTree;
import com.avlmarket.structure.AvlVerificationResult;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Contexto de una ejecución: un {@link AvlTree} nuevo, propio y aislado (nunca el inventario
 * comercial), las comprobaciones registradas y la bitácora de operaciones. Las operaciones delegan en
 * el AVL real; el laboratorio no reimplementa el algoritmo.
 */
public final class ScenarioContext {

    /** Progreso real de escenarios largos (pasos realizados de un total). */
    @FunctionalInterface
    public interface Progress {
        void update(long done, long total);
    }

    private final AvlTree tree = new AvlTree();
    private final List<LaboratoryCheck> checks = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private final Progress progress;

    ScenarioContext(Progress progress) {
        this.progress = progress == null ? (done, total) -> { } : progress;
    }

    public AvlTree tree() {
        return tree;
    }

    /** Producto de prueba del laboratorio (no pertenece al inventario comercial). */
    public static Product product(int code) {
        return new Product(code, "Producto de prueba " + code, "Laboratorio", new BigDecimal("1.00"), 1);
    }

    /** Inserta cada código y verifica la estructura completa después de cada inserción. */
    public void insertVerified(int... codes) {
        for (int code : codes) {
            boolean inserted = tree.insert(product(code));
            log("Insertar " + code + (inserted ? "" : " (rechazado)"));
            check("Inserción de " + code + " aceptada", "sí", inserted ? "sí" : "no");
            verifyStructure("tras insertar " + code);
        }
    }

    public void insertVerified(Product product) {
        boolean inserted = tree.insert(product);
        log("Insertar " + product.codigo() + " · " + product.nombre() + (inserted ? "" : " (rechazado)"));
        check("Inserción de " + product.codigo() + " aceptada", "sí", inserted ? "sí" : "no");
        verifyStructure("tras insertar " + product.codigo());
    }

    /** Elimina y verifica la estructura; {@code expectRemoved} es el resultado esperado del AVL. */
    public void removeVerified(int code, boolean expectRemoved) {
        boolean removed = tree.remove(code);
        log("Eliminar " + code + (removed ? "" : " (no existe)"));
        check("Eliminación de " + code + (expectRemoved ? " realizada" : " rechazada (inexistente)"),
                expectRemoved ? "sí" : "no", removed ? "sí" : "no");
        verifyStructure("tras eliminar " + code);
    }

    /**
     * Verificación integral de producción ({@code verifyIntegrity}) y, de forma independiente, recálculo
     * de alturas, factores y orden a partir del snapshot.
     */
    public void verifyStructure(String moment) {
        AvlVerificationResult result = tree.verifyIntegrity();
        check("Integridad AVL " + moment, "válida",
                result.valid() ? "válida" : "inválida: " + String.join("; ", result.violations()));
        IndependentVerifier.Report report = IndependentVerifier.verify(tree.rootSnapshot().orElse(null));
        check("Alturas, FB y orden recalculados " + moment, "correctos",
                report.valid() ? "correctos" : String.join("; ", report.problems()));
    }

    /** Comprobaciones finales de las cinco propiedades del contrato de verificación. */
    public void verifyAllProperties() {
        AvlVerificationResult result = tree.verifyIntegrity();
        check("Orden global estricto", "sí", yes(result.ordered()));
        check("Claves únicas", "sí", yes(result.unique()));
        check("Alturas almacenadas correctas", "sí", yes(result.heightsCorrect()));
        check("Factores de balance en {−1, 0, +1}", "sí", yes(result.balancesValid()));
        check("Conteo almacenado = conteo calculado", "sí", yes(result.countConsistent()));
    }

    public void check(String description, Object expected, Object actual) {
        checks.add(LaboratoryCheck.of(description, expected, actual));
    }

    /** Registra una comprobación agregada (p. ej. contadores de la carga masiva). */
    public void add(LaboratoryCheck check) {
        checks.add(check);
    }

    public void log(String operation) {
        log.add(operation);
    }

    public void progress(long done, long total) {
        progress.update(done, total);
    }

    public String inOrder() {
        return join(tree.inOrder());
    }

    public String preOrder() {
        return join(tree.preOrder());
    }

    public String postOrder() {
        return join(tree.postOrder());
    }

    /** Factores de balance de todos los nodos en preorden, p. ej. "20:0, 10:0, 30:0". */
    public String balanceFactors() {
        List<String> parts = new ArrayList<>();
        collect(tree.rootSnapshot().orElse(null), parts);
        return String.join(", ", parts);
    }

    public String rootCode() {
        return tree.rootSnapshot().map(node -> String.valueOf(node.codigo())).orElse("—");
    }

    public String leftChild() {
        return tree.rootSnapshot().map(AvlNodeSnapshot::izquierdo).map(node -> String.valueOf(node.codigo())).orElse("—");
    }

    public String rightChild() {
        return tree.rootSnapshot().map(AvlNodeSnapshot::derecho).map(node -> String.valueOf(node.codigo())).orElse("—");
    }

    List<LaboratoryCheck> checks() {
        return checks;
    }

    List<String> log() {
        return log;
    }

    static String join(List<Product> products) {
        return products.stream().map(product -> String.valueOf(product.codigo())).collect(Collectors.joining(", "));
    }

    private static String yes(boolean value) {
        return value ? "sí" : "no";
    }

    private static void collect(AvlNodeSnapshot node, List<String> parts) {
        if (node == null) {
            return;
        }
        parts.add(node.codigo() + ":" + node.factorBalance());
        collect(node.izquierdo(), parts);
        collect(node.derecho(), parts);
    }
}
