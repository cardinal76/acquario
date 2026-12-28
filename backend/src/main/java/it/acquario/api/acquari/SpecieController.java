package it.acquario.api.acquari;

import it.acquario.api.specie.Specie;
import it.acquario.api.specie.SpecieRequest;
import it.acquario.api.specie.SpecieService;
import it.acquario.api.web.ErroreApi;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Sta con gli acquari e non con le specie perche' un pesce in vasca non si elimina. */
@RestController
@RequestMapping("/api/specie")
public class SpecieController {

    private final SpecieService servizio;
    private final AcquariService acquari;

    SpecieController(SpecieService servizio, AcquariService acquari) {
        this.servizio = servizio;
        this.acquari = acquari;
    }

    @GetMapping
    List<Specie> tutte(@AuthenticationPrincipal Jwt utente) {
        return servizio.tutte(utente.getSubject());
    }

    @GetMapping("/{id}")
    Specie una(@AuthenticationPrincipal Jwt utente, @PathVariable String id) {
        return servizio.una(utente.getSubject(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Specie crea(@AuthenticationPrincipal Jwt utente, @Valid @RequestBody SpecieRequest richiesta) {
        return servizio.crea(utente.getSubject(), richiesta);
    }

    @PutMapping("/{id}")
    Specie modifica(
            @AuthenticationPrincipal Jwt utente,
            @PathVariable String id,
            @Valid @RequestBody SpecieRequest richiesta) {
        return servizio.modifica(utente.getSubject(), id, richiesta);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void elimina(@AuthenticationPrincipal Jwt utente, @PathVariable String id) {
        String dove = acquari.acquarioCheOspita(utente.getSubject(), id);
        if (dove != null) {
            throw ErroreApi.conflitto(
                    "Questo pesce è nell'acquario \"" + dove + "\": toglilo prima da lì");
        }
        servizio.elimina(utente.getSubject(), id);
    }

    @PostMapping("/importa")
    SpecieService.EsitoImportazione importa(
            @AuthenticationPrincipal Jwt utente, @RequestParam("file") MultipartFile file)
            throws IOException {
        return servizio.importa(utente.getSubject(), file.getBytes());
    }
}
