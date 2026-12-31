package io.github.andreluizcampos.balneabilidade.publicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.andreluizcampos.balneabilidade.coleta.ArquivoDeColetas;
import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GerarSiteTest {

    private static final Path FIXTURES = Path.of("src/test/resources/fixtures");
    @TempDir Path pasta;

    @Test
    void usaAColetaBoaMaisRecente() throws Exception {
        guardar("2026-12-29", "html", "vitoria-2026-12-29.html", "ok");
        guardar("2026-12-30", "json", "vitoria-api-2026-12-30.json", "ok");
        guardar("2026-12-31", "json", "vitoria-2026-12-29.html", "suspeito");

        var dados = GerarSite.gerar(Cidade.VITORIA, new ArquivoDeColetas(pasta));

        assertEquals("2026-12-28", dados.coletadoEm());
        assertEquals("2027-01-06", dados.validoAte());
        assertEquals(27, dados.pontos().size());
    }

    @Test
    void vencidoNuncaLevaProprio() throws Exception {
        guardar("2026-12-30", "json", "vitoria-api-2026-12-30.json", "ok");

        var pontos = GerarSite.gerar(Cidade.VITORIA, new ArquivoDeColetas(pasta)).pontos();

        assertEquals(20, pontos.stream().filter(p -> p.emDia() == Situacao.PROPRIO).count());
        assertTrue(pontos.stream().noneMatch(p -> p.vencido() == Situacao.PROPRIO));
        assertEquals(7, pontos.stream().filter(p -> p.vencido() != Situacao.SEM_DADO).count());
    }

    @Test
    void semDataDaColetaFicaNulo() throws Exception {
        guardar("2026-12-29", "html", "vitoria-2026-12-29.html", "ok");
        assertNull(GerarSite.gerar(Cidade.VITORIA, new ArquivoDeColetas(pasta)).coletadoEm());
    }

    @Test
    void vilaVelhaLevaValidadeEstimada() throws Exception {
        guardar("2026-12-30", "json", "vila-velha-2026-12-30.json", "ok");
        var dados = GerarSite.gerar(Cidade.VILA_VELHA, new ArquivoDeColetas(pasta));
        assertTrue(dados.validadeEstimada());
        assertEquals("2027-01-01", dados.validoAte());
        assertEquals(14, dados.pontos().stream().filter(p -> p.emDia() == Situacao.PROPRIO).count());
        assertTrue(dados.pontos().stream().noneMatch(p -> p.vencido() == Situacao.PROPRIO));
    }

    /** O histórico guardado precisa continuar legível depois de mudanças no código. */
    @Test
    void asColetasDoRepositorioContinuamLegiveis() throws Exception {
        for (Cidade c : Cidade.values()) {
            for (Path p : new ArquivoDeColetas(Path.of("coletas", c.pasta)).coletasBoas()) {
                assertTrue(c.ler(p.toString(), Files.readString(p)).pontos().size() >= 17, p.toString());
            }
        }
    }

    @Test
    void aTelaEsperaOMesmoFormato() throws Exception {
        assertTrue(Files.readString(Path.of("site/app.js")).contains("const FORMATO = " + GerarSite.FORMATO + ";"));
    }

    @Test
    void semColetaBoaFalha() {
        assertThrows(IllegalStateException.class, () -> GerarSite.gerar(Cidade.VITORIA, new ArquivoDeColetas(pasta)));
    }

    private void guardar(String dia, String extensao, String fixture, String situacao) throws Exception {
        var arquivo = new ArquivoDeColetas(pasta);
        LocalDate data = LocalDate.parse(dia);
        Path p = arquivo.guardar(data, extensao, Files.readAllBytes(FIXTURES.resolve(fixture)));
        arquivo.registrar(data, Instant.parse(dia + "T21:00:00Z"), situacao, "", "", p.getFileName().toString());
    }
}
