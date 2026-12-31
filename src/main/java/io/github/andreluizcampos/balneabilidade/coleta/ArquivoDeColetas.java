package io.github.andreluizcampos.balneabilidade.coleta;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Pasta com o conteúdo original de cada coleta e um registro em CSV. Só acrescenta, nunca altera. */
public class ArquivoDeColetas {

    private static final String CABECALHO = "dia,capturado_em_utc,situacao,valido_ate,pontos,arquivo";

    private final Path pasta;
    private final Path registro;

    public ArquivoDeColetas(Path pasta) {
        this.pasta = pasta;
        this.registro = pasta.resolve("registro.csv");
    }

    public boolean jaTentou(LocalDate dia) throws IOException {
        return linhas().stream().anyMatch(l -> l.startsWith(dia + ","));
    }

    /** Falha se já existir um arquivo daquele dia. */
    public Path guardar(LocalDate dia, String extensao, byte[] conteudo) throws IOException {
        Files.createDirectories(pasta);
        return Files.write(pasta.resolve(dia + "." + extensao), conteudo, StandardOpenOption.CREATE_NEW);
    }

    public void registrar(LocalDate dia, Instant captura, String situacao, String validoAte,
            String pontos, String arquivo) throws IOException {
        Files.createDirectories(pasta);
        String linha = String.join(",", dia.toString(), captura.truncatedTo(ChronoUnit.SECONDS).toString(),
                situacao, validoAte, pontos, arquivo);
        String inicio = Files.exists(registro) ? "" : CABECALHO + "\n";
        Files.writeString(registro, inicio + linha + "\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Arquivos das coletas aproveitáveis, da mais nova para a mais antiga. */
    public List<Path> coletasBoas() throws IOException {
        return linhas().stream()
                .map(l -> l.split(",", -1))
                .filter(c -> c.length == 6 && c[2].equals("ok"))
                .map(c -> pasta.resolve(c[5]))
                .toList().reversed();
    }

    private List<String> linhas() throws IOException {
        return Files.exists(registro) ? Files.readAllLines(registro) : List.of();
    }
}
