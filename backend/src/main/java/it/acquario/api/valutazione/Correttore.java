package it.acquario.api.valutazione;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Numeri;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.acquari.Acquario;
import it.acquario.api.valutazione.Valutazione.Correzione;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Cosa fare per ogni valore fuori posto, con le quantita' calcolate sui litri
 * della vasca. Regola di fondo: ai pesci fa piu' male uno sbalzo che un valore
 * un po' sbagliato, quindi ogni dose e' divisa in giorni.
 */
final class Correttore {

    private static final double CAMBIO_NORMALE = 0.30;
    private static final double CAMBIO_URGENTE = 0.50;
    /** Con l'osmosi cambiano anche KH e pH: a piccoli passi. */
    private static final double CAMBIO_OSMOSI = 0.20;
    /** Fin dove abbassare il KH quando e' lui a tenere alto il pH. */
    private static final double KH_STABILE = 4;
    private static final double CAMBIO_SALINITA = 0.10;

    private final Acquario acquario;
    private final Map<Parametro, Double> valori;
    private final Map<Parametro, Intervallo> obiettivi;
    private final Map<Parametro, Livello> livelli;
    private final Double co2;

    Correttore(
            Acquario acquario,
            Map<Parametro, Double> valori,
            Map<Parametro, Intervallo> obiettivi,
            Map<Parametro, Livello> livelli,
            Double co2) {
        this.acquario = acquario;
        this.valori = valori;
        this.obiettivi = obiettivi;
        this.livelli = livelli;
        this.co2 = co2;
    }

    List<Correzione> correzioni() {
        List<Correzione> correzioni = new ArrayList<>();
        livelli.forEach(
                (parametro, livello) -> {
                    // Senza obiettivo i pesci vogliono valori opposti: non c'e' dove andare.
                    if (livello != Livello.OK
                            && (parametro == Parametro.AMMONIO || obiettivi.containsKey(parametro))) {
                        correzioni.add(correzione(parametro, valori.get(parametro)));
                    }
                });
        correzioni.sort(
                Comparator.comparing((Correzione c) -> !c.urgente())
                        .thenComparing(c -> !c.parametro().tossico())
                        // Prima il KH e poi il pH: e' il primo a tenere fermo il secondo.
                        .thenComparing(c -> c.parametro() != Parametro.KH)
                        .thenComparing(Correzione::parametro));
        return correzioni;
    }

    private Correzione correzione(Parametro parametro, double valore) {
        Intervallo obiettivo = obiettivi.get(parametro);
        boolean basso =
                obiettivo != null && obiettivo.min() != null && valore < obiettivo.min();
        return switch (parametro) {
            case AMMONIO, NITRITI -> veleno(parametro, valore);
            case CLORO -> cloro(valore);
            case NITRATI, FOSFATI -> nutrienti(parametro, valore, obiettivo.max());
            case TEMPERATURA -> temperatura(valore, obiettivo, basso);
            case PH -> basso ? phBasso(valore, obiettivo) : phAlto(valore, obiettivo);
            case KH -> basso ? khBasso(valore, obiettivo) : conOsmosi(parametro, valore, obiettivo);
            case GH, CONDUCIBILITA ->
                    basso
                            ? saliBassi(parametro, valore, obiettivo)
                            : conOsmosi(parametro, valore, obiettivo);
            case SALINITA -> salinita(valore, obiettivo, basso);
            case CALCIO, MAGNESIO -> mineraliMarini(parametro, valore, obiettivo, basso);
        };
    }

