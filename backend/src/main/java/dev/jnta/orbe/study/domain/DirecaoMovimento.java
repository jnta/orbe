package dev.jnta.orbe.study.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import org.jspecify.annotations.Nullable;

/** Direção de reordenação adjacente na fila de estudos. */
public enum DirecaoMovimento {
  CIMA("cima"),
  BAIXO("baixo");

  private final String valor;

  DirecaoMovimento(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static DirecaoMovimento deValor(@Nullable String valor) {
    return switch (valor == null ? "" : valor) {
      case "cima" -> CIMA;
      case "baixo" -> BAIXO;
      default -> throw ErroDeDominio.validacao("Direção de movimento inválida: " + valor + ".");
    };
  }
}
