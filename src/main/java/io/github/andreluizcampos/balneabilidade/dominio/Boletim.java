package io.github.andreluizcampos.balneabilidade.dominio;

import java.time.LocalDate;
import java.util.Map;

/**
 * Um boletim e as regras do que é seguro mostrar a partir dele.
 *
 * @param validoAte último dia em que o boletim vale
 * @param situacoes código do ponto -> situação publicada pela prefeitura
 */
public record Boletim(LocalDate validoAte, Map<String, Situacao> situacoes) {

    public Boletim {
        situacoes = Map.copyOf(situacoes); // o histórico é imutável
    }

    public boolean estaVencido(LocalDate hoje) {
        return hoje.isAfter(validoAte);
    }

    /** O que a prefeitura publicou, mesmo que já tenha vencido. Para o histórico. */
    public Situacao situacaoOficial(String codigo) {
        return situacoes.getOrDefault(codigo, Situacao.SEM_DADO);
    }

    /** O que o site mostra: vencido nunca aparece como próprio, mas o alerta continua. */
    public Situacao situacaoExibicao(String codigo, LocalDate hoje) {
        Situacao oficial = situacaoOficial(codigo);
        if (estaVencido(hoje) && oficial == Situacao.PROPRIO) {
            return Situacao.SEM_DADO;
        }
        return oficial;
    }
}
