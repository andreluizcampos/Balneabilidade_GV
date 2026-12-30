package io.github.andreluizcampos.balneabilidade.parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;

/** Mostra no terminal os pontos de um HTML salvo. Uso: scripts/ler-boletim.sh [arquivo] */
public class LerBoletim {

    public static void main(String[] args) throws IOException {
        BoletimLido boletim = new VitoriaParser().ler(Files.readString(Path.of(args[0])));
        boolean vencido = LocalDate.now(ZoneId.of("America/Sao_Paulo")).isAfter(boletim.validoAte());

        System.out.printf("%s%nVálido até %s%s%n%n", args[0], boletim.validoAte(),
                vencido ? "  *** VENCIDO: não vale como situação atual ***" : "");
        for (PontoLido p : boletim.pontos()) {
            System.out.printf("%-4s geo=%-4d %-12s %s / %s%n",
                    p.codigo(), p.geo(), p.situacao(), p.praia(), p.bairro());
        }
        System.out.printf("%n%d pontos. Fonte: https://www.vitoria.es.gov.br/balneabilidade.php%n",
                boletim.pontos().size());
    }
}