    private Correzione veleno(Parametro parametro, double valore) {
        boolean urgente = livelli.get(parametro) == Livello.PERICOLO;
        List<String> passi = new ArrayList<>();
        passi.add(
                urgente
                        ? "Cambia subito il 50%% dell'acqua (%s), alla stessa temperatura e con il biocondizionatore. Rifai il test dopo qualche ora e, se il valore è ancora alto, ripeti ogni giorno."
                                .formatted(litri(CAMBIO_URGENTE))
                        : "Cambia il 30%% dell'acqua (%s), alla stessa temperatura e con il biocondizionatore. Rifai il test domani."
                                .formatted(litri(CAMBIO_NORMALE)));
        passi.add("Sospendi il cibo per 1–2 giorni, poi riprendi con poco.");
        passi.add("Aumenta l'aerazione: aeratore, oppure uscita del filtro verso la superficie.");
        passi.add(
                "Controlla che il filtro giri. Se è intasato, sciacqua le spugne solo in acqua tolta dalla vasca: quella del rubinetto uccide i batteri.");
        passi.add("Cerca pesci morti, avanzi di cibo e foglie marce e toglili.");
        passi.add("Aggiungi batteri per il filtro e non inserire altri pesci finché il valore non torna a zero.");

        List<String> avvertenze = new ArrayList<>();
        if (parametro == Parametro.AMMONIO) {
            avvertenze.add(
                    "Non alzare il pH né la temperatura finché c'è ammonio: ne diventa tossica una parte più grande.");
        }
        avvisaAcquaNuova(parametro, valore, avvertenze);
        return new Correzione(
                parametro,
                urgente,
                parametro == Parametro.AMMONIO ? "Elimina l'ammonio" : "Elimina i nitriti",
                parametro == Parametro.AMMONIO
                        ? "Vuol dire che il filtro non riesce a smaltire lo sporco: vasca giovane, troppo cibo o filtro rovinato."
                        : "Impediscono al sangue dei pesci di portare ossigeno. Compaiono con il filtro non ancora maturo o danneggiato.",
                passi,
                avvertenze);
    }

    private Correzione cloro(double valore) {
        List<String> avvertenze = new ArrayList<>();
        avvisaAcquaNuova(Parametro.CLORO, valore, avvertenze);
        return new Correzione(
                Parametro.CLORO,
                true,
                "Elimina il cloro",
                "Brucia le branchie e uccide i batteri del filtro. Arriva dall'acqua del rubinetto non trattata.",
                List.of(
                        "Metti subito in vasca il biocondizionatore (anticloro), nella dose dell'etichetta per %s litri."
                                .formatted(Numeri.testo(acquario.litri(), 0)),
                        "Aumenta l'aerazione: il cloro se ne va anche così.",
                        "Nei prossimi giorni controlla ammonio e nitriti: il filtro può averne risentito."),
                avvertenze);
    }

    private Correzione nutrienti(Parametro parametro, double valore, double massimo) {
        List<String> passi = new ArrayList<>();
        List<String> avvertenze = new ArrayList<>();
        cambioAcqua(parametro, valore, massimo, passi, avvertenze);
        passi.add("Dai meno cibo: solo quello che finisce in un paio di minuti.");
        passi.add("Aspira il fondo e togli foglie morte e avanzi.");
        if (parametro == Parametro.NITRATI) {
            passi.add(
                    acquario.acqua() == TipoAcqua.DOLCE
                            ? "Aggiungi piante a crescita rapida: i nitrati sono il loro nutrimento."
                            : "Controlla lo schiumatoio e valuta un refugium con macroalghe.");
        } else {
            passi.add("Se risalgono, metti nel filtro una resina anti-fosfati.");
        }
        return new Correzione(
                parametro,
                false,
                parametro == Parametro.NITRATI ? "Abbassa i nitrati" : "Abbassa i fosfati",
                parametro == Parametro.NITRATI
                        ? "Si accumulano fra un cambio d'acqua e l'altro; alti a lungo indeboliscono i pesci e nutrono le alghe."
                        : "Vengono soprattutto dal cibo e fanno crescere le alghe.",
                passi,
                avvertenze);
    }

