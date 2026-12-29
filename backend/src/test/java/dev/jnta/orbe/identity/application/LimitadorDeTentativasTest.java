package dev.jnta.orbe.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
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

  @Test
  void limpaEntradasExpiradasNaProximaFalha() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas(100);
    for (int i = 0; i < 10; i++) {
      limitador.registrarFalha("antigo-" + i, T0);
    }
    assertThat(limitador.quantidadeDeChaves()).isEqualTo(10);

    limitador.registrarFalha("novo", T0.plus(Duration.ofMinutes(6)));

    assertThat(limitador.quantidadeDeChaves()).isEqualTo(1);
    assertThat(limitador.estaBloqueado("antigo-0", T0.plus(Duration.ofMinutes(6)))).isFalse();
  }

  @Test
  void leituraDeChaveExpiradaRemoveEstado() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas(100);
    for (int i = 0; i < 5; i++) {
      limitador.registrarFalha("jnta", T0.plusSeconds(i));
    }
    assertThat(limitador.quantidadeDeChaves()).isEqualTo(1);

    assertThat(limitador.estaBloqueado("jnta", T0.plus(Duration.ofMinutes(6)))).isFalse();
    assertThat(limitador.quantidadeDeChaves()).isZero();
  }

  @Test
  void limitaQuantidadeDeChavesRemovendoAEntradaMaisAntiga() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas(3);
    limitador.registrarFalha("a", T0);
    limitador.registrarFalha("b", T0.plusSeconds(1));
    limitador.registrarFalha("c", T0.plusSeconds(2));
    assertThat(limitador.quantidadeDeChaves()).isEqualTo(3);

    limitador.registrarFalha("d", T0.plusSeconds(3));
    assertThat(limitador.quantidadeDeChaves()).isEqualTo(3);

    for (int i = 0; i < 4; i++) {
      limitador.registrarFalha("a", T0.plusSeconds(4 + i));
    }
    assertThat(limitador.estaBloqueado("a", T0.plusSeconds(8))).isFalse();
    limitador.registrarFalha("a", T0.plusSeconds(9));
    assertThat(limitador.estaBloqueado("a", T0.plusSeconds(10))).isTrue();
    assertThat(limitador.quantidadeDeChaves()).isEqualTo(3);
  }

  @Test
  void normalizaChavePorCaixaEspacosETamanhoMaximo() {
    LimitadorDeTentativas limitador = new LimitadorDeTentativas(2);
    for (int i = 0; i < 5; i++) {
      limitador.registrarFalha("  JNTA  ", T0.plusSeconds(i));
    }
    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(10))).isTrue();
    limitador.limpar("JNTA");
    assertThat(limitador.estaBloqueado("jnta", T0.plusSeconds(10))).isFalse();

    String prefixoLongo = "x".repeat(200);
    limitador.registrarFalha(prefixoLongo + "a", T0);
    limitador.registrarFalha(prefixoLongo + "b", T0.plusSeconds(1));
    assertThat(limitador.quantidadeDeChaves()).isEqualTo(1);
  }
}
