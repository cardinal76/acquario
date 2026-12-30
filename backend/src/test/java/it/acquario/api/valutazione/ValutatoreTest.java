package it.acquario.api.valutazione;

import static it.acquario.api.acqua.Parametro.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.acquari.Acquario;
import it.acquario.api.acquari.Misurazione;
import it.acquario.api.specie.Specie;
import it.acquario.api.valutazione.Valutazione.Correzione;
import it.acquario.api.valutazione.Valutazione.Esito;
import it.acquario.api.valutazione.Valutazione.GiudizioPesce;
import it.acquario.api.valutazione.Valutazione.StatoParametro;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ValutatoreTest {

    private static final Instant ADESSO = Instant.parse("2026-12-28T12:00:00Z");

    private static final Specie NEON =
            specie("neon", Map.of(TEMPERATURA, i(20, 26), PH, i(5, 7), KH, i(1, 6)), 60, 10);
    private static final Specie GUPPY =
            specie("guppy", Map.of(TEMPERATURA, i(22, 28), PH, i(7, 8.2), KH, i(6, 15)), 40, 3);
    private static final Specie CICLIDE =
            specie("ciclide", Map.of(PH, i(7.8, 8.6)), 200, null);

    private static final Map<Parametro, Double> BUONA =
            Map.of(TEMPERATURA, 24.0, PH, 6.8, KH, 4.0, AMMONIO, 0.0, NITRITI, 0.0, NITRATI, 10.0);

    @Test
    void acquaBuonaPerIlNeonENonPerIlGuppy() {
        Valutazione v = valuta(vasca(100, Map.of(), NEON), List.of(NEON, GUPPY), BUONA);

        assertThat(v.livello()).isEqualTo(Livello.OK);
        assertThat(v.correzioni()).isEmpty();
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.ADATTA);
        assertThat(pesce(v, "neon").quantita()).isEqualTo(10);
        // pH 6,8 contro 7: al limite. KH 4 contro 6: fuori.
        assertThat(pesce(v, "guppy").esito()).isEqualTo(Esito.NON_ADATTA);
        assertThat(pesce(v, "guppy").motivi())
                .containsExactlyInAnyOrder("pH 6,8: vuole 7–8,2", "KH 4 °dKH: vuole 6–15 °dKH");
    }

    @Test
    void appenaFuoriEAlLimite() {
        Valutazione v = valuta(vasca(100, Map.of()), List.of(NEON), con(PH, 7.3));
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.AL_LIMITE);
        v = valuta(vasca(100, Map.of()), List.of(NEON), con(PH, 7.4));
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.NON_ADATTA);
    }

    @Test
    void senzaNitritiNonSiDiceCheVaBene() {
        Valutazione v =
                valuta(
                        vasca(100, Map.of()),
                        List.of(NEON),
                        Map.of(TEMPERATURA, 24.0, PH, 6.8, KH, 4.0, AMMONIO, 0.0));
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.DA_COMPLETARE);
        assertThat(pesce(v, "neon").mancanti()).containsExactly(NITRITI);
    }

    @Test
    void iNitritiAltiSonoTossiciPerTuttiEVengonoPrimi() {
        Valutazione v =
                valuta(
                        vasca(100, Map.of(), NEON),
                        List.of(NEON),
                        Map.of(TEMPERATURA, 24.0, PH, 7.6, KH, 4.0, NITRITI, 1.0));
        assertThat(v.livello()).isEqualTo(Livello.PERICOLO);
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.NON_ADATTA);
        assertThat(v.correzioni().getFirst().parametro()).isEqualTo(NITRITI);
        assertThat(v.correzioni().getFirst().urgente()).isTrue();
        assertThat(v.correzioni().getFirst().passi().getFirst()).contains("50%", "50 litri");
    }

    @Test
    void loStessoAmmonioEPiuTossicoConIlPhAlto() {
        // A 25 °C e pH 8 e' NH3 circa il 5,4% del totale (tabelle di Emerson).
        assertThat(Chimica.ammoniacaLibera(1, 8, 25)).isCloseTo(0.054, within(0.001));

        assertThat(stato(valuta(vasca(100, Map.of()), List.of(), Map.of(TEMPERATURA, 25.0, PH, 8.5, AMMONIO, 0.5)), AMMONIO).livello())
                .isEqualTo(Livello.PERICOLO);
        assertThat(stato(valuta(vasca(100, Map.of()), List.of(), Map.of(TEMPERATURA, 25.0, PH, 6.5, AMMONIO, 0.5)), AMMONIO).livello())
                .isEqualTo(Livello.ATTENZIONE);
        assertThat(stato(valuta(vasca(100, Map.of()), List.of(), Map.of(AMMONIO, 2.0)), AMMONIO).livello())
                .isEqualTo(Livello.PERICOLO);
    }

    @Test
    void ilBicarbonatoSiCalcolaSuiLitriESiDivideInGiorni() {
        // Da 1 a 3 °dKH in 100 litri: 2 x 100 x 0,02996 = 6 g.
        Correzione kh = correzione(valuta(vasca(100, Map.of()), List.of(), Map.of(KH, 1.0)), KH);
        assertThat(kh.passi().getFirst()).contains("6 g", "2 giorni", "3 g al giorno");
        assertThat(kh.avvertenze()).anyMatch(a -> a.contains("misura l'ammonio"));
    }

    @Test
    void ilKhAltoSiAbbassaConOsmosiEPoiConLaMiscela() {
        Specie dolce = specie("dolce", Map.of(PH, i(5.5, 7)), null, null);
        Map<Parametro, Double> valori = Map.of(PH, 7.8, KH, 10.0);
        // Da 10 a 4 con cambi del 20%: 8 - 6,4 - 5,1 - 4,1 - 3,3, quindi cinque.
        Correzione ph =
                correzione(valuta(vasca(100, Map.of(KH, 12.0), dolce), List.of(dolce), valori), PH);
        assertThat(ph.passi()).anyMatch(p -> p.contains("fino a 4 °dKH"));
        assertThat(ph.passi()).anyMatch(p -> p.contains("5 cambi del 20% (20 litri"));
        assertThat(ph.passi()).anyMatch(p -> p.contains("67% di osmosi e il 33%"));
        assertThat(ph.avvertenze()).anyMatch(a -> a.contains("GH+")).anyMatch(a -> a.contains("sotto 3"));

        // Senza i valori del rubinetto la miscela non si inventa: si chiede di misurarla.
        ph = correzione(valuta(vasca(100, Map.of(), dolce), List.of(dolce), valori), PH);
        assertThat(ph.passi()).anyMatch(p -> p.contains("Misura il suo KH"));

        // Chi vuole un KH piu' basso di 3 non deve leggere due consigli opposti.
        Specie tenero = specie("tenero", Map.of(KH, i(0, 2)), null, null);
        Correzione kh =
                correzione(valuta(vasca(100, Map.of(), tenero), List.of(tenero), Map.of(KH, 6.0)), KH);
        assertThat(kh.avvertenze()).noneMatch(a -> a.contains("sotto 3"));
    }

    @Test
    void iCambiPerINitratiTengonoContoDellAcquaNuova() {
        // Da 40 a 25 con acqua a zero: 37,5%, oltre il 30%, quindi due cambi.
        assertThat(Chimica.cambio(40, 25, 0, 0.3)).isEqualTo(new Chimica.Cambio(2, 0.3));
        assertThat(40 * 0.7 * 0.7).isLessThan(25);
        // Da 30 a 25: 16,7%, arrotondato al 20.
        assertThat(Chimica.cambio(30, 25, 0, 0.3)).isEqualTo(new Chimica.Cambio(1, 0.2));
        assertThat(Chimica.cambio(40, 25, 25, 0.3)).isNull();

        Correzione conRubinetto =
                correzione(
                        valuta(vasca(200, Map.of(NITRATI, 30.0)), List.of(), Map.of(NITRATI, 40.0)),
                        NITRATI);
        assertThat(conRubinetto.passi().getFirst()).contains("2 cambi del 30% (60 litri", "osmosi");
        assertThat(conRubinetto.avvertenze()).anyMatch(a -> a.contains("30 mg/l"));
    }

    @Test
    void lObiettivoEQuelloCheVaBeneATuttiIPesciInVasca() {
        Valutazione v = valuta(vasca(100, Map.of(), NEON, GUPPY), List.of(NEON, GUPPY), BUONA);
        assertThat(stato(v, TEMPERATURA).obiettivo()).isEqualTo(new Intervallo(22.0, 26.0));
        assertThat(stato(v, PH).obiettivo()).isEqualTo(new Intervallo(7.0, 7.0));
        assertThat(v.incompatibilita()).isEmpty();
    }

    @Test
    void pesciConPhOppostiSonoIncompatibiliENonSiCorregge() {
        Valutazione v = valuta(vasca(300, Map.of(), NEON, CICLIDE), List.of(NEON, CICLIDE), BUONA);
        assertThat(v.incompatibilita()).singleElement().asString().contains("pH", "ciclide", "neon");
        assertThat(stato(v, PH).livello()).isEqualTo(Livello.ATTENZIONE);
        assertThat(v.correzioni()).noneMatch(c -> c.parametro() == PH);
    }

    @Test
    void contaLUltimaMisuraDiOgniParametroMaNonQuelleVecchie() {
        Valutazione v =
                Valutatore.valuta(
                        vasca(100, Map.of()),
                        List.of(NEON),
                        List.of(
                                misura(20, BUONA),
                                misura(1, Map.of(PH, 6.5))),
                        ADESSO);
        assertThat(stato(v, PH).valore()).isEqualTo(6.5);
        assertThat(stato(v, KH).scaduto()).isFalse();
        // I nitriti di venti giorni fa non dicono niente su oggi.
        assertThat(stato(v, NITRITI).scaduto()).isTrue();
        assertThat(pesce(v, "neon").mancanti()).containsExactly(AMMONIO, NITRITI);
    }

    @Test
    void litriEGruppoSonoAvvisiSeparatiDallAcqua() {
        Valutazione v = valuta(vasca(30, Map.of()), List.of(NEON), BUONA);
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.ADATTA);
        assertThat(pesce(v, "neon").avvisiVasca())
                .containsExactly("Vuole almeno 60 litri", "Va tenuto in gruppo di almeno 10");
    }

    @Test
    void unPesceMarinoNonVaInAcquaDolce() {
        Specie marino =
                new Specie("m", "io", "m", "Pagliaccio", null, TipoAcqua.MARINO, Map.of(PH, i(6, 9)), null, null, null);
        assertThat(pesce(valuta(vasca(100, Map.of()), List.of(marino), BUONA), "m").esito())
                .isEqualTo(Esito.NON_ADATTA);
    }

    @Test
    void senzaMisureNonCEGiudizio() {
        Valutazione v = Valutatore.valuta(vasca(100, Map.of(), NEON), List.of(NEON), List.of(), ADESSO);
        assertThat(v.livello()).isNull();
        assertThat(pesce(v, "neon").esito()).isEqualTo(Esito.DA_COMPLETARE);
    }

    /** Ogni parametro, a ogni valore possibile: mai un'eccezione, mai un testo rotto. */
    @ParameterizedTest
    @EnumSource(TipoAcqua.class)
    void ogniValorePossibileHaUnaRispostaSensata(TipoAcqua acqua) {
        for (Parametro p : Parametro.values()) {
            if (!p.vale(acqua)) {
                continue;
            }
            Specie esigente =
                    new Specie("e", "io", "e", "Esigente", null, acqua,
                            Map.of(p, i(p.minimo() + (p.massimo() - p.minimo()) * 0.4, p.minimo() + (p.massimo() - p.minimo()) * 0.5)),
                            null, null, null);
            for (List<Specie> pesci : List.of(List.<Specie>of(), List.of(esigente))) {
                for (Map<Parametro, Double> cambi : List.of(Map.<Parametro, Double>of(), Map.of(p, p.massimo()))) {
                    for (int passo = 0; passo <= 40; passo++) {
                        double valore = p.minimo() + (p.massimo() - p.minimo()) * passo / 40;
                        Acquario a =
                                new Acquario("a", "io", "v", acqua, 100, cambi,
                                        pesci.stream().map(s -> new Acquario.Ospite(s.id(), 1)).toList(), null);
                        Valutazione v = valuta(a, pesci, Map.of(p, valore));
                        boolean fuori = stato(v, p).livello() != Livello.OK;
                        assertThat(v.correzioni()).as("%s = %s", p, valore).hasSize(fuori ? 1 : 0);
                        v.correzioni().forEach(c -> {
                            assertThat(c.passi()).isNotEmpty();
                            assertThat(c.passi() + "" + c.avvertenze())
                                    .doesNotContain("null", "NaN", "Infinity", "%%")
                                    .doesNotContainPattern("-\\d");
                        });
                    }
                }
            }
        }
    }

    private static Valutazione valuta(Acquario a, List<Specie> specie, Map<Parametro, Double> valori) {
        return Valutatore.valuta(a, specie, List.of(misura(0, valori)), ADESSO);
    }

    private static Misurazione misura(int giorniFa, Map<Parametro, Double> valori) {
        return new Misurazione("x", "a", ADESSO.minus(Duration.ofDays(giorniFa)), valori, null);
    }

    private static Map<Parametro, Double> con(Parametro p, double valore) {
        var valori = new java.util.EnumMap<>(BUONA);
        valori.put(p, valore);
        return valori;
    }

    private static Acquario vasca(double litri, Map<Parametro, Double> cambi, Specie... pesci) {
        return new Acquario("a", "io", "Vasca", TipoAcqua.DOLCE, litri, cambi,
                List.of(pesci).stream().map(s -> new Acquario.Ospite(s.id(), 10)).toList(), null);
    }

    private static Specie specie(String nome, Map<Parametro, Intervallo> intervalli, Integer litri, Integer gruppo) {
        return new Specie(nome, "io", nome, nome, null, TipoAcqua.DOLCE, intervalli, litri, gruppo, null);
    }

    private static Intervallo i(double min, double max) {
        return new Intervallo(min, max);
    }

    private static GiudizioPesce pesce(Valutazione v, String id) {
        return v.pesci().stream().filter(g -> g.specieId().equals(id)).findFirst().orElseThrow();
    }

    private static StatoParametro stato(Valutazione v, Parametro p) {
        return v.parametri().stream().filter(s -> s.parametro() == p).findFirst().orElseThrow();
    }

    private static Correzione correzione(Valutazione v, Parametro p) {
        return v.correzioni().stream().filter(c -> c.parametro() == p).findFirst().orElseThrow();
    }
}