    private Correzione temperatura(double valore, Intervallo obiettivo, boolean bassa) {
        double arrivo = bassa ? obiettivo.min() : obiettivo.max();
        double gradi = Math.abs(arrivo - valore);
        String tempo =
                "Porta la temperatura a %s, non più di 1–2 °C al giorno: %s."
                        .formatted(
                                Parametro.TEMPERATURA.conUnita(arrivo),
                                giorni((int) Math.ceil(gradi / 1.5 - 1e-9)));
        return new Correzione(
                Parametro.TEMPERATURA,
                livelli.get(Parametro.TEMPERATURA) == Livello.PERICOLO,
                bassa ? "Alza la temperatura" : "Abbassa la temperatura",
                bassa
                        ? "Al freddo i pesci tropicali mangiano poco e si ammalano."
                        : "L'acqua calda contiene meno ossigeno.",
                bassa
                        ? List.of(
                                tempo,
                                "Controlla che il riscaldatore funzioni e che abbia circa 1 watt per litro (qui %s W)."
                                        .formatted(Numeri.testo(acquario.litri(), 0)),
                                "Verifica con un secondo termometro prima di toccare la regolazione.")
                        : List.of(
                                tempo,
                                "Aumenta subito l'aerazione.",
                                "Apri il coperchio, riduci le ore di luce e punta una ventola sulla superficie.",
                                "Controlla che il riscaldatore non sia rimasto acceso."),
                List.of("Niente ghiaccio o acqua molto più calda in vasca: lo sbalzo fa più danni."));
    }

    private Correzione phBasso(double valore, Intervallo obiettivo) {
        List<String> passi = new ArrayList<>();
        Double kh = valori.get(Parametro.KH);
        passi.add(
                "Porta il pH verso %s, al massimo 0,2–0,3 al giorno: %s."
                        .formatted(
                                Numeri.testo(obiettivo.min()),
                                giorni((int) Math.ceil((obiettivo.min() - valore) / 0.25 - 1e-9))));
        if (kh == null) {
            passi.add("Misura il KH: è il valore che tiene fermo il pH e quasi sempre la causa è lì.");
        } else if (livelli.get(Parametro.KH) != Livello.OK && kh < 4) {
            passi.add("Alza prima il KH (vedi la sua correzione): il pH sale di conseguenza.");
        } else {
            Intervallo limiteKh = obiettivi.get(Parametro.KH);
            boolean spazio = limiteKh == null || limiteKh.max() == null || kh + 1 <= limiteKh.max();
            if (spazio) {
                passi.add(
                        "Alza il KH di 1 grado con %s di bicarbonato di sodio, sciolto prima in un bicchiere d'acqua. Aspetta un giorno e rimisura."
                                .formatted(grammi(bicarbonato(1))));
            }
        }
        passi.add("Aumenta l'aerazione: fa uscire l'anidride carbonica, che abbassa il pH.");
        if (acquario.acqua() == TipoAcqua.DOLCE) {
            passi.add("Se usi un impianto di CO₂ riducilo, e togli torba, foglie di catappa e legni nuovi.");
        }

        List<String> avvertenze = new ArrayList<>();
        avvisaAmmonio(avvertenze);
        return new Correzione(
                Parametro.PH,
                livelli.get(Parametro.PH) == Livello.PERICOLO && valore < 5.5,
                "Alza il pH",
                "L'acqua è troppo acida per i pesci di questa vasca.",
                passi,
                avvertenze);
    }

