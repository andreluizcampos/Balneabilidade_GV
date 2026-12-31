package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê a camada "Balneabilidade Atual" do mapa oficial da Serra (ArcGIS).
 *
 * <p><b>Cuidado:</b> a camada ainda guarda pontos abandonados em 2022, quase todos "PRÓPRIO". Só os
 * da coleta mais recente são usados; se forem menos que o esperado, a leitura falha.
 */
public class SerraParser {

    static final int PONTOS_ESPERADOS = 29;

    /** A camada não informa validade. A prefeitura coleta na segunda e dá validade até a sexta da semana seguinte. */
    static final int DIAS_DE_VALIDADE = 11;

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final Set<String> MINUSCULAS = Set.of("de", "da", "do", "das", "dos", "e");

    private final JsonMapper json = JsonMapper.shared();

    /** @throws LayoutInesperadoException se a resposta não tiver o formato conhecido */
    public BoletimLido ler(String resposta) {
        JsonNode locais = raiz(resposta).path("features");
        if (!locais.isArray() || locais.isEmpty()) {
            throw new LayoutInesperadoException("a resposta não traz a lista de pontos");
        }
        TreeMap<LocalDate, List<JsonNode>> porColeta = new TreeMap<>();
        for (JsonNode local : locais) {
            JsonNode data = local.path("attributes").path("DATA_COLETA");
            if (data.isIntegralNumber()) { // sem data não dá para saber se é atual
                LocalDate dia = Instant.ofEpochMilli(data.asLong()).atZone(FUSO).toLocalDate();
                porColeta.computeIfAbsent(dia, d -> new ArrayList<>()).add(local);
            }
        }
        if (porColeta.isEmpty()) {
            throw new LayoutInesperadoException("nenhum ponto traz a data da coleta");
        }
        LocalDate coleta = porColeta.lastKey();
        List<PontoLido> pontos = porColeta.get(coleta).stream()
                .map(SerraParser::lerPonto)
                .sorted(Comparator.comparingInt(PontoLido::geo))
                .toList();
        Conferencia.conferir(pontos, PONTOS_ESPERADOS);
        return new BoletimLido(Optional.of(coleta), coleta.plusDays(DIAS_DE_VALIDADE), true, pontos);
    }

    private JsonNode raiz(String resposta) {
        try {
            return json.readTree(resposta);
        } catch (JacksonException e) {
            throw new LayoutInesperadoException("a resposta não é JSON válido");
        }
    }

    private static PontoLido lerPonto(JsonNode local) {
        JsonNode a = local.path("attributes");
        int codigo = a.path("CODIGO").asInt(0);
        String praia = nome(a, "NOME_PRAIA");
        if (codigo <= 0 || praia.isEmpty()) {
            throw new LayoutInesperadoException("ponto ilegível: " + a);
        }
        return new PontoLido(String.valueOf(codigo), codigo, situacao(texto(a, "RESULTADO")), praia,
                nome(a, "NOME_BALNEARIO").replaceFirst("^Balneário de ", ""), nome(a, "NOME"),
                coordenada(local.path("geometry")));
    }

    /** Comparação exata: "IMPRÓPRIO" contém "PRÓPRIO". O que não for conhecido é SEM_DADO. */
    private static Situacao situacao(String texto) {
        return switch (texto) {
            case "PRÓPRIO" -> Situacao.PROPRIO;
            case "IMPRÓPRIO" -> Situacao.IMPROPRIO;
            case "INTERDITADO" -> Situacao.INTERDITADO;
            default -> Situacao.SEM_DADO;
        };
    }

    /** Posição fora da Serra é descartada: melhor sem marcador do que no lugar errado. */
    private static Optional<Coordenada> coordenada(JsonNode g) {
        double lat = g.path("y").asDouble(0);
        double lon = g.path("x").asDouble(0);
        boolean plausivel = lat > -20.27 && lat < -20.02 && lon > -40.26 && lon < -40.12;
        return plausivel ? Optional.of(new Coordenada(lat, lon)) : Optional.empty();
    }

    private static String texto(JsonNode a, String campo) {
        return a.path(campo).asString("").strip().replaceAll("\\s+", " ");
    }

    /** "PRAIA DE SÃO FRANCISCO" vira "Praia de São Francisco"; "JACARAÍPE II", "Jacaraípe II". */
    private static String nome(JsonNode a, String campo) {
        List<String> palavras = new ArrayList<>();
        for (String p : texto(a, campo).split(" ")) {
            String minuscula = p.toLowerCase(Locale.ROOT);
            if (p.matches("[IVX]+") || p.isEmpty()) {
                palavras.add(p);
            } else if (!palavras.isEmpty() && MINUSCULAS.contains(minuscula)) {
                palavras.add(minuscula);
            } else {
                palavras.add(p.substring(0, 1).toUpperCase(Locale.ROOT) + minuscula.substring(1));
            }
        }
        return String.join(" ", palavras);
    }
}
