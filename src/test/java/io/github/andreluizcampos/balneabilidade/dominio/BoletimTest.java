package io.github.andreluizcampos.balneabilidade.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class BoletimTest {

    private final LocalDate validade = LocalDate.of(2026, 12, 30);

    @ParameterizedTest
    @CsvFileSource(resources = "/fixtures/boletim-casos.csv", numLinesToSkip = 1)
    void segueATabelaDeCasos(
            String codigo, Situacao oficial, LocalDate hoje, boolean vencido, Situacao esperado) {
        Boletim boletim = new Boletim(validade, Map.of(codigo, oficial));

        assertEquals(vencido, boletim.estaVencido(hoje));
        assertEquals(oficial, boletim.situacaoOficial(codigo));
        assertEquals(esperado, boletim.situacaoExibicao(codigo, hoje));
    }

    @Test
    void codigoDesconhecidoViraSemDado() {
        Boletim boletim = new Boletim(validade, Map.of("01A", Situacao.PROPRIO));

        assertEquals(Situacao.SEM_DADO, boletim.situacaoOficial("99"));
        assertEquals(Situacao.SEM_DADO, boletim.situacaoExibicao("99", validade));
    }

    @Test
    void mudarOMapaOriginalNaoMudaOBoletim() {
        Map<String, Situacao> original = new HashMap<>(Map.of("11A", Situacao.IMPROPRIO));
        Boletim boletim = new Boletim(validade, original);

        original.put("11A", Situacao.PROPRIO);

        assertEquals(Situacao.IMPROPRIO, boletim.situacaoOficial("11A"));
    }
}
