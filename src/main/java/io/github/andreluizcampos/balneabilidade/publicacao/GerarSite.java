package io.github.andreluizcampos.balneabilidade.publicacao;

import io.github.andreluizcampos.balneabilidade.coleta.ArquivoDeColetas;
import io.github.andreluizcampos.balneabilidade.dominio.Boletim;
import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import io.github.andreluizcampos.balneabilidade.parser.BoletimLido;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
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

    /** Igual ao FORMATO de site/app.js. Aumente os dois quando a estrutura do dados.json mudar. */
    static final int FORMATO = 2;

    record Fonte(String nome, String url) {}

    record PontoDoSite(String codigo, String praia, String bairro, String descricao, Double latitude,
            Double longitude, Situacao emDia, Situacao vencido) {}

    record DadosDaCidade(String id, String nome, Fonte fonte, String coletadoEm, String validoAte,
            boolean validadeEstimada, List<PontoDoSite> pontos) {}

    record Dados(int formato, List<DadosDaCidade> cidades) {}

    public static void main(String[] args) throws IOException {
        List<DadosDaCidade> cidades = new ArrayList<>();
        for (Cidade c : Cidade.values()) {
            cidades.add(gerar(c, new ArquivoDeColetas(Path.of(args[0], c.pasta))));
        }
        var json = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
        Path saida = Path.of(args[1]);
        Files.writeString(saida, json.writeValueAsString(new Dados(FORMATO, cidades)));
        cidades.forEach(c -> System.out.println(
                c.nome() + ": " + c.pontos().size() + " pontos, válido até " + c.validoAte()));
    }

    static DadosDaCidade gerar(Cidade cidade, ArquivoDeColetas arquivo) throws IOException {
        Path ultima = arquivo.coletasBoas().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("nenhuma coleta aproveitável de " + cidade.nome));
        BoletimLido lido = cidade.ler(ultima.getFileName().toString(), Files.readString(ultima));
        Boletim boletim = lido.paraDominio();
        LocalDate ultimoDia = lido.validoAte();
        return new DadosDaCidade(cidade.pasta, cidade.nome, new Fonte(cidade.nomeDaFonte, cidade.urlDaFonte),
                lido.coletadoEm().map(LocalDate::toString).orElse(null), ultimoDia.toString(), lido.validadeEstimada(),
                lido.pontos().stream().map(p -> new PontoDoSite(
                        p.codigo(), p.praia(), p.bairro(), p.descricao(),
                        p.coordenada().map(c -> c.latitude()).orElse(null),
                        p.coordenada().map(c -> c.longitude()).orElse(null),
                        boletim.situacaoExibicao(p.codigo(), ultimoDia),
                        boletim.situacaoExibicao(p.codigo(), ultimoDia.plusDays(1)))).toList());
    }
}
