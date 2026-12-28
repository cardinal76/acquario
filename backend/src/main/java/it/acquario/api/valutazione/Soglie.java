package it.acquario.api.valutazione;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import java.util.Map;

/**
 * I valori generali, che valgono anche senza sapere quali pesci ci sono. Per
 * temperatura, pH e durezza in acqua dolce non ce n'e' uno buono per tutti: li'
 * decidono solo i pesci (del KH si guarda il minimo che tiene fermo il pH).
 */
final class Soglie {

    /** Fin qui tutto bene, da qui al pericolo attenzione. */
    record Inquinante(double buono, double pericolo) {
        Livello livello(double valore) {
            if (valore > pericolo) {
                return Livello.PERICOLO;
            }
            return valore > buono ? Livello.ATTENZIONE : Livello.OK;
        }
    }

    static final Inquinante AMMONIACA_LIBERA = new Inquinante(0.02, 0.05);
    static final Inquinante AMMONIO_TOTALE = new Inquinante(0.25, 1);
    static final double CO2_ALTA = 30;

    private static final Map<Parametro, Inquinante> INQUINANTI_DOLCE =
            Map.of(
                    Parametro.NITRITI, new Inquinante(0.1, 0.5),
                    Parametro.NITRATI, new Inquinante(25, 50),
                    Parametro.FOSFATI, new Inquinante(1, 3),
                    Parametro.CLORO, new Inquinante(0, 0.1));

    private static final Map<Parametro, Inquinante> INQUINANTI_MARINO =
            Map.of(
                    Parametro.NITRITI, new Inquinante(0.1, 0.5),
                    Parametro.NITRATI, new Inquinante(20, 50),
                    Parametro.FOSFATI, new Inquinante(0.1, 0.5),
                    Parametro.CLORO, new Inquinante(0, 0.1));

    private static final Map<Parametro, Intervallo> GENERALI_DOLCE =
            Map.of(Parametro.KH, new Intervallo(3.0, null));

    private static final Map<Parametro, Intervallo> GENERALI_MARINO =
            Map.of(
                    Parametro.TEMPERATURA, new Intervallo(24.0, 27.0),
                    Parametro.PH, new Intervallo(7.9, 8.5),
                    Parametro.KH, new Intervallo(7.0, 12.0),
                    Parametro.SALINITA, new Intervallo(33.0, 36.0),
                    Parametro.CALCIO, new Intervallo(380.0, 450.0),
                    Parametro.MAGNESIO, new Intervallo(1250.0, 1400.0));

    private Soglie() {}

    /** {@code null} se il parametro non e' un inquinante. */
    static Inquinante inquinante(Parametro parametro, TipoAcqua acqua) {
        return (acqua == TipoAcqua.DOLCE ? INQUINANTI_DOLCE : INQUINANTI_MARINO).get(parametro);
    }

    static Intervallo generale(Parametro parametro, TipoAcqua acqua) {
        return (acqua == TipoAcqua.DOLCE ? GENERALI_DOLCE : GENERALI_MARINO).get(parametro);
    }
}
