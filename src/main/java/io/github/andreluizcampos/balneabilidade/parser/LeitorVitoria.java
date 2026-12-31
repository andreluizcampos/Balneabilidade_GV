package io.github.andreluizcampos.balneabilidade.parser;

/** As primeiras coletas são HTML; as atuais, JSON. */
public final class LeitorVitoria {

    private LeitorVitoria() {}

    public static BoletimLido ler(String nomeDoArquivo, String conteudo) {
        return nomeDoArquivo.endsWith(".html")
                ? new VitoriaParser().ler(conteudo)
                : new VitoriaApiParser().ler(conteudo);
    }
}
