package io.github.andreluizcampos.balneabilidade.dominio;

import java.time.LocalDate;
import java.util.Map;

public record Boletim(LocalDate validoAte, Map<String, Situacao> situacoes) {

    public Boletim {
        situacoes = Map.copyOf(situacoes);
    }

    public boolean estaVencido(LocalDate hoje) {
        return hoje.isAfter(validoAte);
    }

    /** O que a prefeitura publicou, vencido ou não. */
    public Situacao situacaoOficial(String codigo) {
        return situacoes.getOrDefault(codigo, Situacao.SEM_DADO);
    }

    /** Vencido, próprio vira SEM_DADO; impróprio e interditado continuam. */
    public Situacao situacaoExibicao(String codigo, LocalDate hoje) {
        Situacao oficial = situacaoOficial(codigo);
        if (estaVencido(hoje) && oficial == Situacao.PROPRIO) {
            return Situacao.SEM_DADO;
        }
        return oficial;
    }
}
