package io.github.andreluizcampos.balneabilidade.publicacao;

import io.github.andreluizcampos.balneabilidade.coleta.ArquivoDeColetas;
import io.github.andreluizcampos.balneabilidade.coleta.ClienteHttp;
import io.github.andreluizcampos.balneabilidade.coleta.FalhaDeColetaException;
import io.github.andreluizcampos.balneabilidade.coleta.Pedido;
import io.github.andreluizcampos.balneabilidade.parser.BoletimLido;
import io.github.andreluizcampos.balneabilidade.parser.LayoutInesperadoException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Faz a coleta do dia de cada cidade, no máximo uma vez por dia. Uso: scripts/coletar.sh */
public class Coletar {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final ClienteHttp cliente;
    private final Cidade cidade;
    private final Pedido pedido;
    private final ArquivoDeColetas arquivo;

    Coletar(ClienteHttp cliente, Cidade cidade, Pedido pedido, ArquivoDeColetas arquivo) {
        this.cliente = cliente;
        this.cidade = cidade;
        this.pedido = pedido;
        this.arquivo = arquivo;
    }

    /** Uma cidade com problema não impede a coleta das outras. */
    public static void main(String[] args) throws Exception {
        var cliente = new ClienteHttp(System.getenv("CONTATO_COLETA"), Duration.ofSeconds(5));
        boolean tudoCerto = true;
        for (Cidade cidade : Cidade.values()) {
            var arquivo = new ArquivoDeColetas(Path.of(args[0], cidade.pasta));
            tudoCerto &= new Coletar(cliente, cidade, cidade.pedido(), arquivo).executar(Instant.now());
        }
        System.exit(tudoCerto ? 0 : 1);
    }

    /** Devolve false se a coleta falhou. O último dado bom fica como está. */
    boolean executar(Instant agora) throws IOException, InterruptedException {
        LocalDate hoje = agora.atZone(FUSO).toLocalDate();
        if (arquivo.jaTentou(hoje)) {
            System.out.println(cidade.nome + ": Já houve tentativa em " + hoje + "; nada a fazer.");
            return true;
        }
        byte[] conteudo;
        try {
            conteudo = cliente.baixar(pedido);
        } catch (FalhaDeColetaException e) {
            arquivo.registrar(hoje, agora, "falha-rede", "", "", "");
            System.err.println(cidade.nome + ": ERRO: a fonte não respondeu: " + e.getMessage());
            return false;
        }
        // O original é guardado antes de ser interpretado.
        String nome = arquivo.guardar(hoje, "json", conteudo).getFileName().toString();
        try {
            BoletimLido b = cidade.ler(nome, new String(conteudo, StandardCharsets.UTF_8));
            arquivo.registrar(hoje, agora, "ok", b.validoAte().toString(), "" + b.pontos().size(), nome);
            System.out.println(cidade.nome + ": Salvo " + nome + ": " + b.pontos().size() + " pontos, válido até " + b.validoAte());
            return true;
        } catch (LayoutInesperadoException e) {
            arquivo.registrar(hoje, agora, "suspeito", "", "", nome);
            System.err.println(cidade.nome + ": ERRO: resposta inesperada em " + nome + ": " + e.getMessage());
            return false;
        }
    }
}
