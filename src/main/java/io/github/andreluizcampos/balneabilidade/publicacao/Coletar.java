package io.github.andreluizcampos.balneabilidade.publicacao;

import io.github.andreluizcampos.balneabilidade.coleta.ArquivoDeColetas;
import io.github.andreluizcampos.balneabilidade.coleta.ClienteHttp;
import io.github.andreluizcampos.balneabilidade.coleta.FalhaDeColetaException;
import io.github.andreluizcampos.balneabilidade.parser.BoletimLido;
import io.github.andreluizcampos.balneabilidade.parser.LayoutInesperadoException;
import io.github.andreluizcampos.balneabilidade.parser.VitoriaApiParser;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Faz a coleta do dia de Vitória, no máximo uma vez por dia. Uso: scripts/coletar.sh */
public class Coletar {

    static final URI FONTE = URI.create("https://gis.vitoria.es.gov.br/arcgis/rest/services/Opendata/HubGeoweb"
            + "/MapServer/8/query?where=1%3D1&outFields=*&outSR=4326&returnGeometry=true&f=json");
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final ClienteHttp cliente;
    private final URI fonte;
    private final ArquivoDeColetas arquivo;

    Coletar(ClienteHttp cliente, URI fonte, ArquivoDeColetas arquivo) {
        this.cliente = cliente;
        this.fonte = fonte;
        this.arquivo = arquivo;
    }

    public static void main(String[] args) throws Exception {
        var coletar = new Coletar(new ClienteHttp(System.getenv("CONTATO_COLETA"), Duration.ofSeconds(5)),
                FONTE, new ArquivoDeColetas(Path.of(args[0])));
        System.exit(coletar.executar(Instant.now()) ? 0 : 1);
    }

    /** Devolve false se a coleta falhou. O último dado bom fica como está. */
    boolean executar(Instant agora) throws IOException, InterruptedException {
        LocalDate hoje = agora.atZone(FUSO).toLocalDate();
        if (arquivo.jaTentou(hoje)) {
            System.out.println("Já houve tentativa em " + hoje + "; nada a fazer.");
            return true;
        }
        byte[] conteudo;
        try {
            conteudo = cliente.baixar(fonte);
        } catch (FalhaDeColetaException e) {
            arquivo.registrar(hoje, agora, "falha-rede", "", "", "");
            System.err.println("ERRO: a fonte não respondeu: " + e.getMessage());
            return false;
        }
        // O original é guardado antes de ser interpretado.
        String nome = arquivo.guardar(hoje, "json", conteudo).getFileName().toString();
        try {
            BoletimLido b = new VitoriaApiParser().ler(new String(conteudo, StandardCharsets.UTF_8));
            arquivo.registrar(hoje, agora, "ok", b.validoAte().toString(), "" + b.pontos().size(), nome);
            System.out.println("Salvo " + nome + ": " + b.pontos().size() + " pontos, válido até " + b.validoAte());
            return true;
        } catch (LayoutInesperadoException e) {
            arquivo.registrar(hoje, agora, "suspeito", "", "", nome);
            System.err.println("ERRO: resposta inesperada em " + nome + ": " + e.getMessage());
            return false;
        }
    }
}
