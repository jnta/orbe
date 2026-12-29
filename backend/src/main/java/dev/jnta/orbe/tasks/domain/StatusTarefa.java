package dev.jnta.orbe.tasks.domain;

public enum StatusTarefa {
  ABERTA("aberta"),
  CONCLUIDA("concluida");

  private final String valor;

  StatusTarefa(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static StatusTarefa deValor(String valor) {
    return switch (valor) {
      case "aberta" -> ABERTA;
      case "concluida" -> CONCLUIDA;
      default -> throw new IllegalArgumentException("Status de tarefa desconhecido: " + valor);
    };
  }
}
