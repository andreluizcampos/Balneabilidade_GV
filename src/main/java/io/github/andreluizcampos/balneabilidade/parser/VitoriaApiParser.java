package io.github.andreluizcampos.balneabilidade.parser;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Lê a resposta da camada de balneabilidade nos dados abertos de Vitória (ArcGIS). */
public class VitoriaApiParser {

    /** O boletim é semanal; validade muito além disso é erro de digitação na fonte. */
    private static final int MAXIMO_DIAS_DE_VALIDADE = 30;

    private final JsonMapper json = JsonMapper.shared();

    /** @throws LayoutInesperadoException se a resposta não tiver o formato conhecido */
    public BoletimLido ler(String resposta) {
        JsonNode locais = raiz(resposta).path("features");
        if (!locais.isArray()) {
            throw new LayoutInesperadoException("a resposta não traz a lista de pontos");
        }
        List<PontoLido> pontos = new ArrayList<>();
        Set<LocalDate> coletas = new HashSet<>();
        Set<LocalDate> validades = new HashSet<>();
        for (JsonNode local : locais) {
            JsonNode a = local.path("attributes");
            pontos.add(lerPonto(a, local.path("geometry")));
            coletas.add(PadraoVitoria.data(texto(a, "dataColeta"), "data da coleta"));
            validades.add(PadraoVitoria.data(texto(a, "dataValidade"), "validade"));
        }
        PadraoVitoria.conferir(pontos);
        if (coletas.size() != 1 || validades.size() != 1) {
            throw new LayoutInesperadoException(
                    "pontos com datas diferentes: coletas " + coletas + ", validades " + validades);
        }
        LocalDate coleta = coletas.iterator().next();
        LocalDate validade = validades.iterator().next();
        long dias = ChronoUnit.DAYS.between(coleta, validade);
        if (dias < 0 || dias > MAXIMO_DIAS_DE_VALIDADE) {
            throw new LayoutInesperadoException("validade implausível: coleta " + coleta + ", validade " + validade);
        }
        pontos.sort(java.util.Comparator.comparing(PontoLido::codigo));
        return new BoletimLido(Optional.of(coleta), validade, false, pontos);
    }

    private JsonNode raiz(String resposta) {
        try {
            return json.readTree(resposta);
        } catch (JacksonException e) {
            throw new LayoutInesperadoException("a resposta não é JSON válido");
        }
    }

    private static PontoLido lerPonto(JsonNode a, JsonNode geometria) {
        String codigo = texto(a, "nomeLocal");
        String geo = texto(a, "codGeo");
        String praia = texto(a, "nomePraia");
        if (!codigo.matches("\\d{2}[A-Z]?") || !geo.matches("\\d{1,9}") || praia.isEmpty()) {
            throw new LayoutInesperadoException("ponto ilegível: " + a);
        }
        return new PontoLido(codigo, Integer.parseInt(geo),
                PadraoVitoria.situacao(texto(a, "classificacao")),
                praia, texto(a, "bairro"), texto(a, "descricaoLocal"), coordenada(geometria));
    }

    /** Posição fora de Vitória é descartada: melhor sem marcador do que no lugar errado. */
    private static Optional<Coordenada> coordenada(JsonNode g) {
        double lat = g.path("y").asDouble(0);
        double lon = g.path("x").asDouble(0);
        boolean plausivel = lat > -20.40 && lat < -20.20 && lon > -40.40 && lon < -40.20;
        return plausivel ? Optional.of(new Coordenada(lat, lon)) : Optional.empty();
    }

    /** Texto sem espaços sobrando; vazio se o campo faltar. */
    private static String texto(JsonNode a, String campo) {
        return a.path(campo).asString("").strip().replaceAll("\\s+", " ");
    }
}
