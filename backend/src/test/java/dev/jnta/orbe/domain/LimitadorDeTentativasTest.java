package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jnta.orbe.identity.application.LimitadorDeTentativas;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LimitadorDeTentativasTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");

  @Test
  void bloqueiaAposCincoFalhasPorUmMinutoEClearsComSucesso() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas();
    for (int i = 0; i < 5; i++) {
      assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(i))).isFalse();
      limitador.registrarFalha("jnta", T0.plusSeconds(i));
    }

    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(10))).isTrue();
    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(70))).isFalse();

    limitador.registrarFalha("jnta", T0.plusSeconds(5));
    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(10))).isTrue();
    limitador.limpar("jnta");
    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(10))).isFalse();
  }

  @Test
  void janelaExpiradaRecomecaContagem() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas();
    for (int i = 0; i < 4; i++) {
      limitador.registrarFalha("jnta", T0.plusSeconds(i));
    }

    Instant depoisDaJanela = T0.plusSeconds(301);
    limitador.registrarFalha("jnta", depoisDaJanela);

    assertThat(limitador.estaBloqueado("jnta", depoisDaJanela.plusSeconds(1))).isFalse();
  }

  @Test
  void falhasDeUsuariosDiferentesNaoSeMisturam() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas();
    for (int i = 0; i < 5; i++) {
      limitador.registrarFalha("outro", T0.plusSeconds(i));
    }

    assertThat(limitador.estaBloqueado("outro", T0.plusSeconds(10))).isTrue();
    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(10))).isFalse();
  }
}
