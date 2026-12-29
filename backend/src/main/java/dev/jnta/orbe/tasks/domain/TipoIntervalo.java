package dev.jnta.orbe.tasks.domain;

public enum TipoIntervalo {
  TRABALHO("trabalho"),
  PAUSA("pausa");

  private final String valor;

  TipoIntervalo(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static TipoIntervalo deValor(String valor) {
    return switch (valor) {
      case "trabalho" -> TRABALHO;
      case "pausa" -> PAUSA;
      default -> throw new IllegalArgumentException("Tipo de intervalo desconhecido: " + valor);
    };
  }
}
