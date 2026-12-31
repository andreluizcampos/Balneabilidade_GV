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

class VitoriaParserTest {

    private static final String STATUS_01A = "<div class='status proprio'>\n                          Próprio <";
    private static String pagina;
    private final VitoriaParser parser = new VitoriaParser();

    @BeforeAll
    static void lerFixture() throws IOException {
        pagina = Files.readString(Path.of("src/test/resources/fixtures/vitoria-2026-12-29.html"));
    }

    @Test
    void leValidadeETodosOsPontos() {
        BoletimLido boletim = parser.ler(pagina);

        assertEquals(LocalDate.of(2026, 12, 30), boletim.validoAte());
        assertEquals(List.of("01A", "02", "02A", "03", "04", "05", "06", "07", "08", "09", "10", "11",
                        "11A", "12", "12A", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23", "24"),
                boletim.pontos().stream().map(PontoLido::codigo).toList());
    }

    @Test
    void leTodosOsCamposDoPonto() {
        assertEquals(new PontoLido("01A", 430, Situacao.PROPRIO, "Praia de Camburi", "Jardim Camburi",
                "Próximo ao Viaduto Araceli Cabreira Crespo", Optional.empty()), parser.ler(pagina).pontos().getFirst());
    }

    @Test
    void separaProprioDeImproprioEInterditado() {
        assertEquals(List.of("11A", "20", "21"), codigosCom(Situacao.IMPROPRIO));
        assertEquals(List.of("09", "22", "23", "24"), codigosCom(Situacao.INTERDITADO));
        assertEquals(20, codigosCom(Situacao.PROPRIO).size());
        assertEquals(List.of(), codigosCom(Situacao.SEM_DADO));
    }

    /** Muda só o status do 01A, que na fixture é próprio. */
    @ParameterizedTest
    @CsvSource({
        "status proprio,           Em análise",   // texto desconhecido
        "status proprio,           ''",           // texto vazio
        "status proprio,           Não Próprio",  // contém "Próprio"
        "status improprio,         Próprio",      // classe e texto discordam
        "status proprio,           Impróprio",
        "status proprio improprio, Próprio",      // classe ambígua
        "status,                   Próprio",      // sem classe
        "outra,                    Próprio",      // sem div de status
    })
    void situacaoDuvidosaViraSemDado(String classe, String texto) {
        String html = trocar(STATUS_01A, "<div class='" + classe + "'>" + texto + " <");
        List<PontoLido> pontos = parser.ler(html).pontos();
        assertEquals(Situacao.SEM_DADO, pontos.getFirst().situacao());
        assertEquals(1, pontos.stream().filter(p -> p.situacao() == Situacao.SEM_DADO).count());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Resultados válidos até 30/12/2026 | Boletim da semana                 | validade não encontrada",
        "até 30/12/2026                    | até 31/02/2027                    | validade impossível",
        "até 30/12/2026 | até 30/12/2026 Resultados válidos até 06/01/2027     | duas validades",
        "<li id='P24'>                     | <li id='P24'></li><li>            | esperava um 'div.ponto'",
        "Ponto 02A                         | Ponto 02                          | ponto repetido",
        "geo=22&                           | geo=2&                            | ponto repetido",
        "geo=430&                          | geo=&                             | geo do ponto 01A",
        "Ponto 01A                         | Ponto                             | código ilegível",
        "Praia de Camburi / Jardim Camburi<br> | Praia de Camburi<br>          | praia e bairro",
        "balneabilidade list-unstyled      | lista-nova                        | achei 0",
    })
    void paginaEstranhaEFalha(String de, String para, String mensagem) {
        String html = trocar(de, para);
        var erro = assertThrows(LayoutInesperadoException.class, () -> parser.ler(html));
        assertTrue(erro.getMessage().contains(mensagem), erro.getMessage());
    }

    @Test
    void umPontoAMenosEFalha() {
        int inicio = pagina.indexOf("<li id='P24'>");
        String html = pagina.substring(0, inicio) + pagina.substring(pagina.indexOf("</li>", inicio) + 5);
        var erro = assertThrows(LayoutInesperadoException.class, () -> parser.ler(html));
        assertTrue(erro.getMessage().contains("achei 26"), erro.getMessage());
    }

    @Test
    void paginaVaziaEFalha() {
        assertThrows(LayoutInesperadoException.class, () -> parser.ler(""));
    }

    private List<String> codigosCom(Situacao situacao) {
        return parser.ler(pagina).pontos().stream()
                .filter(p -> p.situacao() == situacao).map(PontoLido::codigo).toList();
    }

    /** Troca a primeira ocorrência; falha se o trecho não existir, para o teste não passar à toa. */
    private static String trocar(String de, String para) {
        int i = pagina.indexOf(de);
        assertTrue(i >= 0, "trecho ausente na fixture: " + de);
        return pagina.substring(0, i) + para + pagina.substring(i + de.length());
    }
}
