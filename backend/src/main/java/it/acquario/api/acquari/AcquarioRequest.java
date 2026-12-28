package it.acquario.api.acquari;

import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record AcquarioRequest(
        @NotBlank(message = "Il nome dell'acquario è obbligatorio")
                @Size(max = 100, message = "Il nome dell'acquario è troppo lungo")
                String nome,
        @NotNull(message = "Indica se l'acquario è dolce o marino") TipoAcqua acqua,
        @NotNull(message = "Indica i litri dell'acquario")
                @DecimalMin(value = "1", message = "I litri devono essere almeno 1")
                @DecimalMax(value = "100000", message = "I litri sono troppi")
                Double litri,
        Map<Parametro, Double> acquaCambi,
        @Valid @Size(max = 200, message = "Troppi pesci diversi") List<OspiteRequest> pesci,
        @Size(max = 2000, message = "Le note sono troppo lunghe") String note) {

    public record OspiteRequest(
            @NotBlank(message = "Pesce non indicato") String specieId,
            @Min(value = 1, message = "La quantità dei pesci deve essere almeno 1")
                    @Max(value = 10000, message = "La quantità dei pesci è troppo alta")
                    int quantita) {}
}
