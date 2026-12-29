package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.domain.IntervaloSessao;
import dev.jnta.orbe.tasks.domain.TipoIntervalo;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IntervaloSessaoTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");

  @Test
  void rejeitaFimAnteriorAoInicio() {
    assertThatThrownBy(() ->
            new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0, T0.minusSeconds(1)))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void encerrarFechaUmIntervaloAbertoNoInstantePedido() {
    IntervaloSessao aberto =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0, null);

    IntervaloSessao fechado = aberto.encerrarEm(T0.plusSeconds(5));

    assertThat(aberto.aberto()).isTrue();
    assertThat(fechado.aberto()).isFalse();
    assertThat(fechado.fimEm()).isEqualTo(T0.plusSeconds(5));
    assertThat(fechado.duracao(T0.plusSeconds(50))).isEqualTo(Duration.ofSeconds(5));
  }

  @Test
  void encerrarIntervaloJaFechadoEIdempotente() {
    IntervaloSessao fechado =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0, T0.plusSeconds(5));

    assertThat(fechado.encerrarEm(T0.plusSeconds(99))).isSameAs(fechado);
  }

  @Test
  void encerrarAntesDoInicioRejeita() {
    IntervaloSessao aberto =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0, null);

    assertThatThrownBy(() -> aberto.encerrarEm(T0.minusSeconds(1)))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void duracaoDeIntervaloAbertoNuncaENegativa() {
    IntervaloSessao aberto =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0, null);

    assertThat(aberto.duracao(T0.minusSeconds(10))).isEqualTo(Duration.ZERO);
    assertThat(aberto.duracao(T0)).isEqualTo(Duration.ZERO);
    assertThat(aberto.duracao(T0.plusSeconds(7))).isEqualTo(Duration.ofSeconds(7));
  }

  @Test
  void duracaoDeTrabalhoIgnoraPausaEMantemTrabalho() {
    IntervaloSessao trabalho =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0, T0.plusSeconds(3));
    IntervaloSessao pausa =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.PAUSA, T0, T0.plusSeconds(3));

    assertThat(trabalho.duracaoTrabalho(T0.plusSeconds(10))).isEqualTo(Duration.ofSeconds(3));
    assertThat(pausa.duracaoTrabalho(T0.plusSeconds(10))).isEqualTo(Duration.ZERO);
  }
}
