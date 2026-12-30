package io.github.andreluizcampos.balneabilidade.dominio;

/** Classificação oficial de um ponto. Na dúvida, {@link #SEM_DADO}, nunca um palpite. */
public enum Situacao {
    PROPRIO,
    IMPROPRIO,
    INTERDITADO,
    SEM_DADO
}
