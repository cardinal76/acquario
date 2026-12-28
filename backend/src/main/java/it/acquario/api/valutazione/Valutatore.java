package it.acquario.api.valutazione;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Numeri;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.acquari.Acquario;
import it.acquario.api.acquari.Misurazione;
import it.acquario.api.specie.Specie;
import it.acquario.api.valutazione.Valutazione.Esito;
import it.acquario.api.valutazione.Valutazione.GiudizioPesce;
import it.acquario.api.valutazione.Valutazione.StatoParametro;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dai valori misurati al giudizio. Di ogni parametro conta l'ultima misura,
 * anche se fatta in giorni diversi, purche' non sia troppo vecchia. Nessuna
 * dipendenza da Spring o Mongo: e' tutto qui e si prova da solo.
 */
final class Valutatore {

    private record Letto(double valore, Instant data) {}

    private final Acquario acquario;
    private final List<Specie> specie;
    private final Instant adesso;
    private final Map<Parametro, Letto> ultimi = new EnumMap<>(Parametro.class);
    /** I parametri su cui i pesci in vasca vogliono valori che non si incrociano. */
    private final Set<Parametro> opposti = EnumSet.noneOf(Parametro.class);
    /** Solo le misure ancora buone: su queste si giudica. */
    private final Map<Parametro, Double> validi = new EnumMap<>(Parametro.class);

    private Valutatore(
            Acquario acquario, List<Specie> specie, List<Misurazione> misure, Instant adesso) {
        this.acquario = acquario;
        this.specie = specie;
        this.adesso = adesso;
        misure.stream()
                .sorted(Comparator.comparing(Misurazione::data).reversed())
                .forEach(
                        misura ->
                                misura.valori()
                                        .forEach(
                                                (p, v) -> {
                                                    if (p.vale(acquario.acqua())) {
                                                        ultimi.putIfAbsent(
                                                                p, new Letto(v, misura.data()));
                                                    }
                                                }));
        ultimi.forEach(
                (p, letto) -> {
                    if (!scaduto(p, letto)) {
                        validi.put(p, letto.valore());
                    }
                });
    }

    static Valutazione valuta(
            Acquario acquario, List<Specie> specie, List<Misurazione> misure, Instant adesso) {
        return new Valutatore(acquario, specie, misure, adesso).valuta();
    }

    private Valutazione valuta() {
        Map<String, Integer> quantita = new LinkedHashMap<>();
        acquario.pesci().forEach(o -> quantita.put(o.specieId(), o.quantita()));
        List<Specie> inVasca =
                specie.stream()
                        .filter(s -> quantita.containsKey(s.id()) && s.acqua() == acquario.acqua())
                        .toList();

        List<String> incompatibilita = new ArrayList<>();
        Map<Parametro, Intervallo> obiettivi = obiettivi(inVasca, incompatibilita);

        Double ph = validi.get(Parametro.PH);
        Double temperatura = validi.get(Parametro.TEMPERATURA);
        Double kh = validi.get(Parametro.KH);
        Double ammonio = validi.get(Parametro.AMMONIO);
        Double libera =
                ammonio != null && ph != null && temperatura != null
                        ? Chimica.ammoniacaLibera(ammonio, ph, temperatura)
                        : null;
        // In mare il pH non dipende solo dai carbonati: la stima non vale.
        Double co2 =
                kh != null && ph != null && acquario.acqua() == TipoAcqua.DOLCE
                        ? Chimica.co2(kh, ph)
                        : null;

        List<StatoParametro> stati = new ArrayList<>();
        ultimi.forEach((p, letto) -> stati.add(stato(p, letto, obiettivi.get(p), libera)));

        Livello livello =
                stati.stream()
                        .filter(s -> !s.scaduto())
                        .map(StatoParametro::livello)
                        .reduce(Livello::peggiore)
                        .orElse(null);

        Map<Parametro, Livello> livelli = new EnumMap<>(Parametro.class);
        stati.stream().filter(s -> !s.scaduto()).forEach(s -> livelli.put(s.parametro(), s.livello()));

        List<GiudizioPesce> pesci =
                specie.stream()
                        .map(s -> giudizio(s, quantita.getOrDefault(s.id(), 0), libera))
                        .sorted(
                                Comparator.comparing((GiudizioPesce g) -> g.quantita() == 0)
                                        .thenComparing(GiudizioPesce::nome, String::compareToIgnoreCase))
                        .toList();

        return new Valutazione(
                livello,
                stati,
                libera,
                co2,
                pesci,
                incompatibilita,
                new Correttore(acquario, validi, obiettivi, livelli, co2).correzioni());
    }

