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

class SerraParserTest {

    private static final String COLETA_ATUAL = "\"DATA_COLETA\":1798459200000";
    private static String resposta;
    private final SerraParser parser = new SerraParser();

    @BeforeAll
    static void lerFixture() throws IOException {
        resposta = Files.readString(Path.of("src/test/resources/fixtures/serra-2026-12-30.json"));
    }

    /** A fixture tem 51 registros; 22 são de 2022 e não podem aparecer. */
    @Test
    void usaSoAColetaMaisRecente() {
        BoletimLido b = parser.ler(resposta);
        assertEquals(51, resposta.split("\"attributes\"").length - 1);
        assertEquals(29, b.pontos().size());
        assertEquals(Optional.of(LocalDate.of(2026, 12, 28)), b.coletadoEm());
        assertEquals(LocalDate.of(2027, 1, 8), b.validoAte());
        assertTrue(b.validadeEstimada());
        assertTrue(b.pontos().stream().allMatch(p -> p.coordenada().isPresent()));
    }

    @Test
    void separaProprioDeImproprio() {
        var pontos = parser.ler(resposta).pontos();
        assertEquals(List.of("1", "11", "12", "15", "20", "23"), pontos.stream()
                .filter(p -> p.situacao() == Situacao.IMPROPRIO).map(PontoLido::codigo).toList());
        assertEquals(23, pontos.stream().filter(p -> p.situacao() == Situacao.PROPRIO).count());
    }

    @Test
    void arrumaOsNomes() {
        PontoLido p = parser.ler(resposta).pontos().get(1);
        assertEquals("2", p.codigo());
        assertEquals("Praia de Marbella", p.praia());
        assertEquals("Nova Almeida", p.bairro());
        assertEquals("Nova Almeida I", p.descricao());
    }

    /** Atualização pela metade: não completa com dado velho, falha. */
    @Test
    void coletaIncompletaEFalha() {
        falhaCom(trocar(COLETA_ATUAL, "\"DATA_COLETA\":1797854400000"), "achei 28");
        falhaCom(trocar(COLETA_ATUAL, "\"DATA_COLETA\":1799064000000"), "achei 1");
        falhaCom(trocar(COLETA_ATUAL, "\"DATA_COLETA\":null"), "achei 28");
    }

    @ParameterizedTest
    @CsvSource({"'', SEM_DADO", "Em análise, SEM_DADO", "INTERDITADO, INTERDITADO"})
    void outrasClassificacoes(String texto, Situacao esperada) {
        String alterada = trocar("\"RESULTADO\":\"IMPRÓPRIO\"", "\"RESULTADO\":\"" + texto + "\"");
        assertEquals(esperada, parser.ler(alterada).pontos().getFirst().situacao());
    }

    @Test
    void respostaEstranhaEFalha() {
        falhaCom("<html></html>", "não é JSON");
        falhaCom("{\"error\":{\"code\":500}}", "não traz a lista");
        falhaCom("{\"features\":[]}", "não traz a lista");
        falhaCom(trocar("\"CODIGO\":2,", "\"CODIGO\":1,"), "ponto repetido");
    }

    private void falhaCom(String texto, String mensagem) {
        var erro = assertThrows(LayoutInesperadoException.class, () -> parser.ler(texto));
        assertTrue(erro.getMessage().contains(mensagem), erro.getMessage());
    }

    private static String trocar(String de, String para) {
        int i = resposta.indexOf(de);
        assertTrue(i >= 0, "trecho ausente na fixture: " + de);
        return resposta.substring(0, i) + para + resposta.substring(i + de.length());
    }
}
