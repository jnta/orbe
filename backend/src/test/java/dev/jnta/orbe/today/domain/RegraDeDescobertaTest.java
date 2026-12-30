package dev.jnta.orbe.today.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class RegraDeDescobertaTest {

  private static final LocalDate HOJE = LocalDate.parse("2026-12-29");

  private static List<RegistroFocoDiario> quatroDiasPorJanela(
      long msPorDiaAtual, long msPorDiaAnterior) {
    List<RegistroFocoDiario> registros = new ArrayList<>();
    for (int i = 0; i < 4; i++) {
      registros.add(new RegistroFocoDiario(HOJE.minusDays(1 + i), msPorDiaAtual));
      registros.add(new RegistroFocoDiario(HOJE.minusDays(8 + i), msPorDiaAnterior));
    }
    return registros;
  }

  @org.junit.jupiter.api.Test
  void janelasSaoSeteDiasCompletosTerminandoOntem() {
    assertThat(RegraDeDescoberta.inicioDaColeta(HOJE)).isEqualTo(LocalDate.parse("2026-12-15"));

    var resultado =
        RegraDeDescoberta.avaliar(HOJE, quatroDiasPorJanela(60 * 60_000L, 30 * 60_000L))
            .orElseThrow();

    assertThat(resultado.periodoInicio()).isEqualTo(LocalDate.parse("2026-12-22"));
    assertThat(resultado.periodoFim()).isEqualTo(LocalDate.parse("2026-12-28"));
    assertThat(resultado.comparacaoInicio()).isEqualTo(LocalDate.parse("2026-12-15"));
    assertThat(resultado.comparacaoFim()).isEqualTo(LocalDate.parse("2026-12-21"));
    assertThat(resultado.totalPeriodoMs()).isEqualTo(4 * 60 * 60_000L);
    assertThat(resultado.totalComparacaoMs()).isEqualTo(4 * 30 * 60_000L);
    assertThat(resultado.diasComRegistroPeriodo()).isEqualTo(4);
    assertThat(resultado.diasComRegistroComparacao()).isEqualTo(4);
    assertThat(resultado.registrosPeriodo()).hasSize(4);
    assertThat(resultado.registrosComparacao()).hasSize(4);
  }

  @org.junit.jupiter.api.Test
  void semQuatroDiasEmAlgumaDasJanelasNaoHaDescoberta() {
    List<RegistroFocoDiario> menosDeQuatro = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      menosDeQuatro.add(new RegistroFocoDiario(HOJE.minusDays(1 + i), 60 * 60_000L));
    }
    for (int i = 0; i < 4; i++) {
      menosDeQuatro.add(new RegistroFocoDiario(HOJE.minusDays(8 + i), 30 * 60_000L));
    }

    assertThat(RegraDeDescoberta.avaliar(HOJE, menosDeQuatro)).isEmpty();

    List<RegistroFocoDiario> outroLado = new ArrayList<>();
    for (int i = 0; i < 4; i++) {
      outroLado.add(new RegistroFocoDiario(HOJE.minusDays(1 + i), 60 * 60_000L));
    }
    for (int i = 0; i < 3; i++) {
      outroLado.add(new RegistroFocoDiario(HOJE.minusDays(8 + i), 30 * 60_000L));
    }
    assertThat(RegraDeDescoberta.avaliar(HOJE, outroLado)).isEmpty();
  }

  @org.junit.jupiter.api.Test
  void diferencaArredondadaZeroNaoGeraDescoberta() {
    assertThat(RegraDeDescoberta.avaliar(HOJE, quatroDiasPorJanela(60 * 60_000L, 60 * 60_000L)))
        .isEmpty();
    // 4 x 60s = 4 min; 4 x 60,5s = 4,03 min; ambos arredondam para 4 min.
    assertThat(RegraDeDescoberta.avaliar(HOJE, quatroDiasPorJanela(60_000L, 60_500L))).isEmpty();
  }

  @org.junit.jupiter.api.Test
  void ignoraRegistrosForaDasJanelasERegistrosZeroESomaDuplicados() {
    List<RegistroFocoDiario> registros =
        new ArrayList<>(quatroDiasPorJanela(60 * 60_000L, 30 * 60_000L));
    registros.add(new RegistroFocoDiario(HOJE, 10 * 60 * 60_000L));
    registros.add(new RegistroFocoDiario(HOJE.minusDays(15), 10 * 60 * 60_000L));
    registros.add(new RegistroFocoDiario(HOJE.minusDays(2), 0));
    registros.add(new RegistroFocoDiario(HOJE.minusDays(3), 30 * 60_000L));

    var resultado = RegraDeDescoberta.avaliar(HOJE, registros).orElseThrow();

    assertThat(resultado.totalPeriodoMs()).isEqualTo(270 * 60_000L);
    assertThat(resultado.diasComRegistroPeriodo()).isEqualTo(4);
    assertThat(resultado.registrosPeriodo()).hasSize(4);
    assertThat(resultado.registrosPeriodo())
        .anySatisfy(registro -> {
          if (registro.dia().equals(HOJE.minusDays(3))) {
            assertThat(registro.duracaoMs()).isEqualTo(90 * 60_000L);
          }
        });
  }

  @Property(tries = 150)
  void descobertaSoExisteComEvidenciaMinimaEDiferencaNaoNula(
      @ForAll @IntRange(min = 0, max = 120) List<Integer> minutosPorDia) {
    List<RegistroFocoDiario> registros = new ArrayList<>();
    for (int i = 0; i < Math.min(14, minutosPorDia.size()); i++) {
      int minutos = minutosPorDia.get(i);
      if (minutos > 0) {
        registros.add(new RegistroFocoDiario(HOJE.minusDays(i + 1), minutos * 60_000L));
      }
    }
    long diasAtual = registros.stream().filter(r -> !r.dia().isBefore(HOJE.minusDays(7))).count();
    long diasAnterior =
        registros.stream()
            .filter(
                r -> r.dia().isBefore(HOJE.minusDays(7)) && !r.dia().isBefore(HOJE.minusDays(14)))
            .count();
    long totalAtual =
        registros.stream()
            .filter(r -> !r.dia().isBefore(HOJE.minusDays(7)))
            .mapToLong(RegistroFocoDiario::duracaoMs)
            .sum();
    long totalAnterior =
        registros.stream()
            .filter(r -> r.dia().isBefore(HOJE.minusDays(7)))
            .mapToLong(RegistroFocoDiario::duracaoMs)
            .sum();
    boolean deveExistir =
        diasAtual >= 4
            && diasAnterior >= 4
            && Math.round(totalAtual / 60_000.0) != Math.round(totalAnterior / 60_000.0);

    var resultado = RegraDeDescoberta.avaliar(HOJE, registros);

    assertThat(resultado.isPresent()).isEqualTo(deveExistir);
    resultado.ifPresent(d -> {
      assertThat(d.diasComRegistroPeriodo()).isGreaterThanOrEqualTo(4);
      assertThat(d.diasComRegistroComparacao()).isGreaterThanOrEqualTo(4);
      assertThat(Math.round(d.totalPeriodoMs() / 60_000.0))
          .isNotEqualTo(Math.round(d.totalComparacaoMs() / 60_000.0));
      assertThat(d.periodoFim()).isEqualTo(HOJE.minusDays(1));
      assertThat(d.periodoInicio()).isEqualTo(HOJE.minusDays(7));
      assertThat(d.comparacaoFim()).isEqualTo(HOJE.minusDays(8));
      assertThat(d.comparacaoInicio()).isEqualTo(HOJE.minusDays(14));
    });
  }
}
