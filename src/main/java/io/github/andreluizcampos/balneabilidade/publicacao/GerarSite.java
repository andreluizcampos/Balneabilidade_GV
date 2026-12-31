package io.github.andreluizcampos.balneabilidade.publicacao;

import io.github.andreluizcampos.balneabilidade.coleta.ArquivoDeColetas;
import io.github.andreluizcampos.balneabilidade.dominio.Boletim;
import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import io.github.andreluizcampos.balneabilidade.parser.BoletimLido;
import io.github.andreluizcampos.balneabilidade.parser.LeitorVitoria;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Escreve o dados.json que o mapa lê. Uso: scripts/gerar-site.sh
 *
 * <p>Cada ponto leva a situação a exibir com o boletim em dia e com ele vencido, calculadas pelo
 * domínio. O navegador só escolhe uma das duas pela data de hoje: assim, se a coleta parar, a página
 * deixa de mostrar "próprio" sozinha, sem depender de uma nova publicação.
 */
public class GerarSite {

    record Fonte(String nome, String url) {}

    record PontoDoSite(String codigo, String praia, String bairro, String descricao, Double latitude,
            Double longitude, Situacao emDia, Situacao vencido) {}

    record Dados(String cidade, Fonte fonte, String coletadoEm, String validoAte, List<PontoDoSite> pontos) {}

    static final Fonte FONTE = new Fonte("Prefeitura de Vitória", "https://www.vitoria.es.gov.br/balneabilidade.php");

    public static void main(String[] args) throws IOException {
        Dados dados = gerar(new ArquivoDeColetas(Path.of(args[0])));
        var json = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
        Path saida = Path.of(args[1]);
        Files.writeString(saida, json.writeValueAsString(dados));
        System.out.println("Escrito " + saida + ": " + dados.pontos().size() + " pontos, válido até " + dados.validoAte());
    }

    static Dados gerar(ArquivoDeColetas arquivo) throws IOException {
        Path ultima = arquivo.coletasBoas().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("nenhuma coleta aproveitável"));
        BoletimLido lido = LeitorVitoria.ler(ultima.getFileName().toString(), Files.readString(ultima));
        Boletim boletim = lido.paraDominio();
        LocalDate ultimoDia = lido.validoAte();
        return new Dados("Vitória", FONTE,
                lido.coletadoEm().map(LocalDate::toString).orElse(null), ultimoDia.toString(),
                lido.pontos().stream().map(p -> new PontoDoSite(
                        p.codigo(), p.praia(), p.bairro(), p.descricao(),
                        p.coordenada().map(c -> c.latitude()).orElse(null),
                        p.coordenada().map(c -> c.longitude()).orElse(null),
                        boletim.situacaoExibicao(p.codigo(), ultimoDia),
                        boletim.situacaoExibicao(p.codigo(), ultimoDia.plusDays(1)))).toList());
    }
}
