package io.github.andreluizcampos.balneabilidade.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VilaVelhaParserTest {

    private static String resposta;
    private final VilaVelhaParser parser = new VilaVelhaParser();

    @BeforeAll
    static void lerFixture() throws IOException {
        resposta = Files.readString(Path.of("src/test/resources/fixtures/vila-velha-2026-12-30.json"));
    }

    @Test
    void leDataEstimaValidadeEPontos() {
        BoletimLido b = parser.ler(resposta);
        assertEquals(Optional.of(LocalDate.of(2026, 12, 21)), b.coletadoEm());
        assertEquals(LocalDate.of(2027, 1, 1), b.validoAte());
        assertTrue(b.validadeEstimada());
        assertEquals(17, b.pontos().size());
        assertTrue(b.pontos().stream().allMatch(p -> p.coordenada().isPresent()));
    }

    /** Conferido com a tela do painel: Champagnat fica em 20º 20' 14,1" S, 40º 16' 52,5" O. */
    @Test
    void leOsCamposInclusiveOsRepetidosDaLinhaAnterior() {
        PontoLido p = parser.ler(resposta).pontos().get(10);
        assertEquals("11", p.codigo());
        assertEquals("Praia da Costa I - Champagnat", p.praia());
        assertEquals(Situacao.PROPRIO, p.situacao());
        assertEquals(-(20 + 20 / 60.0 + 14.1 / 3600), p.coordenada().orElseThrow().latitude(), 1e-6);
        assertEquals(-(40 + 16 / 60.0 + 52.5 / 3600), p.coordenada().orElseThrow().longitude(), 1e-6);
    }

    @Test
    void sistematicamenteImpropriaEImpropria() {
        assertEquals(List.of("Praia da Barrinha", "Praia do Ribeiro", "Prainha"),
                parser.ler(resposta).pontos().stream()
                        .filter(p -> p.situacao() == Situacao.IMPROPRIO).map(PontoLido::praia).toList());
    }

    @ParameterizedTest
    @CsvSource({"IMPRÓPRIA, IMPROPRIO", "INTERDITADA, INTERDITADO", "Em análise, SEM_DADO", "'', SEM_DADO"})
    void outrasClassificacoes(String texto, Situacao esperada) {
        var pontos = parser.ler(trocar("\"PRÓPRIA\"", "\"" + texto + "\"")).pontos();
        assertEquals(esperada, pontos.getFirst().situacao());
        assertTrue(pontos.stream().noneMatch(p -> p.situacao() == Situacao.PROPRIO));
    }

    /** Coluna vazia (bit 2 de "Ø") não pode herdar a classificação de ninguém. */
    @Test
    void classificacaoVaziaViraSemDado() {
        String alterada = trocar("{\"C\":[7,6,1,", "{\"Ø\":4,\"C\":[7,6,");
        assertEquals(Situacao.SEM_DADO, parser.ler(alterada).pontos().get(6).situacao());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "\"C\":[2,1,          | \"C\":[1,1,             | ponto repetido",
        "1797811200000        | null                    | data da coleta ilegível",
        "\"Name\":\"PONTO\"   | \"Name\":\"OUTRO\"      | colunas inesperadas",
        "\"C\":[2,1,          | \"C\":[2,1,0,           | valores sobrando",
        "Lagoa Morada do Sol  | ''                      | ponto ilegível",
    })
    void respostaEstranhaEFalha(String de, String para, String mensagem) {
        falhaCom(trocar(de, para), mensagem);
    }

    @Test
    void umPontoAMenosEFalha() {
        falhaCom(resposta.replaceFirst(",\\{\"C\":\\[17,[^}]*\\}", ""), "achei 16");
    }

    @Test
    void respostaDeErroEFalha() {
        falhaCom("{\"error\":{\"code\":\"PowerBIEntityNotFound\"}}", "colunas inesperadas");
        falhaCom("<html></html>", "não é JSON");
    }

    private void falhaCom(String texto, String mensagem) {
        var erro = assertThrows(LayoutInesperadoException.class, () -> parser.ler(texto));
        assertTrue(erro.getMessage().contains(mensagem), erro.getMessage());
    }

    private static String trocar(String de, String para) {
        int i = resposta.lastIndexOf(de);
        assertTrue(i >= 0, "trecho ausente na fixture: " + de);
        return resposta.substring(0, i) + para + resposta.substring(i + de.length());
    }
}
