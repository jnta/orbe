package dev.jnta.orbe.today.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CompromissoTest {

  private static final Instant AGORA = Instant.parse("2026-12-29T12:00:00Z");
  private static final LocalDate DIA = LocalDate.parse("2026-12-29");

  @Test
  void criaCompromissoNormalizandoTitulo() {
    Compromisso compromisso =
        Compromisso.criar(
            UUID.randomUUID(),
            "  Consulta de rotina  ",
            DIA,
            LocalTime.of(14, 0),
            LocalTime.of(15, 30),
            AGORA);

    assertThat(compromisso.titulo()).isEqualTo("Consulta de rotina");
    assertThat(compromisso.dia()).isEqualTo(DIA);
    assertThat(compromisso.inicio()).isEqualTo(LocalTime.of(14, 0));
    assertThat(compromisso.fim()).isEqualTo(LocalTime.of(15, 30));
  }

  @Test
  void aceitaCompromissoSemFim() {
    Compromisso compromisso =
        Compromisso.criar(
            UUID.randomUUID(), "Ligar para o banco", DIA, LocalTime.of(9, 0), null, AGORA);

    assertThat(compromisso.fim()).isNull();
  }

  @Test
  void rejeitaTituloVazioOuLongoDemais() {
    assertThatThrownBy(
            () -> Compromisso.criar(UUID.randomUUID(), "   ", DIA, LocalTime.of(9, 0), null, AGORA))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() ->
            Compromisso.criar(
                UUID.randomUUID(), "a".repeat(121), DIA, LocalTime.of(9, 0), null, AGORA))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaFimIgualOuAnteriorAoInicio() {
    assertThatThrownBy(() ->
            Compromisso.criar(
                UUID.randomUUID(), "Reunião", DIA, LocalTime.of(14, 0), LocalTime.of(14, 0), AGORA))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() ->
            Compromisso.criar(
                UUID.randomUUID(),
                "Reunião",
                DIA,
                LocalTime.of(14, 0),
                LocalTime.of(13, 59),
                AGORA))
        .isInstanceOf(ErroDeDominio.class);
  }
}
