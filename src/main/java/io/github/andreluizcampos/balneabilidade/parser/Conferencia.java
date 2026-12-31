package io.github.andreluizcampos.balneabilidade.parser;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Conferencia {

    private Conferencia() {}

    /** Menos pontos que o esperado é falha de leitura. */
    static void conferir(List<PontoLido> pontos, int esperados) {
        if (pontos.size() < esperados) {
            throw new LayoutInesperadoException(
                    "esperava ao menos " + esperados + " pontos, achei " + pontos.size());
        }
        Set<String> codigos = new HashSet<>();
        Set<Integer> geos = new HashSet<>();
        for (PontoLido p : pontos) {
            if (!codigos.add(p.codigo()) || !geos.add(p.geo())) {
                throw new LayoutInesperadoException(
                        "ponto repetido: " + p.codigo() + " (geo " + p.geo() + ")");
            }
        }
    }
}
