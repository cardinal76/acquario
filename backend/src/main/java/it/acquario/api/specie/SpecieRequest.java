package it.acquario.api.specie;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record SpecieRequest(
        @NotBlank(message = "Il nome del pesce è obbligatorio")
                @Size(max = 100, message = "Il nome del pesce è troppo lungo")
                String nome,
        @Size(max = 150, message = "Il nome scientifico è troppo lungo") String nomeScientifico,
        @NotNull(message = "Indica se il pesce è di acqua dolce o marina") TipoAcqua acqua,
        Map<Parametro, Intervallo> intervalli,
        @Positive(message = "I litri minimi devono essere maggiori di zero") Integer litriMinimi,
        @Positive(message = "Il gruppo minimo deve essere maggiore di zero") Integer gruppoMinimo,
        @Size(max = 2000, message = "Le note sono troppo lunghe") String note) {}
