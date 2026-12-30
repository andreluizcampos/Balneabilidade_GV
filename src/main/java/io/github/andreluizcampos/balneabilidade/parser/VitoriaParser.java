package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Lê a página de balneabilidade de Vitória. Não acessa a rede nem decide se o dado venceu. */
public class VitoriaParser {

    /** Pontos na página em 29/12/2026. Menos que isso é falha; mais é aceito. */
    static final int PONTOS_ESPERADOS = 27;

    private static final Pattern VALIDADE =
            Pattern.compile("Resultados válidos até (\\d{2}/\\d{2}/\\d{4})(?!\\d)");
    private static final Pattern CODIGO = Pattern.compile("Ponto (\\d{2}[A-Z]?)");
    private static final Pattern GEO = Pattern.compile("[?&]geo=(\\d{1,9})(?:&|$)");
    /** STRICT recusa datas impossíveis, como 31/02, em vez de ajustá-las. */
    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    /** @throws LayoutInesperadoException se a página não tiver o formato conhecido */
    public BoletimLido ler(String html) {
        Document pagina = Jsoup.parse(html);
        LocalDate validoAte = lerValidade(pagina);
        List<PontoLido> pontos = pagina.select("ul.balneabilidade > li").stream()
                .map(VitoriaParser::lerPonto)
                .toList();

        if (pontos.size() < PONTOS_ESPERADOS) {
            throw new LayoutInesperadoException(
                    "esperava ao menos " + PONTOS_ESPERADOS + " pontos, achei " + pontos.size());
        }
        recusarRepetidos(pontos);
        return new BoletimLido(validoAte, pontos);
    }

    private static LocalDate lerValidade(Document pagina) {
        Matcher m = VALIDADE.matcher(pagina.text());
        if (!m.find()) {
            throw new LayoutInesperadoException("validade não encontrada");
        }
        String texto = m.group(1);
        while (m.find()) {
            if (!m.group(1).equals(texto)) {
                throw new LayoutInesperadoException("duas validades: " + texto + " e " + m.group(1));
            }
        }
        try {
            return LocalDate.parse(texto, DATA);
        } catch (DateTimeParseException e) {
            throw new LayoutInesperadoException("validade impossível: " + texto);
        }
    }

    private static PontoLido lerPonto(Element li) {
        String codigo = extrair(CODIGO, unico(li, "div.ponto").text(), "código");
        String geo = extrair(GEO, unico(li, "div.mapa a").attr("href"), "geo do ponto " + codigo);

        Element info = unico(li, "div.info");
        String[] local = info.ownText().split(" / ", 2); // "praia / bairro"
        if (local.length != 2 || local[0].isBlank() || local[1].isBlank()) {
            throw new LayoutInesperadoException("praia e bairro ilegíveis no ponto " + codigo);
        }
        return new PontoLido(codigo, Integer.parseInt(geo), lerSituacao(li),
                local[0].strip(), local[1].strip(), info.select("small").text());
    }

    /** Texto e classe CSS precisam concordar; qualquer divergência vira SEM_DADO. */
    private static Situacao lerSituacao(Element li) {
        var status = li.select("div.status");
        if (status.size() != 1) {
            return Situacao.SEM_DADO;
        }
        Element s = status.first();
        // Comparação exata: "Impróprio" contém "próprio".
        Situacao peloTexto = switch (s.text()) {
            case "Próprio" -> Situacao.PROPRIO;
            case "Impróprio" -> Situacao.IMPROPRIO;
            case "Interditado" -> Situacao.INTERDITADO;
            default -> Situacao.SEM_DADO;
        };
        Set<String> classeEsperada = Set.of("status", peloTexto.name().toLowerCase(java.util.Locale.ROOT));
        return s.classNames().equals(classeEsperada) ? peloTexto : Situacao.SEM_DADO;
    }

    private static void recusarRepetidos(List<PontoLido> pontos) {
        Set<String> codigos = new HashSet<>();
        Set<Integer> geos = new HashSet<>();
        for (PontoLido p : pontos) {
            if (!codigos.add(p.codigo()) || !geos.add(p.geo())) {
                throw new LayoutInesperadoException(
                        "ponto repetido: " + p.codigo() + " (geo " + p.geo() + ")");
            }
        }
    }

    private static Element unico(Element pai, String seletor) {
        var achados = pai.select(seletor);
        if (achados.size() != 1) {
            throw new LayoutInesperadoException(
                    "esperava um '" + seletor + "', achei " + achados.size() + " em: " + pai.text());
        }
        return achados.first();
    }

    private static String extrair(Pattern padrao, String texto, String campo) {
        Matcher m = padrao.matcher(texto);
        if (!m.find()) {
            throw new LayoutInesperadoException(campo + " ilegível em: '" + texto + "'");
        }
        return m.group(1);
    }
}
