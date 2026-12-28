package it.acquario.api.specie;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.web.ErroreApi;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class SpecieService {

    private final SpecieRepository repository;
    private final Validator validatore;

    SpecieService(SpecieRepository repository, Validator validatore) {
        this.repository = repository;
        this.validatore = validatore;
    }

    public List<Specie> tutte(String proprietario) {
        return repository.findByProprietarioOrderByChiave(proprietario);
    }

    public Specie una(String proprietario, String id) {
        return repository
                .findByIdAndProprietario(id, proprietario)
                .orElseThrow(() -> ErroreApi.nonTrovato("Pesce non trovato"));
    }

    public Specie crea(String proprietario, SpecieRequest richiesta) {
        return repository.save(specie(null, proprietario, richiesta));
    }

    public Specie modifica(String proprietario, String id, SpecieRequest richiesta) {
        una(proprietario, id);
        return repository.save(specie(id, proprietario, richiesta));
    }

    public void elimina(String proprietario, String id) {
        repository.delete(una(proprietario, id));
    }

    public record EsitoImportazione(int nuovi, int aggiornati, List<String> errori) {}

    /** Le righe buone entrano anche se altre sono sbagliate; stesso nome vuol dire aggiornare. */
    public EsitoImportazione importa(String proprietario, byte[] file) {
        LettoreCsvPesci.Letti letti = LettoreCsvPesci.leggi(file);
        List<String> errori = new ArrayList<>(letti.errori());
        int nuovi = 0;
        int aggiornati = 0;
        for (LettoreCsvPesci.Riga riga : letti.righe()) {
            try {
                validatore.validate(riga.pesce()).stream()
                        .findFirst()
                        .ifPresent(
                                violazione -> {
                                    throw ErroreApi.nonValido(violazione.getMessage());
                                });
                Specie nuova = specie(null, proprietario, riga.pesce());
                var esistente =
                        repository.findByProprietarioAndChiave(proprietario, nuova.chiave());
                repository.save(
                        specie(
                                esistente.map(Specie::id).orElse(null),
                                proprietario,
                                riga.pesce()));
                if (esistente.isPresent()) {
                    aggiornati++;
                } else {
                    nuovi++;
                }
            } catch (ErroreApi errore) {
                errori.add("Riga " + riga.numero() + ": " + errore.getMessage());
            }
        }
        return new EsitoImportazione(nuovi, aggiornati, errori);
    }

    private static Specie specie(String id, String proprietario, SpecieRequest r) {
        String nome = r.nome().strip().replaceAll("\\s+", " ");
        return new Specie(
                id,
                proprietario,
                nome.toLowerCase(Locale.ITALIAN),
                nome,
                pulito(r.nomeScientifico()),
                r.acqua(),
                intervalli(r.intervalli(), r.acqua()),
                r.litriMinimi(),
                r.gruppoMinimo(),
                pulito(r.note()));
    }

    private static Map<Parametro, Intervallo> intervalli(
            Map<Parametro, Intervallo> richiesti, TipoAcqua acqua) {
        Map<Parametro, Intervallo> validi = new EnumMap<>(Parametro.class);
        if (richiesti != null) {
            richiesti.forEach(
                    (parametro, intervallo) -> {
                        if (intervallo == null
                                || (intervallo.min() == null && intervallo.max() == null)) {
                            return;
                        }
                        if (!parametro.vale(acqua)) {
                            throw ErroreApi.nonValido(
                                    parametro.etichetta() + " non si usa per questo tipo di acqua");
                        }
                        controlla(parametro, intervallo.min());
                        controlla(parametro, intervallo.max());
                        if (intervallo.min() != null
                                && intervallo.max() != null
                                && intervallo.min() > intervallo.max()) {
                            throw ErroreApi.nonValido(
                                    parametro.etichetta() + ": il minimo supera il massimo");
                        }
                        validi.put(parametro, intervallo);
                    });
        }
        if (validi.isEmpty()) {
            throw ErroreApi.nonValido("Indica almeno un parametro dell'acqua per questo pesce");
        }
        return validi;
    }

    private static void controlla(Parametro parametro, Double valore) {
        if (valore != null && !(valore >= parametro.minimo() && valore <= parametro.massimo())) {
            throw ErroreApi.nonValido(
                    parametro.etichetta() + ": " + valore + " non è un valore possibile");
        }
    }

    private static String pulito(String testo) {
        return testo == null || testo.isBlank() ? null : testo.strip();
    }
}
