package io.github.andreluizcampos.balneabilidade.coleta;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Baixa uma página com educação: identificado, com limite de tempo e no máximo 3 tentativas. */
public class ClienteHttp {

    private static final int TENTATIVAS = 3;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final String identificacao;
    private final Duration esperaInicial;

    public ClienteHttp(String contato, Duration esperaInicial) {
        if (contato == null || contato.isBlank()) {
            throw new IllegalArgumentException("defina CONTATO_COLETA (e-mail que identifica o robô)");
        }
        this.identificacao = "BalneabilidadeGV/0.1 (agregador independente; contato: " + contato.strip() + ")";
        this.esperaInicial = esperaInicial;
    }

    public byte[] baixar(Pedido oQue) throws FalhaDeColetaException, InterruptedException {
        HttpRequest.Builder montagem = HttpRequest.newBuilder(oQue.endereco())
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", identificacao);
        oQue.cabecalhos().forEach(montagem::header);
        oQue.corpoJson().ifPresent(corpo -> montagem
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)));
        HttpRequest pedido = montagem.build();
        String motivo = "";
        Duration espera = esperaInicial;
        for (int i = 1; i <= TENTATIVAS; i++) {
            try {
                HttpResponse<byte[]> r = http.send(pedido, HttpResponse.BodyHandlers.ofByteArray());
                if (r.statusCode() == 200) {
                    return r.body();
                }
                motivo = "HTTP " + r.statusCode();
                if (r.statusCode() < 500 && r.statusCode() != 429) {
                    break; // recusa: insistir não adianta
                }
            } catch (IOException e) {
                motivo = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
            if (i < TENTATIVAS) {
                Thread.sleep(espera);
                espera = espera.multipliedBy(3);
            }
        }
        throw new FalhaDeColetaException(motivo);
    }
}
