package com.avlmarket.ui.common;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formato de presentación. Los precios se muestran en colones (₡) con separador de miles "," y
 * punto decimal, igual que la entrada aceptada por el formulario (p. ej. 1250.50 → ₡1,250.50) y
 * que los mockups aprobados. {@link DecimalFormat#format(Object)} con BigDecimal es exacto.
 */
public final class Formats {

    private Formats() {
    }

    public static String crc(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return "₡" + format.format(amount);
    }

    /** Texto editable de un precio, sin símbolo ni separadores: lo que el usuario escribiría. */
    public static String editablePrice(BigDecimal amount) {
        return amount.toPlainString();
    }

    /** Entero con separador de miles: 4294967299 → 4,294,967,299. */
    public static String count(long value) {
        return new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }

    public static String units(int quantity) {
        return quantity == 1 ? "1 unidad" : quantity + " unidades";
    }
}
