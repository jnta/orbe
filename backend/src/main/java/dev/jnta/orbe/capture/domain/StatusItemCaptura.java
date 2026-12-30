package dev.jnta.orbe.capture.domain;

import java.util.Objects;

/** Estado calculado de um item da captura na revisão (derivado de campos, duplicata e origem). */
public enum StatusItemCaptura {
  PRONTO("pronto"),
  PENDENTE_DUPLICATA("pendente_duplicata"),
  PENDENTE_REVISAO("pendente_revisao"),
  PENDENTE_ESTUDO("pendente_estudo"),
  INVALIDO("invalido");

  private final String valor;

  StatusItemCaptura(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static StatusItemCaptura deValor(String valor) {
    Objects.requireNonNull(valor, "valor");
    return switch (valor) {
      case "pronto" -> PRONTO;
      case "pendente_duplicata" -> PENDENTE_DUPLICATA;
      case "pendente_revisao" -> PENDENTE_REVISAO;
      case "pendente_estudo" -> PENDENTE_ESTUDO;
      case "invalido" -> INVALIDO;
      default -> throw new IllegalArgumentException("Status de item inválido: " + valor);
    };
  }
}