    private Correzione phAlto(double valore, Intervallo obiettivo) {
        List<String> passi = new ArrayList<>();
        List<String> avvertenze = new ArrayList<>();
        Double kh = valori.get(Parametro.KH);
        passi.add(
                "Porta il pH verso %s, al massimo 0,2–0,3 al giorno: %s."
                        .formatted(
                                Numeri.testo(obiettivo.max()),
                                giorni((int) Math.ceil((valore - obiettivo.max()) / 0.25 - 1e-9))));
        if (acquario.acqua() == TipoAcqua.MARINO) {
            passi.add("Controlla di non aver esagerato con buffer o acqua di calce, e sospendili.");
            passi.add("Fai un cambio del 10%% (%s) con acqua marina preparata il giorno prima.".formatted(litri(0.10)));
        } else {
            if (kh == null) {
                passi.add("Misura il KH: se è alto, il pH non scende finché non si abbassa quello.");
            } else if (kh > 6) {
                double arrivo = khDaRaggiungere();
                passi.add(
                        "Il KH è %s e tiene su il pH: abbassalo fino a %s, poi fermati."
                                .formatted(
                                        Parametro.KH.conUnita(kh),
                                        Parametro.KH.conUnita(arrivo)));
                osmosiVerso(Parametro.KH, kh, arrivo, passi, avvertenze);
            }
            if (kh != null && kh < 4) {
                avvertenze.add("Il KH è basso: aggiungi poco alla volta e rimisura, perché il pH può crollare.");
            }
            passi.add("Aggiungi torba nel filtro, foglie di catappa o legni: acidificano poco alla volta.");
            passi.add("Con molte piante, un impianto di CO₂ abbassa il pH e le nutre.");
            passi.add("Controlla rocce e ghiaia: se una goccia di aceto le fa frizzare sono calcaree e alzano il pH.");
            avvertenze.add("Evita i prodotti \"pH minus\" con KH alto: il pH scende e poi risale di colpo.");
        }
        return new Correzione(
                Parametro.PH,
                false,
                "Abbassa il pH",
                "L'acqua è troppo basica per i pesci di questa vasca; a pH alto anche poco ammonio diventa tossico.",
                passi,
                avvertenze);
    }

    private Correzione khBasso(double valore, Intervallo obiettivo) {
        double mancano = obiettivo.min() - valore;
        int giorni = (int) Math.ceil(mancano - 1e-9);
        List<String> passi = new ArrayList<>();
        passi.add(
                giorni == 1
                        ? "Aggiungi %s di bicarbonato di sodio: servono %s per arrivare a %s."
                                .formatted(
                                        grammi(bicarbonato(mancano)),
                                        Parametro.KH.conUnita(mancano),
                                        Parametro.KH.conUnita(obiettivo.min()))
                        : "Servono in tutto %s di bicarbonato di sodio per salire di %s: dividili in %d giorni, circa %s al giorno."
                                .formatted(
                                        grammi(bicarbonato(mancano)),
                                        Parametro.KH.conUnita(mancano),
                                        giorni,
                                        grammi(bicarbonato(mancano / giorni))));
        passi.add("Sciogli la dose in un bicchiere d'acqua e versala piano vicino all'uscita del filtro.");
        passi.add("Misura KH e pH prima di ogni nuova dose.");
        passi.add(
                acquario.acqua() == TipoAcqua.DOLCE
                        ? "Per tenerlo stabile, usa nei cambi acqua con KH più alto o un po' di corallo sbriciolato nel filtro."
                        : "Per tenerlo stabile, valuta un dosaggio regolare: coralli e alghe calcaree lo consumano.");
        List<String> avvertenze = new ArrayList<>();
        avvertenze.add("Il bicarbonato alza anche il pH.");
        avvisaAmmonio(avvertenze);
        return new Correzione(
                Parametro.KH,
                livelli.get(Parametro.KH) == Livello.PERICOLO,
                "Alza il KH",
                "Con poco KH il pH non è stabile e può crollare in una notte.",
                passi,
                avvertenze);
    }

