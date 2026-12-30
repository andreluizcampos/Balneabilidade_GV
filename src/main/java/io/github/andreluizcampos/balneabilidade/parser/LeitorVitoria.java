package io.github.andreluizcampos.balneabilidade.parser;

/** Escolhe o parser pela extensão: as primeiras coletas são HTML, as atuais são JSON. */
public final class LeitorVitoria {

    private LeitorVitoria() {}

    public static BoletimLido ler(String nomeDoArquivo, String conteudo) {
        return nomeDoArquivo.endsWith(".html")
                ? new VitoriaParser().ler(conteudo)
                : new VitoriaApiParser().ler(conteudo);
    }
}
