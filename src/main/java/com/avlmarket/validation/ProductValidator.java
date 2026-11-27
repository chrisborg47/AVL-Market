package com.avlmarket.validation;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Validaciones de dominio y conversión de entradas, independientes de la interfaz. */
public final class ProductValidator {

    /**
     * Formato textual admitido para precios: dígitos ASCII con signo opcional y parte decimal opcional.
     * Excluye notación científica (p. ej. "1E+3"); la escala máxima se valida después.
     */
    private static final Pattern PRICE_TEXT = Pattern.compile("[+-]?\\d+(\\.\\d+)?");

    private ProductValidator() {
    }

    public static void validateProduct(int codigo, String nombre, String categoria,
                                       BigDecimal precio, int cantidad) {
        validateCode(codigo);
        validateName(nombre);
        validateCategory(categoria);
        validatePrice(precio);
        validateQuantity(cantidad);
    }

    public static void validateCode(int codigo) {
        if (codigo <= 0) {
            throw new IllegalArgumentException("El código debe ser un entero positivo.");
        }
    }

    public static void validateName(String nombre) {
        validateRequiredText(nombre, "El nombre es obligatorio y no puede contener solo espacios.");
    }

    public static void validateCategory(String categoria) {
        validateRequiredText(categoria, "La categoría es obligatoria y no puede contener solo espacios.");
    }

    public static void validatePrice(BigDecimal precio) {
        if (precio == null) {
            throw new IllegalArgumentException("El precio es obligatorio.");
        }
        if (precio.signum() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }
        if (precio.scale() > 2) {
            throw new IllegalArgumentException("El precio admite como máximo dos decimales.");
        }
    }

    public static void validateQuantity(int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad debe ser un entero mayor o igual a cero.");
        }
    }

    public static int parseCode(String texto) {
        return parsePositiveInteger(texto, "El código debe ser un número entero positivo.");
    }

    public static int parseQuantity(String texto) {
        String value = requireText(texto, "La cantidad es obligatoria y debe ser un número entero.");
        try {
            int quantity = Integer.parseInt(value);
            validateQuantity(quantity);
            return quantity;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("La cantidad debe ser un número entero válido.", exception);
        }
    }

    public static BigDecimal parsePrice(String texto) {
        String value = requireText(texto, "El precio es obligatorio.");
        if (!PRICE_TEXT.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "El precio debe escribirse como número decimal (por ejemplo 1250.50), sin notación científica.");
        }
        try {
            BigDecimal price = new BigDecimal(value);
            validatePrice(price);
            return price;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("El precio debe ser un número decimal válido.", exception);
        }
    }

    private static int parsePositiveInteger(String texto, String blankMessage) {
        String value = requireText(texto, blankMessage);
        try {
            int code = Integer.parseInt(value);
            validateCode(code);
            return code;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("El código debe ser un número entero válido.", exception);
        }
    }

    private static void validateRequiredText(String value, String message) {
        requireText(value, message);
    }

    private static String requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
