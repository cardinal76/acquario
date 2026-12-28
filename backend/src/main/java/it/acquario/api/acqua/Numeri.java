package it.acquario.api.acqua;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** I numeri come si scrivono in italiano nei messaggi: virgola, al massimo due decimali. */
public final class Numeri {

    private Numeri() {}

    public static String testo(double valore) {
        return testo(valore, 2);
    }

    public static String testo(double valore, int decimali) {
        BigDecimal numero = BigDecimal.valueOf(valore).setScale(decimali, RoundingMode.HALF_UP);
        if (numero.signum() == 0) {
            return "0";
        }
        return numero.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
