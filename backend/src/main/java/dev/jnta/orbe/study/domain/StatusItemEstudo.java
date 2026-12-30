package dev.jnta.orbe.study.domain;

import java.util.Objects;

/** Estado de um item na mesa de Estudos. */
public enum StatusItemEstudo {
  NA_FILA("na_fila"),
  EM_FOCO("em_foco"),
  CONCLUIDO("concluido");

  private final String valor;

  StatusItemEstudo(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static StatusItemEstudo deValor(String valor) {
    Objects.requireNonNull(valor, "valor");
    return switch (valor) {
      case "na_fila" -> NA_FILA;
      case "em_foco" -> EM_FOCO;
      case "concluido" -> CONCLUIDO;
      default -> throw new IllegalArgumentException("Status de item de estudo inválido: " + valor);
    };
  }
}
