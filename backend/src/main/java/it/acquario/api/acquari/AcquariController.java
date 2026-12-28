package it.acquario.api.acquari;

import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/acquari")
public class AcquariController {

    private final AcquariService servizio;

    AcquariController(AcquariService servizio) {
        this.servizio = servizio;
    }

    @GetMapping
    List<Acquario> tutti(@AuthenticationPrincipal Jwt utente) {
        return servizio.tutti(utente.getSubject());
    }

    @GetMapping("/{id}")
    Acquario uno(@AuthenticationPrincipal Jwt utente, @PathVariable String id) {
        return servizio.uno(utente.getSubject(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Acquario crea(
            @AuthenticationPrincipal Jwt utente, @Valid @RequestBody AcquarioRequest richiesta) {
        return servizio.salva(utente.getSubject(), null, richiesta);
    }

    @PutMapping("/{id}")
    Acquario modifica(
            @AuthenticationPrincipal Jwt utente,
            @PathVariable String id,
            @Valid @RequestBody AcquarioRequest richiesta) {
        return servizio.salva(utente.getSubject(), id, richiesta);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void elimina(@AuthenticationPrincipal Jwt utente, @PathVariable String id) {
        servizio.elimina(utente.getSubject(), id);
    }

    @GetMapping("/{id}/misurazioni")
    List<Misurazione> misurazioni(@AuthenticationPrincipal Jwt utente, @PathVariable String id) {
        return servizio.misurazioni(utente.getSubject(), id);
    }

    @PostMapping("/{id}/misurazioni")
    @ResponseStatus(HttpStatus.CREATED)
    Misurazione misura(
            @AuthenticationPrincipal Jwt utente,
            @PathVariable String id,
            @Valid @RequestBody MisurazioneRequest richiesta) {
        return servizio.misura(utente.getSubject(), id, richiesta);
    }

    @DeleteMapping("/{id}/misurazioni/{misuraId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void eliminaMisura(
            @AuthenticationPrincipal Jwt utente,
            @PathVariable String id,
            @PathVariable String misuraId) {
        servizio.eliminaMisura(utente.getSubject(), id, misuraId);
    }
}
