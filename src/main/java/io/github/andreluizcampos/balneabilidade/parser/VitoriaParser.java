package io.github.andreluizcampos.balneabilidade.parser;

import io.github.andreluizcampos.balneabilidade.dominio.Situacao;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Lê a página de balneabilidade de Vitória, usada nas coletas antigas. Não acessa a rede nem decide se o dado venceu. */
public class VitoriaParser {

    private static final Pattern VALIDADE =
            Pattern.compile("Resultados válidos até (\\d{2}/\\d{2}/\\d{4})(?!\\d)");
    private static final Pattern CODIGO = Pattern.compile("Ponto (\\d{2}[A-Z]?)");
    private static final Pattern GEO = Pattern.compile("[?&]geo=(\\d{1,9})(?:&|$)");
    /** @throws LayoutInesperadoException se a página não tiver o formato conhecido */
    public BoletimLido ler(String html) {
        Document pagina = Jsoup.parse(html);
        LocalDate validoAte = lerValidade(pagina);
        List<PontoLido> pontos = pagina.select("ul.balneabilidade > li").stream()
                .map(VitoriaParser::lerPonto)
                .toList();

        PadraoVitoria.conferir(pontos);
        return new BoletimLido(Optional.empty(), validoAte, false, pontos); // a página não traz a data da coleta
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
        return PadraoVitoria.data(texto, "validade");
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
                local[0].strip(), local[1].strip(), info.select("small").text(), Optional.empty());
    }

    /** Texto e classe CSS precisam concordar; qualquer divergência vira SEM_DADO. */
    private static Situacao lerSituacao(Element li) {
        var status = li.select("div.status");
        if (status.size() != 1) {
            return Situacao.SEM_DADO;
        }
        Element s = status.first();
        Situacao peloTexto = PadraoVitoria.situacao(s.text());
        Set<String> classeEsperada = Set.of("status", peloTexto.name().toLowerCase(Locale.ROOT));
        return s.classNames().equals(classeEsperada) ? peloTexto : Situacao.SEM_DADO;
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