    private Correzione saliBassi(Parametro parametro, double valore, Intervallo obiettivo) {
        double mancano = obiettivo.min() - valore;
        List<String> passi = new ArrayList<>();
        passi.add(
                parametro == Parametro.GH
                        ? "Aggiungi un sale per GH (calcio e magnesio): devi salire di %s in %s litri. La dose per grado è sull'etichetta."
                                .formatted(
                                        parametro.conUnita(mancano),
                                        Numeri.testo(acquario.litri(), 0))
                        : "Aggiungi sali minerali per acqua dolce: devi salire di %s in %s litri. La dose è sull'etichetta."
                                .formatted(
                                        parametro.conUnita(mancano),
                                        Numeri.testo(acquario.litri(), 0)));
        passi.add(
                parametro == Parametro.GH
                        ? "Sali di 1–2 °dGH al giorno: %s."
                                .formatted(giorni((int) Math.ceil(mancano / 1.5 - 1e-9)))
                        : "Dividi la dose in più giorni e rimisura ogni volta.");
        passi.add("Se nei cambi usi acqua d'osmosi, mescolala con quella del rubinetto o aggiungi i sali prima di versarla.");
        return new Correzione(
                parametro,
                false,
                parametro == Parametro.GH ? "Alza il GH" : "Alza la conducibilità",
                "L'acqua ha pochi sali minerali per i pesci di questa vasca.",
                passi,
                List.of("Non usare sale da cucina: non aumenta la durezza."));
    }

    private Correzione conOsmosi(Parametro parametro, double valore, Intervallo obiettivo) {
        List<String> passi = new ArrayList<>();
        List<String> avvertenze = new ArrayList<>();
        boolean marino = acquario.acqua() == TipoAcqua.MARINO;
        if (marino) {
            passi.add("Sospendi i prodotti che alzano il KH e lascia che scenda da solo, poi rimisura fra qualche giorno.");
            passi.add("Se non scende, fai cambi del 10%% (%s) con acqua marina dal KH più basso.".formatted(litri(0.10)));
        } else {
            osmosiVerso(parametro, valore, obiettivo.max(), passi, avvertenze);
            passi.add("Togli rocce e ghiaia calcaree: se una goccia di aceto le fa frizzare, alzano la durezza.");
        }
        return new Correzione(
                parametro,
                false,
                switch (parametro) {
                    case KH -> "Abbassa il KH";
                    case GH -> "Abbassa il GH";
                    default -> "Abbassa la conducibilità";
                },
                parametro == Parametro.KH && marino
                        ? "Un KH troppo alto fa precipitare il calcio."
                        : "L'acqua è troppo dura per i pesci di questa vasca.",
                passi,
                avvertenze);
    }

    /** Un KH che tiene fermo il pH, senza uscire da quello che vogliono i pesci. */
    private double khDaRaggiungere() {
        Intervallo pesci = obiettivi.get(Parametro.KH);
        double arrivo = KH_STABILE;
        if (pesci != null && pesci.min() != null) {
            arrivo = Math.max(arrivo, pesci.min());
        }
        if (pesci != null && pesci.max() != null) {
            arrivo = Math.min(arrivo, pesci.max());
        }
        return arrivo;
    }

    /** I cambi con osmosi e la miscela da usare dopo, perche' il valore non risalga. */
    private void osmosiVerso(
            Parametro parametro,
            double valore,
            double arrivo,
            List<String> passi,
            List<String> avvertenze) {
        Chimica.Cambio cambio = Chimica.cambio(valore, arrivo, 0, CAMBIO_OSMOSI);
        passi.add(
                cambio == null
                        ? "Cambia il 20%% dell'acqua (%s) con acqua d'osmosi, una volta alla settimana."
                                .formatted(litri(CAMBIO_OSMOSI))
                        : testoCambio(cambio, "acqua d'osmosi", "uno alla settimana"));
        Double nuova = acquario.acquaCambi().get(parametro);
        if (nuova == null) {
            passi.add(
                    "Dopo non tornare alla sola acqua di rubinetto, o il valore risale. Misura il suo %s e scrivilo nei dati dell'acquario: l'app calcola quanta osmosi mescolare."
                            .formatted(parametro.etichetta()));
        } else if (nuova > arrivo) {
            int osmosi = (int) Math.ceil((1 - arrivo / nuova) * 100 - 1e-9);
            passi.add(
                    "La tua acqua per i cambi ha %s: da sola lo farà risalire. Da ora in poi mescola circa il %d%% di osmosi e il %d%% di quella."
                            .formatted(parametro.conUnita(nuova), osmosi, 100 - osmosi));
        }
        avvertenze.add(
                "L'osmosi abbassa insieme GH, KH e conducibilità, e con il KH scende anche il pH: rimisura prima di ogni cambio.");
        if (parametro == Parametro.KH) {
            avvertenze.add(
                    "Se il GH scende troppo per i tuoi pesci, rialzalo con sali \"GH+\", non \"GH/KH+\".");
        }
        if (parametro != Parametro.KH || arrivo >= 3) {
            avvertenze.add("Non far scendere il KH sotto 3: il pH può crollare.");
        }
    }

