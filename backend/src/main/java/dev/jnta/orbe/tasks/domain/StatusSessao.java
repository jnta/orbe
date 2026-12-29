package dev.jnta.orbe.tasks.domain;

public enum StatusSessao {
  ATIVA("ativa"),
  PAUSADA("pausada"),
  ENCERRADA("encerrada");

  private final String valor;

  StatusSessao(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static StatusSessao deValor(String valor) {
    return switch (valor) {
      case "ativa" -> ATIVA;
      case "pausada" -> PAUSADA;
      case "encerrada" -> ENCERRADA;
      default -> throw new IllegalArgumentException("Status de sessão desconhecido: " + valor);
    };
  }
}
