package io.github.andreluizcampos.balneabilidade.coleta;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

/**
 * O que pedir a uma fonte.
 *
 * @param endereco   endereço completo
 * @param corpoJson  se presente, o pedido é um POST com este corpo; senão, um GET
 * @param cabecalhos cabeçalhos que a fonte exige
 */
public record Pedido(URI endereco, Optional<String> corpoJson, Map<String, String> cabecalhos) {

    public static Pedido get(String endereco) {
        return new Pedido(URI.create(endereco), Optional.empty(), Map.of());
    }
}
