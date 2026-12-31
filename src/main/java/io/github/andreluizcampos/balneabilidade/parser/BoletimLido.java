package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Boletim;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * O que foi lido de uma fonte de boletim.
 *
 * @param coletadoEm dia em que a água foi coletada, se a fonte informar
 * @param validoAte  último dia de validade
 * @param validadeEstimada verdadeiro se a prefeitura não informa a validade e o prazo é nosso
 * @param pontos     pontos na ordem da fonte
 */
public record BoletimLido(Optional<LocalDate> coletadoEm, LocalDate validoAte,
        boolean validadeEstimada, List<PontoLido> pontos) {
    public BoletimLido {
        pontos = List.copyOf(pontos);
    }

    public Boletim paraDominio() {
        return new Boletim(validoAte,
                pontos.stream().collect(Collectors.toMap(PontoLido::codigo, PontoLido::situacao)));
    }
}
