package it.acquario.api.valutazione;

import it.acquario.api.acquari.AcquariService;
import it.acquario.api.specie.SpecieService;
import java.time.Clock;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ValutazioneController {

    private final AcquariService acquari;
    private final SpecieService specie;
    private final Clock orologio;

    ValutazioneController(AcquariService acquari, SpecieService specie, Clock orologio) {
        this.acquari = acquari;
        this.specie = specie;
        this.orologio = orologio;
    }

    @GetMapping("/api/acquari/{id}/valutazione")
    Valutazione valutazione(@AuthenticationPrincipal Jwt utente, @PathVariable String id) {
        String proprietario = utente.getSubject();
        return Valutatore.valuta(
                acquari.uno(proprietario, id),
                specie.tutte(proprietario),
                acquari.misurazioni(proprietario, id),
                orologio.instant());
    }
}
