package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê a resposta do painel público de balneabilidade de Vila Velha (Power BI).
 *
 * <p>O formato é compacto: cada linha traz em "C" só os valores novos. O bit i de "R" diz que a
 * coluna i repete a linha anterior, e o de "Ø", que ela está vazia. Textos vêm como índice de um
 * dicionário ("DN" na descrição da coluna).
 */
public class VilaVelhaParser {

    static final int PONTOS_ESPERADOS = 17;

    /**
     * A prefeitura não informa validade. A coleta é na segunda e o resultado sai na sexta; o
     * seguinte deveria sair 11 dias depois desta coleta. Daí em diante o dado conta como vencido.
     */
    static final int DIAS_DE_VALIDADE = 11;

    /** Ordem das colunas na consulta feita ao painel. */
    private static final List<String> COLUNAS =
            List.of("PONTO", "LOCAL DE COLETA", "CLASSIFICAÇÃO", "LATITUDE", "LONGITUDE", "Data");

    private final JsonMapper json = JsonMapper.shared();

    /** @throws LayoutInesperadoException se a resposta não tiver o formato conhecido */
    public BoletimLido ler(String resposta) {
        JsonNode dados = raiz(resposta).path("results").path(0).path("result").path("data");
        List<String> colunas = new ArrayList<>();
        dados.path("descriptor").path("Select").forEach(c -> colunas.add(c.path("Name").asString("")));
        if (!colunas.equals(COLUNAS)) {
            throw new LayoutInesperadoException("colunas inesperadas no painel: " + colunas);
        }
        List<PontoLido> pontos = new ArrayList<>();
        Set<LocalDate> coletas = new HashSet<>();
        for (JsonNode[] linha : linhas(dados.path("dsr").path("DS").path(0))) {
            pontos.add(lerPonto(linha));
            coletas.add(data(linha[5]));
        }
        Conferencia.conferir(pontos, PONTOS_ESPERADOS);
        if (coletas.size() != 1) {
            throw new LayoutInesperadoException("pontos com datas de coleta diferentes: " + coletas);
        }
        LocalDate coleta = coletas.iterator().next();
        return new BoletimLido(Optional.of(coleta), coleta.plusDays(DIAS_DE_VALIDADE), true, pontos);
    }

    private JsonNode raiz(String resposta) {
        try {
            return json.readTree(resposta);
        } catch (JacksonException e) {
            throw new LayoutInesperadoException("a resposta não é JSON válido");
        }
    }

    private static List<JsonNode[]> linhas(JsonNode conjunto) {
        JsonNode brutas = conjunto.path("PH").path(0).path("DM0");
        JsonNode descricao = brutas.path(0).path("S");
        if (descricao.size() != COLUNAS.size()) {
            throw new LayoutInesperadoException("o painel não descreveu as " + COLUNAS.size() + " colunas");
        }
        List<JsonNode[]> linhas = new ArrayList<>();
        JsonNode[] anterior = null;
        for (JsonNode bruta : brutas) {
            int repetidas = bruta.path("R").asInt(0);
            int vazias = bruta.path("Ø").asInt(0);
            JsonNode novos = bruta.path("C");
            JsonNode[] linha = new JsonNode[COLUNAS.size()];
            int proximo = 0;
            for (int i = 0; i < linha.length; i++) {
                if ((repetidas >> i & 1) == 1) {
                    if (anterior == null) {
                        throw new LayoutInesperadoException("a primeira linha repete uma anterior");
                    }
                    linha[i] = anterior[i];
                } else if ((vazias >> i & 1) == 1) {
                    linha[i] = novos.path(-1); // ausente
                } else {
                    JsonNode valor = novos.path(proximo++);
                    String dicionario = descricao.path(i).path("DN").asString("");
                    linha[i] = dicionario.isEmpty() || !valor.isInt()
                            ? valor
                            : conjunto.path("ValueDicts").path(dicionario).path(valor.asInt());
                }
            }
            if (proximo != novos.size()) {
                throw new LayoutInesperadoException("linha do painel com valores sobrando: " + bruta);
            }
            linhas.add(linha);
            anterior = linha;
        }
        return linhas;
    }

    private static PontoLido lerPonto(JsonNode[] l) {
        int numero = l[0].isInt() ? l[0].asInt() : 0;
        String local = l[1].asString("").strip();
        if (numero <= 0 || local.isEmpty()) {
            throw new LayoutInesperadoException("ponto ilegível: " + l[0] + " " + l[1]);
        }
        return new PontoLido(String.valueOf(numero), numero, situacao(l[2].asString("").strip()),
                local, "", "", coordenada(l[3], l[4]));
    }

    /** Comparação exata: "IMPRÓPRIA" contém "PRÓPRIA". O que não for conhecido é SEM_DADO. */
    private static Situacao situacao(String texto) {
        return switch (texto) {
            case "PRÓPRIA" -> Situacao.PROPRIO;
            case "IMPRÓPRIA", "Sist. Imprópria" -> Situacao.IMPROPRIO;
            case "INTERDITADA" -> Situacao.INTERDITADO;
            default -> Situacao.SEM_DADO;
        };
    }

    private static LocalDate data(JsonNode milissegundos) {
        if (!milissegundos.isIntegralNumber()) {
            throw new LayoutInesperadoException("data da coleta ilegível: " + milissegundos);
        }
        return Instant.ofEpochMilli(milissegundos.asLong()).atZone(ZoneOffset.UTC).toLocalDate();
    }

    /** Posição fora de Vila Velha é descartada: melhor sem marcador do que no lugar errado. */
    private static Optional<Coordenada> coordenada(JsonNode latitude, JsonNode longitude) {
        double lat = numero(latitude);
        double lon = numero(longitude);
        boolean plausivel = lat > -20.60 && lat < -20.30 && lon > -40.45 && lon < -40.25;
        return plausivel ? Optional.of(new Coordenada(lat, lon)) : Optional.empty();
    }

    /** O painel manda decimais ora como número, ora como texto. */
    private static double numero(JsonNode valor) {
        try {
            return Double.parseDouble(valor.asString("0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