    private boolean scaduto(Parametro parametro, Letto letto) {
        return Duration.between(letto.data(), adesso)
                        .compareTo(Duration.ofDays(parametro.giorniValidita()))
                > 0;
    }

    /**
     * L'acqua che va bene a tutti i pesci in vasca insieme, cioe' l'incrocio dei
     * loro intervalli. Se non si incrociano, nessuna correzione puo' riuscire: lo
     * si dice e per quel parametro restano i valori generali.
     */
    private Map<Parametro, Intervallo> obiettivi(
            List<Specie> inVasca, List<String> incompatibilita) {
        Map<Parametro, Intervallo> obiettivi = new EnumMap<>(Parametro.class);
        for (Parametro parametro : Parametro.values()) {
            if (!parametro.vale(acquario.acqua())) {
                continue;
            }
            Specie esigenteSotto = null;
            Specie esigenteSopra = null;
            Double min = null;
            Double max = null;
            for (Specie s : inVasca) {
                Intervallo suo = s.intervalli().get(parametro);
                if (suo == null) {
                    continue;
                }
                if (suo.min() != null && (min == null || suo.min() > min)) {
                    min = suo.min();
                    esigenteSotto = s;
                }
                if (suo.max() != null && (max == null || suo.max() < max)) {
                    max = suo.max();
                    esigenteSopra = s;
                }
            }
            Intervallo generale = Soglie.generale(parametro, acquario.acqua());
            if (min != null && max != null && min > max) {
                opposti.add(parametro);
                incompatibilita.add(
                        "%s: %s vuole almeno %s, %s al massimo %s. Non esiste un valore buono per tutti e due."
                                .formatted(
                                        parametro.etichetta(),
                                        esigenteSotto.nome(),
                                        parametro.conUnita(min),
                                        esigenteSopra.nome(),
                                        parametro.conUnita(max)));
            } else if (min != null || max != null) {
                obiettivi.put(parametro, new Intervallo(min, max));
                continue;
            }
            Soglie.Inquinante inquinante = Soglie.inquinante(parametro, acquario.acqua());
            if (inquinante != null) {
                obiettivi.put(parametro, new Intervallo(null, inquinante.buono()));
            } else if (generale != null) {
                obiettivi.put(parametro, generale);
            }
        }
        // Un pesce che sopporta 80 mg/l di nitrati non rende buona quell'acqua,
        // e per i veleni il minimo non ha senso.
        obiettivi.replaceAll(
                (parametro, obiettivo) -> {
                    Soglie.Inquinante i = Soglie.inquinante(parametro, acquario.acqua());
                    if (i == null) {
                        return obiettivo;
                    }
                    return new Intervallo(
                            null,
                            obiettivo.max() == null
                                    ? i.buono()
                                    : Math.min(obiettivo.max(), i.buono()));
                });
        return obiettivi;
    }

    private StatoParametro stato(
            Parametro parametro, Letto letto, Intervallo obiettivo, Double libera) {
        double valore = letto.valore();
        boolean scaduto = scaduto(parametro, letto);
        Livello livello = Livello.OK;
        String messaggio = obiettivo == null ? "Nessun pesce in vasca ha indicato un valore" : "Va bene";

        if (parametro == Parametro.AMMONIO) {
            livello = livelloAmmonio(valore, scaduto ? null : libera);
            messaggio = messaggioAmmonio(livello, scaduto ? null : libera);
        } else if (obiettivo == null && opposti.contains(parametro)) {
            livello = Livello.ATTENZIONE;
            messaggio = "I pesci in vasca vogliono valori opposti";
        } else if (obiettivo != null) {
            double fuori = obiettivo.distanza(valore);
            if (fuori != 0) {
                livello = livelloFuori(parametro, fuori);
                messaggio =
                        "%s: serve %s"
                                .formatted(
                                        fuori < 0 ? "Troppo basso" : "Troppo alto",
                                        obiettivo.testo(parametro.unita()));
            }
            Soglie.Inquinante inquinante = Soglie.inquinante(parametro, acquario.acqua());
            if (inquinante != null) {
                livello =
                        fuori == 0
                                ? Livello.OK
                                : Livello.ATTENZIONE.peggiore(inquinante.livello(valore));
            }
        }
        if (scaduto) {
            messaggio = "Misura vecchia: rifai il test";
        }
        return new StatoParametro(
                parametro, valore, letto.data(), scaduto, livello, messaggio, obiettivo);
    }

    private static Livello livelloFuori(Parametro parametro, double fuori) {
        return Math.abs(fuori) <= parametro.margine() + 1e-9
                ? Livello.ATTENZIONE
                : Livello.PERICOLO;
    }