    private Correzione salinita(double valore, Intervallo obiettivo, boolean bassa) {
        List<String> passi = new ArrayList<>();
        if (bassa) {
            double mancano = obiettivo.min() - valore;
            passi.add(
                    "Servono circa %s di sale marino in tutto. Dividilo in %s."
                            .formatted(
                                    grammi(mancano * acquario.litri()),
                                    giorni((int) Math.ceil(mancano - 1e-9))));
            passi.add("Scioglilo prima in acqua tolta dalla vasca e versala piano nella zona di maggior movimento.");
            passi.add("Il modo più dolce: rabbocca l'acqua evaporata con acqua salata finché il valore non è giusto.");
        } else {
            Chimica.Cambio cambio =
                    Chimica.cambio(valore, obiettivo.max(), 0, CAMBIO_SALINITA);
            if (cambio != null) {
                passi.add(testoCambio(cambio, "acqua d'osmosi non salata", "uno ogni due giorni"));
            }
            passi.add("Rabbocca l'evaporazione solo con acqua d'osmosi: evapora l'acqua, non il sale.");
        }
        return new Correzione(
                Parametro.SALINITA,
                livelli.get(Parametro.SALINITA) == Livello.PERICOLO,
                bassa ? "Alza la salinità" : "Abbassa la salinità",
                "Pesci e invertebrati marini sopportano male una salinità sbagliata, e ancora peggio gli sbalzi.",
                passi,
                List.of(
                        "Al massimo 1‰ al giorno.",
                        "Non versare mai sale asciutto in vasca.",
                        "Prima di correggere, controlla la taratura del rifrattometro."));
    }

    private Correzione mineraliMarini(
            Parametro parametro, double valore, Intervallo obiettivo, boolean basso) {
        boolean calcio = parametro == Parametro.CALCIO;
        List<String> passi = new ArrayList<>();
        if (basso) {
            double mancano = obiettivo.min() - valore;
            double totale =
                    mancano
                            * acquario.litri()
                            * (calcio
                                    ? Chimica.CLORURO_CALCIO_PER_MG_CALCIO
                                    : Chimica.CLORURO_MAGNESIO_PER_MG_MAGNESIO)
                            / 1000;
            int giorni = (int) Math.ceil(mancano / (calcio ? 20 : 50) - 1e-9);
            passi.add(
                    "Servono circa %s di cloruro di %s in tutto, circa %s al giorno (%s)."
                            .formatted(
                                    grammi(totale),
                                    calcio ? "calcio diidrato" : "magnesio esaidrato",
                                    grammi(totale / giorni),
                                    giorni(giorni)));
            passi.add("Scioglilo in acqua d'osmosi e versalo piano vicino a una pompa.");
            passi.add(
                    calcio
                            ? "Se il magnesio è basso correggi prima quello: senza, il calcio non resta in acqua."
                            : "Rimisura anche calcio e KH a fine correzione.");
        } else {
            passi.add("Sospendi le integrazioni: il valore scende da solo.");
            passi.add("Se è molto alto, fai un cambio del 20%% (%s) con acqua marina nuova.".formatted(litri(0.20)));
        }
        return new Correzione(
                parametro,
                false,
                (basso ? "Alza il " : "Abbassa il ") + (calcio ? "calcio" : "magnesio"),
                "Serve a coralli e alghe calcaree; per i soli pesci non è urgente.",
                passi,
                basso
                        ? List.of("La dose è per il sale puro: con un prodotto commerciale segui l'etichetta.")
                        : List.of());
    }

