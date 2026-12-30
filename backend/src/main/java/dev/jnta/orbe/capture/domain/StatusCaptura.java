package dev.jnta.orbe.capture.domain;

import java.util.Objects;

/** Ciclo de vida de uma captura: rascunho aberto ou já confirmada. */
public enum StatusCaptura {
  ABERTA("aberta"),
  CONFIRMADA("confirmada");

  private final String valor;

  StatusCaptura(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static StatusCaptura deValor(String valor) {
    Objects.requireNonNull(valor, "valor");
    return switch (valor) {
      case "aberta" -> ABERTA;
      case "confirmada" -> CONFIRMADA;
      default -> throw new IllegalArgumentException("Status de captura inválido: " + valor);
    };
  }
}
