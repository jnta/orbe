package dev.jnta.orbe.today.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Descoberta contextual de foco com evidência: janelas explícitas, totais e registros de origem.
 */
public record ResultadoDeDescoberta(
    LocalDate periodoInicio,
    LocalDate periodoFim,
    LocalDate comparacaoInicio,
    LocalDate comparacaoFim,
    long totalPeriodoMs,
    long totalComparacaoMs,
    int diasComRegistroPeriodo,
    int diasComRegistroComparacao,
    List<RegistroFocoDiario> registrosPeriodo,
    List<RegistroFocoDiario> registrosComparacao) {

  public ResultadoDeDescoberta {
    Objects.requireNonNull(periodoInicio, "periodoInicio");
    Objects.requireNonNull(periodoFim, "periodoFim");
    Objects.requireNonNull(comparacaoInicio, "comparacaoInicio");
    Objects.requireNonNull(comparacaoFim, "comparacaoFim");
    registrosPeriodo = List.copyOf(Objects.requireNonNull(registrosPeriodo, "registrosPeriodo"));
    registrosComparacao =
        List.copyOf(Objects.requireNonNull(registrosComparacao, "registrosComparacao"));
    if (totalPeriodoMs < 0 || totalComparacaoMs < 0) {
      throw new IllegalArgumentException("Totais de descoberta não podem ser negativos.");
    }
    if (diasComRegistroPeriodo < 0 || diasComRegistroComparacao < 0) {
      throw new IllegalArgumentException("Contagens de dias não podem ser negativas.");
    }
  }
}
