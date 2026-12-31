package io.github.andreluizcampos.balneabilidade.publicacao;

import io.github.andreluizcampos.balneabilidade.coleta.Pedido;
import io.github.andreluizcampos.balneabilidade.parser.BoletimLido;
import io.github.andreluizcampos.balneabilidade.parser.LeitorVitoria;
import io.github.andreluizcampos.balneabilidade.parser.SerraParser;
import io.github.andreluizcampos.balneabilidade.parser.VilaVelhaParser;
import java.net.URI;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/** As cidades cobertas: de onde vem o boletim, onde é guardado e como é lido. */
enum Cidade {

    VITORIA("vitoria", "Vitória", "Prefeitura de Vitória",
            "https://www.vitoria.es.gov.br/balneabilidade.php") {
        @Override
        Pedido pedido() {
            return Pedido.get("https://gis.vitoria.es.gov.br/arcgis/rest/services/Opendata/HubGeoweb"
                    + "/MapServer/8/query?where=1%3D1&outFields=*&outSR=4326&returnGeometry=true&f=json");
        }

        @Override
        BoletimLido ler(String nomeDoArquivo, String conteudo) {
            return LeitorVitoria.ler(nomeDoArquivo, conteudo);
        }
    },

    VILA_VELHA("vila-velha", "Vila Velha", "Prefeitura de Vila Velha",
            "https://novo.vilavelha.es.gov.br/dashboards/balneabilidade.aspx") {
        /**
         * A mesma consulta que o painel público faz ao abrir. A chave é a do link público do painel, não
         * um segredo. Se a prefeitura republicar o painel, ela e o modelId mudam e a coleta falha.
         */
        @Override
        Pedido pedido() {
            return new Pedido(
                    URI.create("https://wabi-brazil-south-b-primary-api.analysis.windows.net"
                            + "/public/reports/querydata?synchronous=true"),
                    Optional.of(CONSULTA_VILA_VELHA),
                    Map.of("X-PowerBI-ResourceKey", "e2d2d188-74bb-484b-b36f-b34de373b210"));
        }

        @Override
        BoletimLido ler(String nomeDoArquivo, String conteudo) {
            return new VilaVelhaParser().ler(conteudo);
        }
    },

    SERRA("serra", "Serra", "Prefeitura da Serra",
            "https://www.serra.es.gov.br/pagina/balneabilidade-das-praias") {
        @Override
        Pedido pedido() {
            return Pedido.get("https://mapas.serra.es.gov.br/server/rest/services/BALNEABILIDADE_ATUAL"
                    + "/FeatureServer/0/query?where=1%3D1&outFields=*&outSR=4326&returnGeometry=true&f=json");
        }

        @Override
        BoletimLido ler(String nomeDoArquivo, String conteudo) {
            return new SerraParser().ler(conteudo);
        }
    };

    private static final String CONSULTA_VILA_VELHA = """
            {"version":"1.0.0","cancelQueries":[],"modelId":3196411,"queries":[{"QueryId":"","Query":{"Commands":[
            {"SemanticQueryDataShapeCommand":{"Query":{"Version":2,
            "From":[{"Name":"b","Entity":"Balneabilidade","Type":0}],"Select":[
            {"Column":{"Expression":{"SourceRef":{"Source":"b"}},"Property":"PONTO"},"Name":"PONTO"},
            {"Column":{"Expression":{"SourceRef":{"Source":"b"}},"Property":"LOCAL DE COLETA"},"Name":"LOCAL DE COLETA"},
            {"Column":{"Expression":{"SourceRef":{"Source":"b"}},"Property":"CLASSIFICAÇÃO"},"Name":"CLASSIFICAÇÃO"},
            {"Column":{"Expression":{"SourceRef":{"Source":"b"}},"Property":"LATITUDE"},"Name":"LATITUDE"},
            {"Column":{"Expression":{"SourceRef":{"Source":"b"}},"Property":"LONGITUDE"},"Name":"LONGITUDE"},
            {"Column":{"Expression":{"SourceRef":{"Source":"b"}},"Property":"Data"},"Name":"Data"}]},
            "Binding":{"Primary":{"Groupings":[{"Projections":[0,1,2,3,4,5]}]},
            "DataReduction":{"DataVolume":3,"Primary":{"Window":{"Count":500}}},"Version":1}}}]}}]}""";

    final String pasta;
    final String nome;
    final String nomeDaFonte;
    final String urlDaFonte;

    Cidade(String pasta, String nome, String nomeDaFonte, String urlDaFonte) {
        this.pasta = pasta;
        this.nome = nome;
        this.nomeDaFonte = nomeDaFonte;
        this.urlDaFonte = urlDaFonte;
    }

    abstract Pedido pedido();

    abstract BoletimLido ler(String nomeDoArquivo, String conteudo);

    /** Cidade a que pertence um arquivo de coletas/. */
    static Cidade doArquivo(Path arquivo) {
        String pasta = arquivo.toAbsolutePath().getParent().getFileName().toString();
        for (Cidade c : values()) {
            if (c.pasta.equals(pasta)) {
                return c;
            }
        }
        throw new IllegalArgumentException("a pasta " + pasta + " não é de nenhuma cidade");
    }
}
