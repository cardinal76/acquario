package it.acquario.api.valutazione;

/** Le formule. Sono approssimazioni da acquariofilo, non analisi di laboratorio. */
final class Chimica {

    /** 1 °dKH = 0,3566 meq/l; bicarbonato di sodio 84,007 g/mol. */
    static final double GRAMMI_BICARBONATO_PER_LITRO_PER_KH = 0.02996;

    /** Cloruro di calcio diidrato: 147,01 / 40,08. */
    static final double CLORURO_CALCIO_PER_MG_CALCIO = 3.668;

    /** Cloruro di magnesio esaidrato: 203,3 / 24,305. */
    static final double CLORURO_MAGNESIO_PER_MG_MAGNESIO = 8.365;

    private Chimica() {}

    /**
     * La parte di ammonio totale che sta come NH₃, quella che avvelena (Emerson
     * e altri, 1975). In acqua di mare e' un po' meno, quindi li' si sbaglia
     * dalla parte prudente.
     */
    static double ammoniacaLibera(double totale, double ph, double temperatura) {
        double pKa = 0.09018 + 2729.92 / (temperatura + 273.15);
        return totale / (1 + Math.pow(10, pKa - ph));
    }

    /** CO₂ in mg/l da KH e pH: vale se a regolare il pH sono solo i carbonati. */
    static double co2(double kh, double ph) {
        return 3 * kh * Math.pow(10, 7 - ph);
    }

    /**
     * Quanta acqua cambiare per scendere da {@code attuale} a {@code obiettivo}.
     * Se in una volta sola supera {@code massimo}, si divide in piu' cambi uguali.
     *
     * @return {@code null} se con quell'acqua non ci si arriva
     */
    static Cambio cambio(double attuale, double obiettivo, double acquaNuova, double massimo) {
        if (attuale <= obiettivo || acquaNuova >= obiettivo) {
            return null;
        }
        double frazione = (attuale - obiettivo) / (attuale - acquaNuova);
        if (frazione <= massimo + 1e-9) {
            return new Cambio(1, arrotonda(frazione, massimo));
        }
        double restante = (obiettivo - acquaNuova) / (attuale - acquaNuova);
        int volte = (int) Math.ceil(Math.log(restante) / Math.log(1 - massimo) - 1e-9);
        return new Cambio(volte, massimo);
    }

    /** Al 5% superiore: "cambia il 13,7%" non lo fa nessuno. */
    private static double arrotonda(double frazione, double massimo) {
        return Math.min(massimo, Math.ceil(frazione * 20 - 1e-9) / 20);
    }

    record Cambio(int volte, double frazione) {
        int percentuale() {
            return (int) Math.round(frazione * 100);
        }
    }
}
