package dev.jnta.orbe.study.domain;

/** Totais observados da mesa de estudos (soma apenas sessões realizadas). */
public record ResumoDeEstudo(int totalSessoes, long totalDuracaoMs) {

  public ResumoDeEstudo {
    if (totalSessoes < 0) {
      throw new IllegalArgumentException("O total de sessões não pode ser negativo.");
    }
    if (totalDuracaoMs < 0) {
      throw new IllegalArgumentException("O tempo estudado não pode ser negativo.");
    }
  }
}
