package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

/** O que a página e a API de Vitória têm em comum. */
final class PadraoVitoria {

    /** Pontos publicados em 29/12/2026. Menos que isso é falha; mais é aceito. */
    static final int PONTOS_ESPERADOS = 27;

    /** STRICT recusa datas impossíveis, como 31/02, em vez de ajustá-las. */
    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private PadraoVitoria() {}

    /** Comparação exata: "Impróprio" contém "próprio". O que não for conhecido é SEM_DADO. */
    static Situacao situacao(String texto) {
        return switch (texto) {
            case "Próprio" -> Situacao.PROPRIO;
            case "Impróprio" -> Situacao.IMPROPRIO;
            case "Interditado" -> Situacao.INTERDITADO;
            default -> Situacao.SEM_DADO;
        };
    }

    static LocalDate data(String texto, String campo) {
        try {
            return LocalDate.parse(texto, DATA);
        } catch (DateTimeParseException e) {
            throw new LayoutInesperadoException(campo + " impossível: '" + texto + "'");
        }
    }

    static void conferir(List<PontoLido> pontos) {
        Conferencia.conferir(pontos, PONTOS_ESPERADOS);
    }
}
