package dev.jnta.orbe.today.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Regra da descoberta contextual de foco. Janelas: 7 dias completos terminando ontem (período
 * recente) contra os 7 dias imediatamente anteriores (comparação). Evidência mínima: pelo menos 4
 * dias com registro (> 0) em cada janela e totais arredondados ao minuto diferentes entre si. A
 * descoberta só descreve associação observada nos registros; não afirma causalidade.
 */
public final class RegraDeDescoberta {

  public static final int DIAS_MINIMOS_COM_REGISTRO = 4;
  public static final int DIAS_POR_JANELA = 7;
  public static final long MS_POR_MINUTO = 60_000L;

  private RegraDeDescoberta() {}

  /** Primeiro dia que a coleta precisa consultar (início da janela de comparação). */
  public static LocalDate inicioDaColeta(LocalDate hoje) {
    Objects.requireNonNull(hoje, "hoje");
    return hoje.minusDays(DIAS_POR_JANELA * 2L);
  }

  public static Optional<ResultadoDeDescoberta> avaliar(
      LocalDate hoje, List<RegistroFocoDiario> registros) {
    Objects.requireNonNull(hoje, "hoje");
    Objects.requireNonNull(registros, "registros");

    LocalDate fimPeriodo = hoje.minusDays(1);
    LocalDate inicioPeriodo = hoje.minusDays(DIAS_POR_JANELA);
    LocalDate fimComparacao = inicioPeriodo.minusDays(1);
    LocalDate inicioComparacao = hoje.minusDays(DIAS_POR_JANELA * 2L);

    Map<LocalDate, Long> porDia = new TreeMap<>();
    for (RegistroFocoDiario registro : registros) {
      if (registro.duracaoMs() > 0) {
        porDia.merge(registro.dia(), registro.duracaoMs(), Long::sum);
      }
    }

    List<RegistroFocoDiario> registrosPeriodo = filtrar(porDia, inicioPeriodo, fimPeriodo);
    List<RegistroFocoDiario> registrosComparacao = filtrar(porDia, inicioComparacao, fimComparacao);
    if (registrosPeriodo.size() < DIAS_MINIMOS_COM_REGISTRO
        || registrosComparacao.size() < DIAS_MINIMOS_COM_REGISTRO) {
      return Optional.empty();
    }

    long totalPeriodo = somar(registrosPeriodo);
    long totalComparacao = somar(registrosComparacao);
    if (minutosArredondados(totalPeriodo) == minutosArredondados(totalComparacao)) {
      return Optional.empty();
    }

    return Optional.of(
        new ResultadoDeDescoberta(
            inicioPeriodo,
            fimPeriodo,
            inicioComparacao,
            fimComparacao,
            totalPeriodo,
            totalComparacao,
            registrosPeriodo.size(),
            registrosComparacao.size(),
            registrosPeriodo,
            registrosComparacao));
  }

  private static List<RegistroFocoDiario> filtrar(
      Map<LocalDate, Long> porDia, LocalDate inicio, LocalDate fim) {
    return porDia.entrySet().stream()
        .filter(entrada -> !entrada.getKey().isBefore(inicio) && !entrada.getKey().isAfter(fim))
        .map(entrada -> new RegistroFocoDiario(entrada.getKey(), entrada.getValue()))
        .toList();
  }

  private static long somar(List<RegistroFocoDiario> registros) {
    return registros.stream().mapToLong(RegistroFocoDiario::duracaoMs).sum();
  }

  private static long minutosArredondados(long duracaoMs) {
    return Math.round((double) duracaoMs / MS_POR_MINUTO);
  }
}
