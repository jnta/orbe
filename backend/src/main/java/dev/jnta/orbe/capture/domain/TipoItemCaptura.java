package dev.jnta.orbe.capture.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.util.Objects;

/** Domínio de destino de um item interpretado pela captura textual. */
public enum TipoItemCaptura {
  TAREFA("tarefa"),
  ESTUDO("estudo");

  private final String valor;

  TipoItemCaptura(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static TipoItemCaptura deValor(String valor) {
    Objects.requireNonNull(valor, "valor");
    return switch (valor) {
      case "tarefa" -> TAREFA;
      case "estudo" -> ESTUDO;
      default -> throw ErroDeDominio.validacao("Tipo de item inválido: " + valor + ".");
    };
  }
}
