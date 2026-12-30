package io.github.andreluizcampos.balneabilidade.parser;

import java.time.LocalDate;
import java.util.List;

/**
 * O que foi lido de uma página de boletim.
 *
 * @param validoAte último dia de validade informado pela prefeitura
 * @param pontos    pontos na ordem da página
 */
public record BoletimLido(LocalDate validoAte, List<PontoLido> pontos) {
    public BoletimLido {
        pontos = List.copyOf(pontos);
    }
}
