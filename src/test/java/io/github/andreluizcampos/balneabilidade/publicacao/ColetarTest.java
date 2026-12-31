package io.github.andreluizcampos.balneabilidade.publicacao;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import io.github.andreluizcampos.balneabilidade.coleta.ArquivoDeColetas;
import io.github.andreluizcampos.balneabilidade.coleta.ClienteHttp;
import io.github.andreluizcampos.balneabilidade.coleta.Pedido;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Usa um servidor local no lugar da prefeitura. */
class ColetarTest {

    private static final Instant DIA_30 = Instant.parse("2026-12-30T21:00:00Z");
    private static final Instant DIA_31 = Instant.parse("2026-12-31T21:00:00Z");

    @TempDir Path pasta;
    private HttpServer servidor;
    private volatile int codigo = 200;
    private volatile byte[] corpo;
    private volatile int acessos;
    private volatile String agente;
    private volatile String recebido;

    @BeforeEach
    void subirServidor() throws Exception {
        corpo = Files.readAllBytes(Path.of("src/test/resources/fixtures/vitoria-api-2026-12-30.json"));
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", troca -> {
            acessos++;
            agente = troca.getRequestHeaders().getFirst("User-Agent");
            recebido = troca.getRequestMethod() + " " + troca.getRequestHeaders().getFirst("X-Chave") + " "
                    + new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            troca.sendResponseHeaders(codigo, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
    }

    @AfterEach
    void pararServidor() {
        servidor.stop(0);
    }

    @Test
    void guardaOOriginalERegistra() throws Exception {
        assertTrue(coletar(DIA_30));
        assertArrayEquals(corpo, Files.readAllBytes(pasta.resolve("2026-12-30.json")));
        assertEquals("2026-12-30,2026-12-30T21:00:00Z,ok,2027-01-06,27,2026-12-30.json", ultimaLinha());
        assertTrue(agente.contains("contato: teste@example.com"), agente);
    }

    @Test
    void naoAcessaDuasVezesNoMesmoDia() throws Exception {
        coletar(DIA_30);
        assertTrue(coletar(DIA_30.plusSeconds(3600)));
        assertEquals(1, acessos);
        coletar(DIA_31);
        assertEquals(2, acessos);
    }

    @Test
    void foraDoArTentaTresVezesEMantemOUltimoBom() throws Exception {
        coletar(DIA_30);
        codigo = 503;
        assertFalse(coletar(DIA_31));
        assertEquals(1 + 3, acessos);
        assertTrue(ultimaLinha().contains("falha-rede"));
        assertEquals(List.of(pasta.resolve("2026-12-30.json")), arquivo().coletasBoas());
    }

    @Test
    void acessoRecusadoNaoInsiste() throws Exception {
        codigo = 403;
        assertFalse(coletar(DIA_30));
        assertEquals(1, acessos);
    }

    @Test
    void respostaEstranhaEGuardadaMasNaoAproveitada() throws Exception {
        corpo = "<html>manutenção</html>".getBytes();
        assertFalse(coletar(DIA_30));
        assertTrue(Files.exists(pasta.resolve("2026-12-30.json")));
        assertEquals(List.of(), arquivo().coletasBoas());
    }

    @Test
    void exigeContato() {
        assertThrows(IllegalArgumentException.class, () -> new ClienteHttp(" ", Duration.ZERO));
    }

    @Test
    void enviaCorpoECabecalhosQuandoAFonteExige() throws Exception {
        corpo = Files.readAllBytes(Path.of("src/test/resources/fixtures/vila-velha-2026-12-30.json"));
        var pedido = new Pedido(endereco(), Optional.of("{\"a\":\"ÇÃO\"}"), Map.of("X-Chave", "abc"));
        assertTrue(new Coletar(cliente(), Cidade.VILA_VELHA, pedido, arquivo()).executar(DIA_30));
        assertEquals("POST abc {\"a\":\"ÇÃO\"}", recebido);
        assertEquals("2026-12-30,2026-12-30T21:00:00Z,ok,2027-01-01,17,2026-12-30.json", ultimaLinha());
    }

    private boolean coletar(Instant agora) throws Exception {
        var pedido = new Pedido(endereco(), Optional.empty(), Map.of());
        return new Coletar(cliente(), Cidade.VITORIA, pedido, arquivo()).executar(agora);
    }

    private URI endereco() {
        return URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + "/");
    }

    private static ClienteHttp cliente() {
        return new ClienteHttp("teste@example.com", Duration.ofMillis(5));
    }

    private ArquivoDeColetas arquivo() {
        return new ArquivoDeColetas(pasta);
    }

    private String ultimaLinha() throws Exception {
        return Files.readAllLines(pasta.resolve("registro.csv")).getLast();
    }
}
