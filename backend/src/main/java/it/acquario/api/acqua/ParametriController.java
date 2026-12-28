package it.acquario.api.acqua;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Etichette, unita' e limiti dei parametri: l'app costruisce i moduli da qui. */
@RestController
public class ParametriController {

    record Descrizione(
            Parametro codice,
            String etichetta,
            String unita,
            double minimo,
            double massimo,
            double passo,
            Set<TipoAcqua> tipi) {}

    @GetMapping("/api/parametri")
    List<Descrizione> parametri() {
        return Arrays.stream(Parametro.values())
                .map(
                        p ->
                                new Descrizione(
                                        p,
                                        p.etichetta(),
                                        p.unita(),
                                        p.minimo(),
                                        p.massimo(),
                                        p.passo(),
                                        p.tipi()))
                .toList();
    }
}
