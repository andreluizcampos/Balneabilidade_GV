package io.github.andreluizcampos.balneabilidade.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class VitoriaApiParserTest {

    private static final Path FIXTURES = Path.of("src/test/resources/fixtures");
    private static String resposta;
    private final VitoriaApiParser parser = new VitoriaApiParser();

    @BeforeAll
    static void lerFixture() throws IOException {
        resposta = Files.readString(FIXTURES.resolve("vitoria-api-2026-12-30.json"));
    }

    @Test
    void leDatasEPontos() {
        BoletimLido b = parser.ler(resposta);
        assertEquals(Optional.of(LocalDate.of(2026, 12, 28)), b.coletadoEm());
        assertEquals(LocalDate.of(2027, 1, 6), b.validoAte());
        assertEquals(27, b.pontos().size());
        assertTrue(b.pontos().stream().allMatch(p -> p.coordenada().isPresent()));
        PontoLido p = b.pontos().getFirst();
        assertEquals("01A", p.codigo());
        assertEquals(430, p.geo());
        assertEquals(-20.264965, p.coordenada().orElseThrow().latitude(), 1e-6);
        assertEquals(-40.261266, p.coordenada().orElseThrow().longitude(), 1e-6);
    }

    /** Página e API são publicadas pela mesma prefeitura: os mesmos pontos, com o mesmo geo. */
    @Test
    void temOsMesmosPontosDaPagina() throws IOException {
        BoletimLido pagina = new VitoriaParser().ler(Files.readString(FIXTURES.resolve("vitoria-2026-12-29.html")));
        assertEquals(chaves(pagina), chaves(parser.ler(resposta)));
    }

    private static Object chaves(BoletimLido b) {
        return b.pontos().stream().collect(Collectors.toMap(PontoLido::codigo, PontoLido::geo));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"Em análise\"", "\"\"", "null", "\"próprio\"", "\"Não Próprio\""})
    void situacaoDuvidosaViraSemDado(String valor) {
        String alterada = trocar("\"classificacao\":\"Próprio\"", "\"classificacao\":" + valor);
        assertEquals(1, parser.ler(alterada).pontos().stream()
                .filter(p -> p.situacao() == Situacao.SEM_DADO).count());
    }

    @Test
    void posicaoForaDeVitoriaEDescartada() {
        BoletimLido b = parser.ler(trocar("\"y\":-20.26", "\"y\":20.26"));
        assertEquals(26, b.pontos().stream().filter(p -> p.coordenada().isPresent()).count());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "\"dataValidade\":\"06/01/2027\" | \"dataValidade\":\"13/01/2027\" | datas diferentes",
        "\"dataColeta\":\"28/12/2026\"   | \"dataColeta\":\"21/12/2026\"   | datas diferentes",
        "\"dataValidade\":\"06/01/2027\" | \"dataValidade\":\"31/02/2027\" | validade impossível",
        "\"dataValidade\":\"06/01/2027\" | \"dataValidade\":null           | validade impossível",
        "\"codGeo\":\"2\"                | \"codGeo\":\"22\"               | ponto repetido",
        "\"nomeLocal\":\"02\"            | \"nomeLocal\":\"x\"             | ponto ilegível",
    })
    void respostaEstranhaEFalha(String de, String para, String mensagem) {
        falhaCom(trocar(de, para), mensagem);
    }

    @Test
    void validadeLongeDemaisEFalha() {
        falhaCom(resposta.replace("06/01/2027", "06/01/2072"), "implausível");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "<html>manutenção</html>    | não é JSON",
        "{\"error\":{\"code\":500}} | não traz a lista",
        "{\"features\":[]}          | achei 0",
    })
    void respostaSemPontosEFalha(String texto, String mensagem) {
        falhaCom(texto, mensagem);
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
