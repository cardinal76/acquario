package it.acquario.api.acquari;

import com.fasterxml.jackson.annotation.JsonIgnore;
import it.acquario.api.acqua.Parametro;
import java.time.Instant;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** I valori letti in un momento: anche uno solo, non serve fare tutti i test insieme. */
@Document("misurazioni")
@CompoundIndex(name = "acquario_data", def = "{'acquarioId': 1, 'data': -1}")
public record Misurazione(
        @Id String id,
        @JsonIgnore String acquarioId,
        Instant data,
        Map<Parametro, Double> valori,
        String note) {}
