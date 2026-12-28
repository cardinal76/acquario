package it.acquario.api.acqua;

import java.util.EnumSet;
import java.util.Set;

/**
 * I parametri che si possono misurare. {@code minimo} e {@code massimo} sono i
 * limiti di quello che un test puo' dare, non i valori buoni: servono a
 * fermare gli errori di battitura (pH 72 invece di 7,2).
 */
public enum Parametro {
    TEMPERATURA("Temperatura", "°C", 0, 45, 0.1, 1, 30, EnumSet.allOf(TipoAcqua.class)),
    PH("pH", "", 3, 11, 0.1, 0.3, 30, EnumSet.allOf(TipoAcqua.class)),
    KH("KH", "°dKH", 0, 40, 0.5, 1, 30, EnumSet.allOf(TipoAcqua.class)),
    GH("GH", "°dGH", 0, 60, 0.5, 2, 30, EnumSet.of(TipoAcqua.DOLCE)),
    CONDUCIBILITA("Conducibilità", "µS/cm", 0, 5000, 1, 50, 30, EnumSet.of(TipoAcqua.DOLCE)),
    SALINITA("Salinità", "‰", 0, 60, 0.1, 1, 30, EnumSet.of(TipoAcqua.MARINO)),
    AMMONIO("Ammonio/ammoniaca totale", "mg/l", 0, 20, 0.05, 0, 7, EnumSet.allOf(TipoAcqua.class)),
    NITRITI("Nitriti (NO₂)", "mg/l", 0, 20, 0.05, 0, 7, EnumSet.allOf(TipoAcqua.class)),
    NITRATI("Nitrati (NO₃)", "mg/l", 0, 500, 1, 10, 30, EnumSet.allOf(TipoAcqua.class)),
    FOSFATI("Fosfati (PO₄)", "mg/l", 0, 20, 0.05, 0.2, 30, EnumSet.allOf(TipoAcqua.class)),
    CLORO("Cloro (Cl₂)", "mg/l", 0, 10, 0.1, 0, 7, EnumSet.allOf(TipoAcqua.class)),
    CALCIO("Calcio", "mg/l", 0, 1000, 5, 30, 30, EnumSet.of(TipoAcqua.MARINO)),
    MAGNESIO("Magnesio", "mg/l", 0, 3000, 10, 80, 30, EnumSet.of(TipoAcqua.MARINO));

    private final String etichetta;
    private final String unita;
    private final double minimo;
    private final double massimo;
    private final double passo;
    private final double margine;
    private final int giorniValidita;
    private final Set<TipoAcqua> tipi;

    Parametro(
            String etichetta,
            String unita,
            double minimo,
            double massimo,
            double passo,
            double margine,
            int giorniValidita,
            Set<TipoAcqua> tipi) {
        this.etichetta = etichetta;
        this.unita = unita;
        this.minimo = minimo;
        this.massimo = massimo;
        this.passo = passo;
        this.margine = margine;
        this.giorniValidita = giorniValidita;
        this.tipi = tipi;
    }

    public String etichetta() {
        return etichetta;
    }

    public String unita() {
        return unita;
    }

    public double minimo() {
        return minimo;
    }

    public double massimo() {
        return massimo;
    }

    public double passo() {
        return passo;
    }

    /** Fuori dall'intervallo ma entro il margine si e' "al limite", oltre no. */
    public double margine() {
        return margine;
    }

    /** Dopo tanti giorni la misura non dice piu' com'e' l'acqua adesso. */
    public int giorniValidita() {
        return giorniValidita;
    }

    public boolean vale(TipoAcqua tipo) {
        return tipi.contains(tipo);
    }

    public Set<TipoAcqua> tipi() {
        return tipi;
    }

    /** Il veleno che uccide in ore o giorni, per qualunque pesce. */
    public boolean tossico() {
        return this == AMMONIO || this == NITRITI || this == CLORO;
    }

    public String conUnita(double valore) {
        return Numeri.testo(valore) + (unita.isEmpty() ? "" : " " + unita);
    }
}
