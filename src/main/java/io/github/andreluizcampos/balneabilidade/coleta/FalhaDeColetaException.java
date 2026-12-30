package io.github.andreluizcampos.balneabilidade.coleta;

/** A fonte não respondeu como devia, mesmo depois das novas tentativas. */
public class FalhaDeColetaException extends Exception {
    public FalhaDeColetaException(String mensagem) {
        super(mensagem);
    }
}
