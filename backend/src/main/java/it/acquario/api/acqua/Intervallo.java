package it.acquario.api.acqua;

/** Un intervallo di valori accettati; un estremo {@code null} vuol dire "senza limite". */
public record Intervallo(Double min, Double max) {

    public boolean contiene(double valore) {
        return distanza(valore) == 0;
    }

    /** Di quanto il valore esce dall'intervallo: negativo se sta sotto, positivo se sta sopra. */
    public double distanza(double valore) {
        if (min != null && valore < min) {
            return valore - min;
        }
        if (max != null && valore > max) {
            return valore - max;
        }
        return 0;
    }

    public String testo(String unita) {
        String coda = unita.isEmpty() ? "" : " " + unita;
        if (min == null) {
            return "al massimo " + Numeri.testo(max) + coda;
        }
        if (max == null) {
            return "almeno " + Numeri.testo(min) + coda;
        }
        return Numeri.testo(min) + "–" + Numeri.testo(max) + coda;
    }
}
