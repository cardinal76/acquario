package it.acquario.api.specie;

import com.fasterxml.jackson.annotation.JsonIgnore;
import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** Un pesce (o un altro animale) caricato dall'utente, con l'acqua che vuole. */
@Document("specie")
@CompoundIndex(name = "proprietario_nome", def = "{'proprietario': 1, 'chiave': 1}", unique = true)
public record Specie(
        @Id String id,
        @JsonIgnore String proprietario,
        @JsonIgnore String chiave,
        String nome,
        String nomeScientifico,
        TipoAcqua acqua,
        Map<Parametro, Intervallo> intervalli,
        Integer litriMinimi,
        Integer gruppoMinimo,
        String note) {}
