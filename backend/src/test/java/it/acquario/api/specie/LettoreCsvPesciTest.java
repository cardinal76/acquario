package it.acquario.api.specie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.acquario.api.acqua.Intervallo;
import it.acquario.api.acqua.Parametro;
import it.acquario.api.acqua.TipoAcqua;
import it.acquario.api.web.ErroreApi;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LettoreCsvPesciTest {

    @Test
    void leggeIlCsvDiExcelItaliano() {
        var letti = leggi("\uFEFFNome;Acqua;ph_min;ph_max;litri_min;note\r\nNeon;Dolce;5;7,5;60;\"vivace; in \"\"branco\"\"\"\r\n;;;;;\r\n");
        assertThat(letti.errori()).isEmpty();
        SpecieRequest neon = letti.righe().getFirst().pesce();
        assertThat(letti.righe()).hasSize(1);
        assertThat(neon.acqua()).isEqualTo(TipoAcqua.DOLCE);
        assertThat(neon.intervalli()).containsEntry(Parametro.PH, new Intervallo(5.0, 7.5));
        assertThat(neon.litriMinimi()).isEqualTo(60);
        assertThat(neon.note()).isEqualTo("vivace; in \"branco\"");
    }

    @Test
    void leggeAncheWindows1252ELaVirgola() {
        byte[] file = "nome,acqua,ph_min\nPesce così,dolce,6.5".getBytes(Charset.forName("windows-1252"));
        SpecieRequest pesce = LettoreCsvPesci.leggi(file).righe().getFirst().pesce();
        assertThat(pesce.nome()).isEqualTo("Pesce così");
        assertThat(pesce.intervalli()).containsEntry(Parametro.PH, new Intervallo(6.5, null));
    }

    @Test
    void unaRigaSbagliataNonFermaLeAltre() {
        var letti = leggi("nome;acqua;ph_min\nA;dolce;sei\nB;lago;6\n;dolce;6\nC;marino;8");
        assertThat(letti.righe()).extracting(r -> r.pesce().nome()).containsExactly("C");
        assertThat(letti.errori()).hasSize(3).first().asString().startsWith("Riga 2: ph_min");
    }

    @Test
    void senzaLeColonneGiusteLoDice() {
        assertThatThrownBy(() -> leggi("pesce;ph\nneon;7")).isInstanceOf(ErroreApi.class).hasMessageContaining("nome");
        assertThatThrownBy(() -> leggi("")).isInstanceOf(ErroreApi.class);
    }

    /** Il modello che l'app fa scaricare deve entrare senza errori. */
    @Test
    void ilModelloDellAppSiImporta() throws Exception {
        var letti = LettoreCsvPesci.leggi(Files.readAllBytes(Path.of("../frontend/public/modello-pesci.csv")));
        assertThat(letti.errori()).isEmpty();
        assertThat(letti.righe()).hasSizeGreaterThan(5)
                .allSatisfy(r -> assertThat(r.pesce().intervalli()).isNotEmpty());
    }

    private static LettoreCsvPesci.Letti leggi(String testo) {
        return LettoreCsvPesci.leggi(testo.getBytes(StandardCharsets.UTF_8));
    }
}
