package it.acquario.api.acquari;

import com.fasterxml.jackson.annotation.JsonIgnore;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Una vasca. {@code litri} sono quelli netti (tolti fondo e arredi): le dosi si
 * calcolano su questi. {@code acquaCambi} e' l'acqua che si usa per i cambi, di
 * solito quella del rubinetto: senza, i calcoli la suppongono senza inquinanti.
 */
@Document("acquari")
public record Acquario(
        @Id String id,
        @JsonIgnore @Indexed String proprietario,
        String nome,
        TipoAcqua acqua,
        double litri,
        Map<Parametro, Double> acquaCambi,
        List<Ospite> pesci,
        String note) {

    /** Quanti esemplari di una specie ci sono in vasca. */
    public record Ospite(String specieId, int quantita) {}
}
