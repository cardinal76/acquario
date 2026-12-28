package it.acquario.api.acquari;

import it.acquario.api.acqua.Parametro;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;

/** Senza {@code data} la misura e' di adesso. */
public record MisurazioneRequest(
        Instant data,
        @NotEmpty(message = "Inserisci almeno un valore") Map<Parametro, Double> valori,
        @Size(max = 2000, message = "Le note sono troppo lunghe") String note) {}
