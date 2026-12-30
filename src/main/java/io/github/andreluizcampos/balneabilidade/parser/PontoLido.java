package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;

/**
 * Um ponto como aparece no boletim.
 *
 * @param codigo    código oficial, ex.: "01A"
 * @param geo       identificador estável do ponto no mapa da prefeitura
 * @param situacao  classificação publicada
 * @param praia     nome da praia
 * @param bairro    bairro
 * @param descricao referência do local; vazia se a página não trouxer
 */
public record PontoLido(
        String codigo, int geo, Situacao situacao, String praia, String bairro, String descricao) {}
