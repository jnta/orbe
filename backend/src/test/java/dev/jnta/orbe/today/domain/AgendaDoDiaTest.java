package dev.jnta.orbe.today.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class AgendaDoDiaTest {

  private static final LocalDate DIA = LocalDate.parse("2026-12-29");
  private static final Instant CRIADO = Instant.parse("2026-12-29T12:00:00Z");

  private static Compromisso c(String titulo, String inicio, @Nullable String fim) {
    return new Compromisso(
        UUID.randomUUID(),
        titulo,
        DIA,
        LocalTime.parse(inicio),
        fim == null ? null : LocalTime.parse(fim),
        CRIADO);
  }

  @Test
  void ordenaPorInicioDepoisCriacaoEId() {
    Compromisso tarde = c("Tarde", "14:00", "15:00");
    Compromisso manha =
        new Compromisso(UUID.randomUUID(), "Manhã", DIA, LocalTime.of(9, 0), null, CRIADO);
    AgendaDoDia agenda = new AgendaDoDia(DIA, List.of(tarde, manha));

    assertThat(agenda.ordenados()).containsExactly(manha, tarde);
  }

  @Test
  void proximoPrefereCompromissoEmAndamentoDepoisProximoFuturo() {
    Compromisso passado = c("Passado", "08:00", "09:00");
    Compromisso emAndamento = c("Agora", "09:30", "10:30");
    Compromisso futuro = c("Futuro", "14:00", "15:30");
    Compromisso semFimPassado = c("Sem fim", "09:10", null);
    AgendaDoDia agenda = new AgendaDoDia(DIA, List.of(futuro, passado, emAndamento, semFimPassado));

    var proximo = agenda.proximo(LocalTime.of(10, 0)).orElseThrow();

    assertThat(proximo.compromisso()).isEqualTo(emAndamento);
    assertThat(proximo.emAndamento()).isTrue();
  }

  @Test
  void semEmAndamentoProximoEInicioFuturoIncluindoSemFim() {
    Compromisso futuroSemFim = c("Sem fim futuro", "14:00", null);
    Compromisso futuroComFim = c("Com fim", "15:00", "16:00");
    AgendaDoDia agenda = new AgendaDoDia(DIA, List.of(futuroComFim, futuroSemFim));

    var proximo = agenda.proximo(LocalTime.of(10, 0)).orElseThrow();

    assertThat(proximo.compromisso()).isEqualTo(futuroSemFim);
    assertThat(proximo.emAndamento()).isFalse();
  }

  @Test
  void semCompromissoRestanteProximoEVerdecicadeVazio() {
    AgendaDoDia agenda =
        new AgendaDoDia(DIA, List.of(c("Passado", "08:00", "09:00"), c("Sem fim", "08:30", null)));

    assertThat(agenda.proximo(LocalTime.of(10, 0))).isEmpty();
  }

  @Test
  void reservadoSomaApenasComFimEContaSemDuracao() {
    AgendaDoDia agenda =
        new AgendaDoDia(
            DIA,
            List.of(
                c("A", "09:00", "10:30"),
                c("B", "11:00", "11:30"),
                c("C", "12:00", null),
                c("D", "15:00", null)));

    var reservado = agenda.resumoReservado();

    assertThat(reservado.tempoReservadoMs()).isEqualTo(Duration.ofHours(2).toMillis());
    assertThat(reservado.comDuracao()).isEqualTo(2);
    assertThat(reservado.semDuracao()).isEqualTo(2);
  }

  @Test
  void agendaVaziaTemReservadoZeroObservado() {
    var reservado = new AgendaDoDia(DIA, List.of()).resumoReservado();

    assertThat(reservado.tempoReservadoMs()).isZero();
    assertThat(reservado.comDuracao()).isZero();
    assertThat(reservado.semDuracao()).isZero();
  }

  @Property(tries = 100)
  void reservadoNuncaENegativoESomaAsDuracaoosComFim(
      @ForAll("compromissos") List<Compromisso> compromissos) {
    var reservado = new AgendaDoDia(DIA, compromissos).resumoReservado();
    long esperado =
        compromissos.stream()
            .filter(compromisso -> compromisso.fim() != null)
            .mapToLong(
                compromisso -> Duration.between(compromisso.inicio(), compromisso.fim()).toMillis())
            .sum();

    assertThat(reservado.tempoReservadoMs()).isEqualTo(esperado).isNotNegative();
    assertThat(reservado.comDuracao() + reservado.semDuracao()).isEqualTo(compromissos.size());
  }

  @Provide
  Arbitrary<List<Compromisso>> compromissos() {
    return Arbitraries.integers()
        .between(0, 19 * 60)
        .flatMap(inicioMin ->
            Arbitraries.integers()
                .between(0, 4 * 60)
                .flatMap(duracaoMin ->
                    Arbitraries.of(true, false)
                        .map(comFim -> {
                          LocalTime inicio = LocalTime.of(inicioMin / 60, inicioMin % 60);
                          LocalTime fim =
                              comFim && duracaoMin > 0 ? inicio.plusMinutes(duracaoMin) : null;
                          return new Compromisso(
                              UUID.randomUUID(),
                              "Compromisso",
                              DIA,
                              inicio,
                              fim,
                              CRIADO.plusSeconds(duracaoMin));
                        })))
        .list()
        .ofMaxSize(12);
  }

  @Property(tries = 50)
  void todosOsCompromissosDeUmaAgendaSaoConsideradosNoProximoOuAusentes(
      @ForAll("compromissos") List<Compromisso> compromissos, @ForAll int agoraMin) {
    int minutosAgora = Math.floorMod(agoraMin, 24 * 60);
    LocalTime agora = LocalTime.of(minutosAgora / 60, minutosAgora % 60);
    var proximo = new AgendaDoDia(DIA, new ArrayList<>(compromissos)).proximo(agora);

    proximo.ifPresent(encontrado -> {
      assertThat(compromissos).contains(encontrado.compromisso());
      if (encontrado.emAndamento()) {
        Compromisso c = encontrado.compromisso();
        assertThat(c.fim()).isNotNull();
        assertThat(agora).isAfterOrEqualTo(c.inicio()).isBefore(c.fim());
      } else {
        assertThat(agora).isBeforeOrEqualTo(encontrado.compromisso().inicio());
      }
    });
  }
}