    /**
     * Conta la parte libera, ma anche innocua l'ammoniaca non ci dovrebbe essere:
     * se c'e', il filtro non sta lavorando e basta un pH che sale.
     */
    private static Livello livelloAmmonio(double totale, Double libera) {
        if (libera == null) {
            return Soglie.AMMONIO_TOTALE.livello(totale);
        }
        Livello livello = Soglie.AMMONIACA_LIBERA.livello(libera);
        return totale > Soglie.AMMONIO_TOTALE.buono() ? livello.peggiore(Livello.ATTENZIONE) : livello;
    }

    private static String messaggioAmmonio(Livello livello, Double libera) {
        if (libera == null) {
            return livello == Livello.OK
                    ? "Va bene"
                    : "Troppo alto; con pH e temperatura si calcola quanto è tossico";
        }
        String parte = "ammoniaca tossica (NH₃) " + Numeri.testo(libera, 3) + " mg/l";
        return switch (livello) {
            case OK -> "Va bene: " + parte;
            case ATTENZIONE -> "Non dovrebbe esserci: " + parte;
            case PERICOLO -> "Tossico per i pesci: " + parte;
        };
    }

    private GiudizioPesce giudizio(Specie s, int quantita, Double libera) {
        List<String> motivi = new ArrayList<>();
        List<Parametro> mancanti = new ArrayList<>();
        List<String> avvisi = new ArrayList<>();
        if (s.acqua() != acquario.acqua()) {
            motivi.add(
                    s.acqua() == TipoAcqua.MARINO
                            ? "Vive in acqua di mare"
                            : "Vive in acqua dolce");
            return new GiudizioPesce(
                    s.id(), s.nome(), s.nomeScientifico(), quantita, Esito.NON_ADATTA, motivi, mancanti, avvisi);
        }

        Livello peggiore = Livello.OK;
        for (Parametro parametro : Parametro.values()) {
            if (!parametro.vale(acquario.acqua())) {
                continue;
            }
            Double valore = validi.get(parametro);
            Intervallo suo = s.intervalli().get(parametro);
            boolean serve = suo != null || parametro == Parametro.NITRITI || parametro == Parametro.AMMONIO;
            if (valore == null) {
                if (serve) {
                    mancanti.add(parametro);
                }
                continue;
            }

            double fuori = suo == null ? 0 : suo.distanza(valore);
            if (fuori != 0) {
                peggiore = peggiore.peggiore(livelloFuori(parametro, fuori));
                motivi.add(
                        "%s %s: vuole %s"
                                .formatted(
                                        parametro.etichetta(),
                                        parametro.conUnita(valore),
                                        suo.testo(parametro.unita())));
            }
            // I veleni valgono per tutti, anche per chi non li ha fra i suoi valori.
            Livello veleno = livelloVeleno(parametro, valore, libera);
            if (veleno != Livello.OK) {
                peggiore = peggiore.peggiore(veleno);
                if (fuori == 0) {
                    motivi.add(
                            "%s %s: %s"
                                    .formatted(
                                            parametro.etichetta(),
                                            parametro.conUnita(valore),
                                            veleno == Livello.PERICOLO
                                                    ? "tossico per qualunque pesce"
                                                    : "troppo alto per qualunque pesce"));
                }
            }
        }

        if (s.litriMinimi() != null && acquario.litri() < s.litriMinimi()) {
            avvisi.add("Vuole almeno " + s.litriMinimi() + " litri");
        }
        if (s.gruppoMinimo() != null && s.gruppoMinimo() > 1 && quantita < s.gruppoMinimo()) {
            avvisi.add("Va tenuto in gruppo di almeno " + s.gruppoMinimo());
        }

        Esito esito =
                switch (peggiore) {
                    case PERICOLO -> Esito.NON_ADATTA;
                    case ATTENZIONE -> Esito.AL_LIMITE;
                    case OK -> mancanti.isEmpty() ? Esito.ADATTA : Esito.DA_COMPLETARE;
                };
        return new GiudizioPesce(
                s.id(), s.nome(), s.nomeScientifico(), quantita, esito, motivi, mancanti, avvisi);
    }

    private Livello livelloVeleno(Parametro parametro, double valore, Double libera) {
        if (parametro == Parametro.AMMONIO) {
            return livelloAmmonio(valore, libera);
        }
        Soglie.Inquinante inquinante = Soglie.inquinante(parametro, acquario.acqua());
        if (inquinante == null || parametro == Parametro.FOSFATI) {
            // I fosfati fanno alghe, non avvelenano i pesci.
            return Livello.OK;
        }
        Livello livello = inquinante.livello(valore);
        return parametro.tossico() || livello == Livello.OK ? livello : Livello.ATTENZIONE;
    }
}
