package com.avlmarket.ui.view;

import com.avlmarket.model.Product;
import com.avlmarket.service.InventoryService;

import java.text.Collator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Sugerencias de categoría para el formulario: categorías habituales de supermercado más las ya
 * registradas en el inventario. Es solo una ayuda de escritura; la categoría es texto libre.
 */
final class Categories {

    private static final List<String> COMMON = List.of("Abarrotes", "Lácteos", "Carnes", "Frutas", "Verduras",
            "Panadería", "Bebidas", "Limpieza", "Cuidado personal");

    private Categories() {
    }

    static List<String> suggestions(InventoryService service) {
        Collator collator = Collator.getInstance(Locale.forLanguageTag("es-CR"));
        return Stream.concat(COMMON.stream(), service.productsInOrder().stream().map(Product::categoria))
                .distinct()
                .sorted(collator)
                .toList();
    }
}