    private void cambioAcqua(
            Parametro parametro,
            double valore,
            double obiettivo,
            List<String> passi,
            List<String> avvertenze) {
        Double nuova = acquario.acquaCambi().get(parametro);
        Chimica.Cambio cambio =
                Chimica.cambio(valore, obiettivo, nuova == null ? 0 : nuova, CAMBIO_NORMALE);
        if (cambio != null) {
            passi.add(testoCambio(cambio, "acqua per i cambi", "uno ogni due o tre giorni"));
            if (nuova == null) {
                avvertenze.add(
                        "Il calcolo suppone che l'acqua nuova non ne contenga: misurala e scrivila nei dati dell'acquario per un conto preciso.");
            }
            return;
        }
        Chimica.Cambio conOsmosi = Chimica.cambio(valore, obiettivo, 0, CAMBIO_NORMALE);
        passi.add(
                conOsmosi == null
                        ? "Cambia il 30%% dell'acqua (%s) ogni due o tre giorni finché scende."
                                .formatted(litri(CAMBIO_NORMALE))
                        : testoCambio(
                                conOsmosi,
                                "acqua d'osmosi con i suoi sali",
                                "uno ogni due o tre giorni"));
        avvisaAcquaNuova(parametro, valore, avvertenze);
    }

    private void avvisaAcquaNuova(Parametro parametro, double valore, List<String> avvertenze) {
        Double nuova = acquario.acquaCambi().get(parametro);
        Intervallo obiettivo = obiettivi.get(parametro);
        double buono =
                parametro == Parametro.AMMONIO
                        ? Soglie.AMMONIO_TOTALE.buono()
                        : obiettivo.max();
        if (nuova != null && nuova > buono) {
            avvertenze.add(
                    "La tua acqua per i cambi ne contiene già %s%s: usa acqua d'osmosi con i suoi sali."
                            .formatted(
                                    parametro.conUnita(nuova),
                                    nuova >= valore ? ", quanto la vasca o di più" : ""));
        }
    }

    private void avvisaAmmonio(List<String> avvertenze) {
        Double ammonio = valori.get(Parametro.AMMONIO);
        if (ammonio == null) {
            avvertenze.add("Prima di alzare il pH misura l'ammonio: se c'è, diventa più tossico.");
        } else if (ammonio > 0) {
            avvertenze.add(
                    "C'è ammonio in vasca (%s): eliminalo prima, perché alzando il pH diventa più tossico."
                            .formatted(Parametro.AMMONIO.conUnita(ammonio)));
        }
    }

    private String testoCambio(Chimica.Cambio cambio, String acqua, String ritmo) {
        return cambio.volte() == 1
                ? "Cambia il %d%% dell'acqua (%s) con %s."
                        .formatted(cambio.percentuale(), litri(cambio.frazione()), acqua)
                : "Fai %d cambi del %d%% (%s ognuno) con %s, %s."
                        .formatted(
                                cambio.volte(),
                                cambio.percentuale(),
                                litri(cambio.frazione()),
                                acqua,
                                ritmo);
    }

    private double bicarbonato(double gradi) {
        return gradi * acquario.litri() * Chimica.GRAMMI_BICARBONATO_PER_LITRO_PER_KH;
    }

    private String litri(double frazione) {
        double litri = acquario.litri() * frazione;
        return Numeri.testo(litri, litri < 10 ? 1 : 0) + " litri";
    }

    private static String grammi(double grammi) {
        if (grammi >= 1000) {
            return Numeri.testo(grammi / 1000, 2) + " kg";
        }
        return Numeri.testo(grammi, grammi < 10 ? 1 : 0) + " g";
    }

    private static String giorni(int giorni) {
        return giorni <= 1 ? "un giorno" : giorni + " giorni";
    }
}
