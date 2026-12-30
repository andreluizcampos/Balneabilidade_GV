package io.github.andreluizcampos.balneabilidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Regra de ouro: coleta, parser e domínio não conhecem Spring nem banco. */
class ArquiteturaTest {

    private static final Path RAIZ =
            Path.of("src/main/java/io/github/andreluizcampos/balneabilidade");

    private static final Pattern PROIBIDO = Pattern.compile(
            "\\b(org\\.springframework|java\\.sql|javax\\.sql|jakarta\\.persistence"
                    + "|org\\.hibernate|org\\.postgresql|org\\.flywaydb"
                    + "|io\\.github\\.andreluizcampos\\.balneabilidade\\.(repositorio|api|agendamento|publicacao))\\b");

    @ParameterizedTest
    @ValueSource(strings = {"coleta", "parser", "dominio"})
    void nucleoNaoDependeDeSpringNemDeBanco(String pacote) throws IOException {
        List<Path> fontes;
        try (var arquivos = Files.walk(RAIZ.resolve(pacote))) {
            fontes = arquivos.filter(a -> a.toString().endsWith(".java")).toList();
        }
        assertFalse(fontes.isEmpty(), "nenhum fonte encontrado em " + pacote);

        List<Path> infratores = fontes.stream().filter(ArquiteturaTest::usaProibido).toList();
        assertEquals(List.of(), infratores);
    }

    private static boolean usaProibido(Path fonte) {
        try {
            return PROIBIDO.matcher(Files.readString(fonte)).find();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
