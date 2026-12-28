package it.acquario.api.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.acquari.AcquariRepository;
import it.acquario.api.acquari.Acquario;
import it.acquario.api.acquari.MisurazioniRepository;
import it.acquario.api.specie.SpecieRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = "spring.data.mongodb.auto-index-creation=false")
@AutoConfigureMockMvc
class ApiTest {

    @Autowired MockMvc mvc;
    @MockitoBean AcquariRepository acquari;
    @MockitoBean MisurazioniRepository misurazioni;
    @MockitoBean SpecieRepository specie;

    @BeforeEach
    void vascaDiAnna() {
        when(acquari.findByIdAndProprietario("a1", "anna")).thenReturn(Optional.of(
                new Acquario("a1", "anna", "Salotto", TipoAcqua.DOLCE, 100, Map.of(), List.of(), null)));
        when(misurazioni.save(any())).thenAnswer(c -> c.getArgument(0));
    }

    @Test
    void senzaLoginNonSiEntra() throws Exception {
        mvc.perform(get("/api/acquari")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/parametri")).andExpect(status().isUnauthorized());
    }

    @Test
    void lAcquarioDiUnAltroNonEsiste() throws Exception {
        mvc.perform(get("/api/acquari/a1").with(utente("anna"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.proprietario").doesNotExist());
        mvc.perform(get("/api/acquari/a1").with(utente("bruno"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/acquari/a1/valutazione").with(utente("bruno"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/acquari/a1/misurazioni").with(utente("bruno"))).andExpect(status().isNotFound());
        mvc.perform(misura("{\"valori\":{\"PH\":7}}").with(utente("bruno"))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/acquari/a1").with(utente("bruno"))).andExpect(status().isNotFound());
        mvc.perform(put("/api/acquari/a1").with(utente("bruno")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"mio\",\"acqua\":\"DOLCE\",\"litri\":10}")).andExpect(status().isNotFound());
        verify(acquari, never()).save(any());
        verify(acquari, never()).delete(any());
        verify(misurazioni, never()).save(any());
    }

    @Test
    void leMisureImpossibiliSiRifiutano() throws Exception {
        rifiutata("{\"valori\":{\"PH\":72}}", "pH: 72 non è un valore possibile");
        rifiutata("{\"valori\":{\"SALINITA\":35}}", "Salinità non si misura in questo tipo di acquario");
        rifiutata("{\"valori\":{}}", "Inserisci almeno un valore");
        rifiutata("{\"valori\":{\"PH\":null}}", "Inserisci almeno un valore");
        rifiutata("{\"valori\":{\"PH\":7},\"data\":\"2999-01-01T00:00:00Z\"}", "La data della misura è nel futuro");
        rifiutata("{\"valori\":{\"BOH\":7}}", "I dati inviati non sono leggibili");
        mvc.perform(misura("{\"valori\":{\"PH\":7.2}}").with(utente("anna"))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.valori.PH").value(7.2));
    }

    private void rifiutata(String corpo, String errore) throws Exception {
        mvc.perform(misura(corpo).with(utente("anna"))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errore").value(errore));
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder misura(String corpo) {
        return post("/api/acquari/a1/misurazioni").contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    private static RequestPostProcessor utente(String sub) {
        return jwt().jwt(j -> j.subject(sub));
    }
}
