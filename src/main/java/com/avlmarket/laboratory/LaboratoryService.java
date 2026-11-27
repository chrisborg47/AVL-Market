package com.avlmarket.laboratory;

import com.avlmarket.model.Product;
import com.avlmarket.structure.AvlNodeSnapshot;
import com.avlmarket.structure.AvlTree;
import com.avlmarket.validation.ProductValidator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Laboratorio académico (CU-07 y casos CP-07 a CP-22): ejecuta escenarios reales sobre árboles AVL
 * nuevos e independientes. No depende de JavaFX ni conoce el inventario comercial: cada ejecución crea
 * su propio {@link AvlTree} dentro de un {@link ScenarioContext}, que se descarta al terminar.
 *
 * <p>Los valores esperados se escriben como literales en cada escenario (derivados del enunciado y de
 * los informes M06.2/M06.3); los obtenidos se leen del AVL real. El estado PASS/FAIL se calcula en
 * {@link LaboratoryResult#status()}.</p>
 */
public final class LaboratoryService {

    /** Cuerpo ejecutable de un escenario. */
    @FunctionalInterface
    public interface ScenarioBody {
        void run(ScenarioContext context) throws Exception;
    }

    /** Escenario con sus metadatos y su cuerpo. */
    public record Definition(LaboratoryScenario scenario, ScenarioBody body) {
    }

    private static final int BULK_SIZE = 1_000;
    private final List<Definition> catalog = buildCatalog();

    public List<LaboratoryScenario> scenarios() {
        return catalog.stream().map(Definition::scenario).toList();
    }

    public Optional<LaboratoryScenario> scenario(String id) {
        return catalog.stream().map(Definition::scenario).filter(scenario -> scenario.id().equals(id)).findFirst();
    }

    public LaboratoryResult run(String id) {
        return run(id, null);
    }

    public LaboratoryResult run(String id, ScenarioContext.Progress progress) {
        Definition definition = catalog.stream().filter(d -> d.scenario().id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Escenario inexistente: " + id));
        return run(definition, progress);
    }

    /**
     * Ejecuta un escenario en un árbol nuevo. Una excepción inesperada no se oculta: produce un resultado
     * {@code ERROR} con el mensaje y conserva las comprobaciones realizadas hasta ese momento.
     */
    public LaboratoryResult run(Definition definition, ScenarioContext.Progress progress) {
        ScenarioContext context = new ScenarioContext(progress);
        String error = null;
        long start = System.nanoTime();
        try {
            definition.body().run(context);
        } catch (Exception | AssertionError unexpected) {
            error = unexpected.getClass().getSimpleName() + ": " + unexpected.getMessage();
            context.log("ERROR inesperado — " + error);
        }
        long duration = System.nanoTime() - start;
        AvlTree tree = context.tree();
        return new LaboratoryResult(definition.scenario(), context.checks(), context.log(),
                tree.rootSnapshot().orElse(null), tree.nodeCount(), tree.height(), tree.rotationCount(),
                codes(tree.inOrder()), codes(tree.preOrder()), codes(tree.postOrder()), duration, error);
    }

    private static List<Integer> codes(List<Product> products) {
        return products.stream().map(Product::codigo).toList();
    }

    // ------------------------------------------------------------------------------------- catálogo

    private static List<Definition> buildCatalog() {
        List<Definition> list = new ArrayList<>();
        list.add(rotation("ROT-LL", "CP-12", "Rotación LL", "Desbalance izquierda-izquierda: una rotación simple a la derecha.",
                new int[] {30, 20, 10}, 1));
        list.add(rotation("ROT-RR", "CP-13", "Rotación RR", "Desbalance derecha-derecha: una rotación simple a la izquierda.",
                new int[] {10, 20, 30}, 1));
        list.add(rotation("ROT-LR", "CP-14", "Rotación LR", "Desbalance izquierda-derecha: rotación izquierda sobre el hijo y derecha sobre el nodo.",
                new int[] {30, 10, 20}, 2));
        list.add(rotation("ROT-RL", "CP-15", "Rotación RL", "Desbalance derecha-izquierda: rotación derecha sobre el hijo e izquierda sobre el nodo.",
                new int[] {10, 30, 20}, 2));
        list.add(deleteLeaf());
        list.add(deleteOneChild());
        list.add(deleteTwoChildren());
        list.add(deleteMissing());
        list.add(deleteRebalance());
        list.add(validations());
        list.add(bulk("BULK-ASC", "Carga ascendente (1.000)", 1, BULK_SIZE));
        list.add(bulk("BULK-DESC", "Carga descendente (1.000)", BULK_SIZE, 1));
        return List.copyOf(list);
    }

    private static Definition rotation(String id, String cp, String title, String description, int[] sequence,
                                       long rotations) {
        String input = join(sequence);
        LaboratoryScenario scenario = new LaboratoryScenario(id, cp, title, description, input,
                List.of("Crear un árbol AVL vacío e independiente", "Insertar " + input + " (verificando tras cada inserción)",
                        "Comprobar estructura, recorridos y propiedades"),
                "Raíz 20 (10, 30) · altura 2 · 3 nodos · FB 0 en todos · " + rotations
                        + (rotations == 1 ? " rotación elemental" : " rotaciones elementales"),
                LaboratoryScenario.Category.ROTATION);
        return new Definition(scenario, context -> {
            context.insertVerified(sequence);
            AvlTree tree = context.tree();
            context.check("Raíz", "20", context.rootCode());
            context.check("Hijo izquierdo de la raíz", "10", context.leftChild());
            context.check("Hijo derecho de la raíz", "30", context.rightChild());
            context.check("Altura", 2, tree.height());
            context.check("Nodos", 3, tree.nodeCount());
            context.check("Rotaciones elementales", rotations, tree.rotationCount());
            context.check("Factores de balance (preorden)", "20:0, 10:0, 30:0", context.balanceFactors());
            context.check("Inorden", "10, 20, 30", context.inOrder());
            context.check("Preorden", "20, 10, 30", context.preOrder());
            context.check("Postorden", "10, 30, 20", context.postOrder());
            context.verifyAllProperties();
        });
    }

    private static Definition deleteLeaf() {
        LaboratoryScenario scenario = new LaboratoryScenario("DEL-LEAF", "CP-07", "Eliminación de hoja",
                "Elimina un nodo sin hijos; el árbol conserva orden y balance.", "20, 10, 30 · eliminar 10",
                List.of("Insertar 20, 10, 30", "Eliminar 10 (hoja)", "Comprobar estructura"),
                "Inorden 20, 30 · raíz 20 · 2 nodos · altura 2", LaboratoryScenario.Category.DELETION);
        return new Definition(scenario, context -> {
            context.insertVerified(20, 10, 30);
            context.removeVerified(10, true);
            context.check("Inorden", "20, 30", context.inOrder());
            context.check("Raíz", "20", context.rootCode());
            context.check("Nodos", 2, context.tree().nodeCount());
            context.check("Altura", 2, context.tree().height());
            context.check("10 ya no se encuentra", "no", context.tree().findByCode(10).isPresent() ? "sí" : "no");
            context.verifyAllProperties();
        });
    }

    private static Definition deleteOneChild() {
        LaboratoryScenario scenario = new LaboratoryScenario("DEL-ONE", "CP-08", "Eliminación con un hijo",
                "Elimina un nodo con un único hijo; el hijo ocupa su lugar.", "20, 10, 30, 25 · eliminar 30",
                List.of("Insertar 20, 10, 30, 25", "Eliminar 30 (hijo izquierdo 25)", "Comprobar estructura"),
                "Inorden 10, 20, 25 · raíz 20 · 3 nodos · altura 2", LaboratoryScenario.Category.DELETION);
        return new Definition(scenario, context -> {
            context.insertVerified(20, 10, 30, 25);
            context.removeVerified(30, true);
            context.check("Inorden", "10, 20, 25", context.inOrder());
            context.check("Raíz", "20", context.rootCode());
            context.check("25 ocupa el lugar de 30 (hijo derecho)", "25", context.rightChild());
            context.check("Nodos", 3, context.tree().nodeCount());
            context.check("Altura", 2, context.tree().height());
            context.verifyAllProperties();
        });
    }

    private static Definition deleteTwoChildren() {
        Product successor = new Product(25, "Queso fresco 500 g", "Lácteos", new BigDecimal("2950.00"), 9);
        LaboratoryScenario scenario = new LaboratoryScenario("DEL-TWO", "CP-09", "Eliminación con dos hijos",
                "Elimina la raíz con dos hijos usando el sucesor inorden (mínimo del subárbol derecho).",
                "20, 10, 30, 25, 40 · eliminar 20",
                List.of("Insertar 20, 10, 30, 25 (con datos comerciales propios), 40", "Eliminar 20 (dos hijos)",
                        "Comprobar sucesor, estructura y datos comerciales"),
                "Sucesor 25 · raíz 25 · inorden 10, 25, 30, 40 · 4 nodos · altura 3", LaboratoryScenario.Category.DELETION);
        return new Definition(scenario, context -> {
            context.insertVerified(20, 10, 30);
            context.insertVerified(successor);
            context.insertVerified(40);
            context.removeVerified(20, true);
            context.check("Raíz (sucesor inorden)", "25", context.rootCode());
            context.check("Inorden", "10, 25, 30, 40", context.inOrder());
            context.check("Nodos", 4, context.tree().nodeCount());
            context.check("Altura", 3, context.tree().height());
            context.check("Registro comercial completo del sucesor conservado", successor.toString(),
                    context.tree().findByCode(25).map(Product::toString).orElse("(no encontrado)"));
            context.check("20 ya no se encuentra", "no", context.tree().findByCode(20).isPresent() ? "sí" : "no");
            context.verifyAllProperties();
        });
    }

    private static Definition deleteMissing() {
        LaboratoryScenario scenario = new LaboratoryScenario("DEL-MISSING", "CP-11", "Eliminación inexistente",
                "Intentar eliminar un código que no existe no debe alterar nada.", "20, 10, 30 · eliminar 99",
                List.of("Insertar 20, 10, 30", "Registrar el estado", "Eliminar 99 (inexistente)", "Comparar el estado"),
                "Eliminación rechazada · productos, estructura, alturas, conteo y rotaciones sin cambios",
                LaboratoryScenario.Category.DELETION);
        return new Definition(scenario, context -> {
            context.insertVerified(20, 10, 30);
            AvlTree tree = context.tree();
            List<Product> productsBefore = tree.inOrder();
            AvlNodeSnapshot structureBefore = tree.rootSnapshot().orElseThrow();
            int countBefore = tree.nodeCount();
            long rotationsBefore = tree.rotationCount();
            context.removeVerified(99, false);
            context.check("Productos sin cambios", productsBefore.toString(), tree.inOrder().toString());
            context.check("Estructura y alturas sin cambios", "idénticas",
                    structureBefore.equals(tree.rootSnapshot().orElse(null)) ? "idénticas" : "distintas");
            context.check("Conteo sin cambios", countBefore, tree.nodeCount());
            context.check("Rotaciones sin cambios", rotationsBefore, tree.rotationCount());
            context.verifyAllProperties();
        });
    }

    private static Definition deleteRebalance() {
        LaboratoryScenario scenario = new LaboratoryScenario("DEL-REBALANCE", "CP-22", "Rebalanceo tras eliminación",
                "Eliminar 40 desbalancea 30 (FB +2, hijo izquierdo con FB 0) y provoca una rotación a la derecha.",
                "30, 20, 40, 10, 25 · eliminar 40",
                List.of("Insertar 30, 20, 40, 10, 25", "Eliminar 40", "Comprobar rotación y estructura"),
                "Raíz 20 · inorden 10, 20, 25, 30 · 4 nodos · altura 3 · 1 rotación adicional",
                LaboratoryScenario.Category.DELETION);
        return new Definition(scenario, context -> {
            context.insertVerified(30, 20, 40, 10, 25);
            long rotationsBefore = context.tree().rotationCount();
            context.removeVerified(40, true);
            context.check("Raíz", "20", context.rootCode());
            context.check("Inorden", "10, 20, 25, 30", context.inOrder());
            context.check("Nodos", 4, context.tree().nodeCount());
            context.check("Altura", 3, context.tree().height());
            context.check("Rotaciones adicionales por la eliminación", 1L, context.tree().rotationCount() - rotationsBefore);
            context.verifyAllProperties();
        });
    }

    private static Definition validations() {
        LaboratoryScenario scenario = new LaboratoryScenario("VALIDATION", "CP-02 · CP-05 · CP-06", "Validaciones",
                "Ejecuta operaciones reales con datos inválidos o duplicados y comprueba que se rechazan sin cambiar el árbol.",
                "20, 10, 30 · duplicado 20 · código «0», «12a», «+5» · precio «12.999», «1E+3», «0» · cantidad «-1», «2.5» · "
                        + "nombre y categoría vacíos · actualización con precio 1.001 · producto agotado válido",
                List.of("Insertar 20, 10, 30", "Intentar duplicado, entradas inválidas y actualización inválida",
                        "Comparar el estado del árbol", "Insertar un producto con cantidad 0"),
                "Todo rechazo preserva el árbol · el duplicado no sobrescribe · cantidad 0 aceptada como agotado",
                LaboratoryScenario.Category.VALIDATION);
        return new Definition(scenario, context -> {
            context.insertVerified(20, 10, 30);
            AvlTree tree = context.tree();
            List<Product> productsBefore = tree.inOrder();
            AvlNodeSnapshot structureBefore = tree.rootSnapshot().orElseThrow();
            long rotationsBefore = tree.rotationCount();

            boolean duplicateAccepted = tree.insert(new Product(20, "Otro nombre", "Otra", new BigDecimal("99.99"), 5));
            context.log("Insertar duplicado 20 → " + (duplicateAccepted ? "aceptado" : "rechazado por el AVL"));
            context.check("Código duplicado 20 rechazado por el AVL", "rechazado", duplicateAccepted ? "aceptado" : "rechazado");
            context.check("El registro 20 no se sobrescribió", "Producto de prueba 20",
                    tree.findByCode(20).map(Product::nombre).orElse("(no encontrado)"));

            rejected(context, "Código «0»", () -> ProductValidator.parseCode("0"));
            rejected(context, "Código «12a»", () -> ProductValidator.parseCode("12a"));
            rejected(context, "Código «+5»", () -> ProductValidator.parseCode("+5"));
            rejected(context, "Precio «12.999» (tres decimales)", () -> ProductValidator.parsePrice("12.999"));
            rejected(context, "Precio «1E+3» (notación científica)", () -> ProductValidator.parsePrice("1E+3"));
            rejected(context, "Precio «0»", () -> ProductValidator.parsePrice("0"));
            rejected(context, "Cantidad «-1»", () -> ProductValidator.parseQuantity("-1"));
            rejected(context, "Cantidad «2.5»", () -> ProductValidator.parseQuantity("2.5"));
            rejected(context, "Nombre vacío", () -> new Product(40, "   ", "Abarrotes", BigDecimal.ONE, 1));
            rejected(context, "Categoría vacía", () -> new Product(40, "Arroz", "", BigDecimal.ONE, 1));
            rejected(context, "Actualización comercial de 10 con precio 1.001",
                    () -> tree.updateCommercial(10, "Nuevo nombre", "Otra", new BigDecimal("1.001"), 3));

            context.check("Producto 10 intacto tras la actualización rechazada", "Producto de prueba 10",
                    tree.findByCode(10).map(Product::nombre).orElse("(no encontrado)"));
            context.check("Productos sin cambios tras los rechazos", productsBefore.toString(), tree.inOrder().toString());
            context.check("Estructura sin cambios tras los rechazos", "idéntica",
                    structureBefore.equals(tree.rootSnapshot().orElse(null)) ? "idéntica" : "distinta");
            context.check("Rotaciones sin cambios tras los rechazos", rotationsBefore, tree.rotationCount());

            context.insertVerified(new Product(40, "Leche entera 1 L", "Lácteos", new BigDecimal("845.00"), 0));
            context.check("Producto con cantidad 0 aceptado e identificado como agotado", "agotado",
                    tree.findByCode(40).map(product -> product.isAgotado() ? "agotado" : "disponible").orElse("(no encontrado)"));
            context.verifyAllProperties();
        });
    }

    /** Ejecuta una operación real que debe ser rechazada por las reglas existentes. */
    private static void rejected(ScenarioContext context, String description, Runnable operation) {
        String actual;
        try {
            operation.run();
            actual = "aceptado";
            context.log(description + " → aceptado");
        } catch (IllegalArgumentException rejection) {
            actual = "rechazado";
            context.log(description + " → rechazado: " + rejection.getMessage());
        }
        context.check(description + " rechazado", "rechazado", actual);
    }

    private static Definition bulk(String id, String title, int first, int last) {
        int step = first <= last ? 1 : -1;
        String order = step > 0 ? "1, 2, …, 1.000" : "1.000, 999, …, 1";
        LaboratoryScenario scenario = new LaboratoryScenario(id, "CP-20", title,
                "Inserta 1.000 códigos consecutivos en un árbol aislado y verifica orden, conteo, integridad, alturas y "
                        + "balance después de cada inserción. No se dibuja durante la carga.",
                order,
                List.of("Insertar " + order, "Después de cada inserción: integridad, recálculo independiente, inorden y conteo",
                        "Comprobar el resultado final y la recuperación de los 1.000 productos"),
                "1.000 nodos · altura 10 · 990 rotaciones elementales · inorden 1…1.000 · factores válidos",
                LaboratoryScenario.Category.BULK);
        return new Definition(scenario, context -> {
            AvlTree tree = context.tree();
            int accepted = 0;
            int integrityOk = 0;
            int independentOk = 0;
            int orderOk = 0;
            int countOk = 0;
            String firstProblem = null;
            int inserted = 0;
            for (int code = first; step > 0 ? code <= last : code >= last; code += step) {
                if (tree.insert(ScenarioContext.product(code))) {
                    accepted++;
                }
                inserted++;
                if (tree.verifyIntegrity().valid()) {
                    integrityOk++;
                } else if (firstProblem == null) {
                    firstProblem = "integridad inválida tras insertar " + code;
                }
                if (IndependentVerifier.verify(tree.rootSnapshot().orElse(null)).valid()) {
                    independentOk++;
                } else if (firstProblem == null) {
                    firstProblem = "recálculo independiente fallido tras insertar " + code;
                }
                int low = Math.min(first, code);
                int high = Math.max(first, code);
                if (codes(tree.inOrder()).equals(IntStream.rangeClosed(low, high).boxed().toList())) {
                    orderOk++;
                } else if (firstProblem == null) {
                    firstProblem = "inorden incorrecto tras insertar " + code;
                }
                if (tree.nodeCount() == inserted) {
                    countOk++;
                }
                if (inserted % 20 == 0 || inserted == BULK_SIZE) {
                    context.progress(inserted, BULK_SIZE);
                }
            }
            context.log("Insertar " + order + " (" + inserted + " operaciones; verificación completa tras cada una)");
            if (firstProblem != null) {
                context.log("Primer problema detectado: " + firstProblem);
            }
            String all = BULK_SIZE + "/" + BULK_SIZE;
            context.check("Inserciones aceptadas", all, accepted + "/" + BULK_SIZE);
            context.check("Integridad válida después de cada inserción", all, integrityOk + "/" + BULK_SIZE);
            context.check("Alturas y FB recalculados correctos después de cada inserción", all, independentOk + "/" + BULK_SIZE);
            context.check("Inorden correcto después de cada inserción", all, orderOk + "/" + BULK_SIZE);
            context.check("Conteo correcto después de cada inserción", all, countOk + "/" + BULK_SIZE);
            context.check("Productos", BULK_SIZE, tree.inOrder().size());
            context.check("Nodos", BULK_SIZE, tree.nodeCount());
            context.check("Altura", 10, tree.height());
            context.check("Rotaciones elementales", 990L, tree.rotationCount());
            context.check("Inorden final", "1 … 1000 (consecutivos)",
                    codes(tree.inOrder()).equals(IntStream.rangeClosed(1, BULK_SIZE).boxed().toList())
                            ? "1 … 1000 (consecutivos)" : "distinto");
            long recoverable = IntStream.rangeClosed(1, BULK_SIZE).filter(code -> tree.findByCode(code).isPresent()).count();
            context.check("Productos recuperables por código", all, recoverable + "/" + BULK_SIZE);
            context.verifyAllProperties();
        });
    }

    private static String join(int[] values) {
        StringBuilder text = new StringBuilder();
        for (int value : values) {
            if (!text.isEmpty()) {
                text.append(", ");
            }
            text.append(value);
        }
        return text.toString();
    }
}
