package it.acquario.api.acquari;

import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.specie.Specie;
import it.acquario.api.specie.SpecieService;
import it.acquario.api.web.ErroreApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class AcquariService {

    private final AcquariRepository acquari;
    private final MisurazioniRepository misurazioni;
    private final SpecieService specie;
    private final Clock orologio;

    AcquariService(
            AcquariRepository acquari,
            MisurazioniRepository misurazioni,
            SpecieService specie,
            Clock orologio) {
        this.acquari = acquari;
        this.misurazioni = misurazioni;
        this.specie = specie;
        this.orologio = orologio;
    }

    public List<Acquario> tutti(String proprietario) {
        return acquari.findByProprietarioOrderByNome(proprietario);
    }

    public Acquario uno(String proprietario, String id) {
        return acquari
                .findByIdAndProprietario(id, proprietario)
                .orElseThrow(() -> ErroreApi.nonTrovato("Acquario non trovato"));
    }

    public Acquario salva(String proprietario, String id, AcquarioRequest r) {
        if (id != null) {
            uno(proprietario, id);
        }
        return acquari.save(
                new Acquario(
                        id,
                        proprietario,
                        r.nome().strip(),
                        r.acqua(),
                        r.litri(),
                        valori(r.acquaCambi(), r.acqua()),
                        ospiti(proprietario, r.pesci()),
                        r.note() == null || r.note().isBlank() ? null : r.note().strip()));
    }

    public void elimina(String proprietario, String id) {
        Acquario acquario = uno(proprietario, id);
        misurazioni.deleteByAcquarioId(acquario.id());
        acquari.delete(acquario);
    }

    public List<Misurazione> misurazioni(String proprietario, String id) {
        return misurazioni.findTop200ByAcquarioIdOrderByDataDesc(uno(proprietario, id).id());
    }

    public Misurazione misura(String proprietario, String id, MisurazioneRequest r) {
        Acquario acquario = uno(proprietario, id);
        Instant adesso = orologio.instant();
        Instant data = r.data() == null ? adesso : r.data();
        // Qualche minuto di tolleranza: l'orologio del telefono non e' quello del server.
        if (data.isAfter(adesso.plus(Duration.ofMinutes(10)))) {
            throw ErroreApi.nonValido("La data della misura è nel futuro");
        }
        Map<Parametro, Double> valori = valori(r.valori(), acquario.acqua());
        if (valori.isEmpty()) {
            throw ErroreApi.nonValido("Inserisci almeno un valore");
        }
        return misurazioni.save(new Misurazione(null, acquario.id(), data, valori, r.note()));
    }

    public void eliminaMisura(String proprietario, String id, String misuraId) {
        if (misurazioni.deleteByIdAndAcquarioId(misuraId, uno(proprietario, id).id()) == 0) {
            throw ErroreApi.nonTrovato("Misura non trovata");
        }
    }

    /** Il nome del primo acquario che ospita quel pesce, o {@code null}. */
    public String acquarioCheOspita(String proprietario, String specieId) {
        return tutti(proprietario).stream()
                .filter(a -> a.pesci().stream().anyMatch(o -> o.specieId().equals(specieId)))
                .map(Acquario::nome)
                .findFirst()
                .orElse(null);
    }

    private List<Acquario.Ospite> ospiti(
            String proprietario, List<AcquarioRequest.OspiteRequest> richiesti) {
        if (richiesti == null || richiesti.isEmpty()) {
            return List.of();
        }
        Set<String> miei =
                specie.tutte(proprietario).stream().map(Specie::id).collect(Collectors.toSet());
        Map<String, Integer> somma = new LinkedHashMap<>();
        for (AcquarioRequest.OspiteRequest ospite : richiesti) {
            if (!miei.contains(ospite.specieId())) {
                throw ErroreApi.nonValido("Uno dei pesci non è più nella tua lista");
            }
            somma.merge(ospite.specieId(), ospite.quantita(), Integer::sum);
        }
        return somma.entrySet().stream()
                .map(e -> new Acquario.Ospite(e.getKey(), e.getValue()))
                .toList();
    }

    private static Map<Parametro, Double> valori(Map<Parametro, Double> richiesti, TipoAcqua acqua) {
        Map<Parametro, Double> validi = new EnumMap<>(Parametro.class);
        if (richiesti == null) {
            return validi;
        }
        richiesti.forEach(
                (parametro, valore) -> {
                    if (valore == null) {
                        return;
                    }
                    if (!parametro.vale(acqua)) {
                        throw ErroreApi.nonValido(
                                parametro.etichetta() + " non si misura in questo tipo di acquario");
                    }
                    if (!(valore >= parametro.minimo() && valore <= parametro.massimo())) {
                        throw ErroreApi.nonValido(
                                "%s: %s non è un valore possibile"
                                        .formatted(
                                                parametro.etichetta(), parametro.conUnita(valore)));
                    }
                    validi.put(parametro, valore);
                });
        return validi;
    }
}
