package it.acquario.api.specie;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.web.ErroreApi;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Il CSV dei pesci, come lo salva Excel in italiano: separatore ";", virgola
 * decimale, UTF-8 o Windows-1252. Va bene anche il CSV con la "," e il punto.
 * Le colonne dei parametri sono {@code <parametro>_min} e {@code <parametro>_max}.
 */
final class LettoreCsvPesci {

    private static final int MASSIMO_RIGHE = 2000;

    record Riga(int numero, SpecieRequest pesce) {}

    record Letti(List<Riga> righe, List<String> errori) {}

    private LettoreCsvPesci() {}

    static Letti leggi(byte[] file) {
        String testo = decodifica(file);
        char separatore = testo.lines().findFirst().orElse("").contains(";") ? ';' : ',';
        List<List<String>> tabella = celle(testo, separatore);
        if (tabella.isEmpty()) {
            throw ErroreApi.nonValido("Il file è vuoto");
        }
        if (tabella.size() > MASSIMO_RIGHE + 1) {
            throw ErroreApi.nonValido("Il file supera le " + MASSIMO_RIGHE + " righe");
        }
        Map<String, Integer> colonne = new HashMap<>();
        for (int i = 0; i < tabella.getFirst().size(); i++) {
            colonne.put(
                    tabella.getFirst().get(i).strip().toLowerCase(Locale.ROOT).replace(' ', '_'),
                    i);
        }
        if (!colonne.containsKey("nome") || !colonne.containsKey("acqua")) {
            throw ErroreApi.nonValido(
                    "Nella prima riga servono almeno le colonne \"nome\" e \"acqua\": parti dal modello");
        }

        List<Riga> righe = new ArrayList<>();
        List<String> errori = new ArrayList<>();
        for (int i = 1; i < tabella.size(); i++) {
            List<String> celle = tabella.get(i);
            if (celle.stream().allMatch(String::isBlank)) {
                continue;
            }
            try {
                righe.add(new Riga(i + 1, pesce(celle, colonne)));
            } catch (ErroreApi errore) {
                errori.add("Riga " + (i + 1) + ": " + errore.getMessage());
            }
        }
        return new Letti(righe, errori);
    }

    private static SpecieRequest pesce(List<String> celle, Map<String, Integer> colonne) {
        String nome = cella(celle, colonne, "nome");
        if (nome.isEmpty()) {
            throw ErroreApi.nonValido("manca il nome");
        }
        Map<Parametro, Intervallo> intervalli = new EnumMap<>(Parametro.class);
        for (Parametro parametro : Parametro.values()) {
            String colonna = parametro.name().toLowerCase(Locale.ROOT);
            Double min = numero(celle, colonne, colonna + "_min");
            Double max = numero(celle, colonne, colonna + "_max");
            if (min != null || max != null) {
                intervalli.put(parametro, new Intervallo(min, max));
            }
        }
        return new SpecieRequest(
                nome,
                cella(celle, colonne, "nome_scientifico"),
                acqua(cella(celle, colonne, "acqua")),
                intervalli,
                intero(celle, colonne, "litri_min"),
                intero(celle, colonne, "gruppo_min"),
                cella(celle, colonne, "note"));
    }

    private static TipoAcqua acqua(String testo) {
        return switch (testo.toLowerCase(Locale.ROOT)) {
            case "dolce" -> TipoAcqua.DOLCE;
            case "marino", "marina", "mare", "salata" -> TipoAcqua.MARINO;
            default ->
                    throw ErroreApi.nonValido(
                            "nella colonna \"acqua\" scrivi \"dolce\" o \"marino\"");
        };
    }

    private static String cella(List<String> celle, Map<String, Integer> colonne, String nome) {
        Integer indice = colonne.get(nome);
        return indice == null || indice >= celle.size() ? "" : celle.get(indice).strip();
    }

    private static Double numero(List<String> celle, Map<String, Integer> colonne, String nome) {
        String testo = cella(celle, colonne, nome);
        if (testo.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(testo.replace(',', '.'));
        } catch (NumberFormatException errore) {
            throw ErroreApi.nonValido(nome + ": \"" + testo + "\" non è un numero");
        }
    }

    private static Integer intero(List<String> celle, Map<String, Integer> colonne, String nome) {
        Double numero = numero(celle, colonne, nome);
        if (numero == null) {
            return null;
        }
        if (!(numero >= 1 && numero <= 1_000_000) || numero != Math.rint(numero)) {
            throw ErroreApi.nonValido(nome + ": serve un numero intero maggiore di zero");
        }
        return numero.intValue();
    }

    private static String decodifica(byte[] file) {
        String testo;
        try {
            testo = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file)).toString();
        } catch (CharacterCodingException nonUtf8) {
            testo = new String(file, Charset.forName("windows-1252"));
        }
        return testo.startsWith("\uFEFF") ? testo.substring(1) : testo;
    }

    /** Virgolette comprese: dentro, il separatore e gli a capo sono testo. */
    private static List<List<String>> celle(String testo, char separatore) {
        List<List<String>> righe = new ArrayList<>();
        List<String> riga = new ArrayList<>();
        StringBuilder cella = new StringBuilder();
        boolean traVirgolette = false;
        for (int i = 0; i < testo.length(); i++) {
            char c = testo.charAt(i);
            if (traVirgolette) {
                if (c != '"') {
                    cella.append(c);
                } else if (i + 1 < testo.length() && testo.charAt(i + 1) == '"') {
                    cella.append('"');
                    i++;
                } else {
                    traVirgolette = false;
                }
            } else if (c == '"') {
                traVirgolette = true;
            } else if (c == separatore) {
                riga.add(cella.toString());
                cella.setLength(0);
            } else if (c == '\n') {
                riga.add(cella.toString());
                cella.setLength(0);
                righe.add(riga);
                riga = new ArrayList<>();
            } else if (c != '\r') {
                cella.append(c);
            }
        }
        if (!cella.isEmpty() || !riga.isEmpty()) {
            riga.add(cella.toString());
            righe.add(riga);
        }
        return righe;
    }
}
