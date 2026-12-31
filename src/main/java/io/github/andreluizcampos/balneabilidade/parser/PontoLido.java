package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.util.Optional;

/**
 * Um ponto como aparece no boletim.
 *
 * @param codigo     código oficial, ex.: "01A" em Vitória, "8" em Vila Velha
 * @param geo        identificador numérico estável do ponto na fonte
 * @param situacao   classificação publicada
 * @param praia      nome da praia
 * @param bairro     bairro; vazio se a fonte não trouxer
 * @param descricao  referência do local; vazia se a fonte não trouxer
 * @param coordenada posição, se a fonte informar uma posição plausível
 */
public record PontoLido(String codigo, int geo, Situacao situacao, String praia, String bairro,
        String descricao, Optional<Coordenada> coordenada) {}
