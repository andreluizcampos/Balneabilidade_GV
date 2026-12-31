package io.github.andreluizcampos.balneabilidade.publicacao;

import io.github.andreluizcampos.balneabilidade.parser.BoletimLido;
import io.github.andreluizcampos.balneabilidade.parser.PontoLido;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/** Mostra no terminal os pontos de uma coleta salva. Uso: scripts/ler-boletim.sh [arquivo] */
public class LerBoletim {

    public static void main(String[] args) throws IOException {
        Path arquivo = Path.of(args[0]);
        Cidade cidade = Cidade.doArquivo(arquivo);
        BoletimLido boletim = cidade.ler(args[0], Files.readString(arquivo));
        boolean vencido = boletim.paraDominio().estaVencido(LocalDate.now(Coletar.FUSO));

        System.out.printf("%s%nÁgua coletada em %s, válido até %s%s%n%n", args[0],
                boletim.coletadoEm().map(LocalDate::toString).orElse("(não informado)"), boletim.validoAte(),
                vencido ? "  *** VENCIDO: não vale como situação atual ***" : "");
        for (PontoLido p : boletim.pontos()) {
            System.out.printf("%-4s geo=%-4d %-12s %s / %s%n",
                    p.codigo(), p.geo(), p.situacao(), p.praia(), p.bairro());
        }
        System.out.printf("%n%d pontos. Fonte: %s%n", boletim.pontos().size(), cidade.nomeDaFonte);
    }
}
