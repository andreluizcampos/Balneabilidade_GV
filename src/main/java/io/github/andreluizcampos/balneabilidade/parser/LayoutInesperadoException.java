package io.github.andreluizcampos.balneabilidade.parser;

/** A página não tem o formato conhecido: a coleta conta como falha e o último dado bom fica. */
public class LayoutInesperadoException extends RuntimeException {
    public LayoutInesperadoException(String mensagem) {
        super(mensagem);
    }
}
