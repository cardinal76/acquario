package it.acquario.api.valutazione;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import java.time.Instant;
import java.util.List;

/**
 * Tutto quello che l'app mostra di un acquario.
 *
 * @param livello il peggiore fra i parametri misurati di recente; {@code null} se non ce ne sono
 * @param ammoniacaLibera NH₃ calcolata, la parte tossica dell'ammonio totale
 * @param co2 CO₂ stimata da pH e KH
 */
public record Valutazione(
        Livello livello,
        List<StatoParametro> parametri,
        Double ammoniacaLibera,
        Double co2,
        List<GiudizioPesce> pesci,
        List<String> incompatibilita,
        List<Correzione> correzioni) {

    /**
     * @param scaduto la misura e' troppo vecchia per contare: va rifatta
     * @param obiettivo i valori buoni per i pesci in vasca, o quelli generali
     */
    public record StatoParametro(
            Parametro parametro,
            double valore,
            Instant data,
            boolean scaduto,
            Livello livello,
            String messaggio,
            Intervallo obiettivo) {}

    public enum Esito {
        ADATTA,
        AL_LIMITE,
        NON_ADATTA,
        /** Niente di sbagliato in quello che si e' misurato, ma manca una misura che conta. */
        DA_COMPLETARE
    }

    /**
     * L'esito riguarda solo l'acqua; litri e gruppo stanno in {@code avvisiVasca}.
     *
     * @param quantita quanti ce ne sono in vasca, zero se e' solo nella lista
     */
    public record GiudizioPesce(
            String specieId,
            String nome,
            String nomeScientifico,
            int quantita,
            Esito esito,
            List<String> motivi,
            List<Parametro> mancanti,
            List<String> avvisiVasca) {}

    public record Correzione(
            Parametro parametro,
            boolean urgente,
            String titolo,
            String perche,
            List<String> passi,
            List<String> avvertenze) {}
}
