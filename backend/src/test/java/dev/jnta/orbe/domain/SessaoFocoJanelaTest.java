package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusSessao;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

class SessaoFocoJanelaTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");
  private static final UUID SESSAO = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final UUID TAREFA = UUID.fromString("11111111-1111-1111-1111-111111111111");

  @Test
  void recortaIntervaloDeTrabalhoQueCruzaAMeiaNoite() {
    Instant inicio = Instant.parse("2026-12-29T23:30:00Z");
    SessaoFoco encerrada =
        SessaoFoco.iniciar(SESSAO, TAREFA, inicio, UUID.randomUUID())
            .encerrar(inicio.plus(Duration.ofHours(1)));

    Duration dia29 =
        encerrada.duracaoTrabalhadaEntre(
            Instant.parse("2026-12-29T00:00:00Z"),
            Instant.parse("2026-12-30T00:00:00Z"),
            Instant.parse("2026-12-30T01:00:00Z"));
    Duration dia30 =
        encerrada.duracaoTrabalhadaEntre(
            Instant.parse("2026-12-30T00:00:00Z"),
            Instant.parse("2026-12-31T00:00:00Z"),
            Instant.parse("2026-12-30T01:00:00Z"));

    // Janela dia29 = 2026-12-29T00:00Z .. 2026-12-30T00:00Z (30 min de trabalho)
    assertThat(dia29).isEqualTo(Duration.ofMinutes(30));
    assertThat(dia30).isEqualTo(Duration.ofMinutes(30));
  }

  @Test
  void pausasNaoEntramNaJanela() {
    SessaoFoco sessao = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID());
    sessao = sessao.pausar(T0.plusSeconds(10), UUID.randomUUID());
    sessao = sessao.retomar(T0.plusSeconds(40), UUID.randomUUID());
    SessaoFoco encerrada = sessao.encerrar(T0.plusSeconds(60));

    Duration naJanela =
        encerrada.duracaoTrabalhadaEntre(T0, T0.plusSeconds(120), T0.plusSeconds(120));

    assertThat(naJanela).isEqualTo(Duration.ofSeconds(30));
  }

  @Test
  void sessaoAtivaAbertaEraCortadaNoAgoraENoFimDaJanela() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID());

    assertThat(ativa.duracaoTrabalhadaEntre(T0, T0.plusSeconds(20), T0.plusSeconds(10)))
        .isEqualTo(Duration.ofSeconds(10));
    assertThat(ativa.duracaoTrabalhadaEntre(T0, T0.plusSeconds(20), T0.plusSeconds(100)))
        .isEqualTo(Duration.ofSeconds(20));
    assertThat(
            ativa.duracaoTrabalhadaEntre(T0.plusSeconds(5), T0.plusSeconds(20), T0.plusSeconds(2)))
        .isEqualTo(Duration.ZERO);
  }

  @Test
  void janelaForaDaSessaoOuInvertidaDaZero() {
    SessaoFoco encerrada =
        SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID()).encerrar(T0.plusSeconds(10));

    assertThat(encerrada.duracaoTrabalhadaEntre(T0.plusSeconds(20), T0.plusSeconds(30), T0))
        .isEqualTo(Duration.ZERO);
    assertThat(encerrada.duracaoTrabalhadaEntre(T0.plusSeconds(10), T0, T0))
        .isEqualTo(Duration.ZERO);
    assertThat(encerrada.duracaoTrabalhadaEntre(T0, T0.plusSeconds(10), T0.plusSeconds(10)))
        .isEqualTo(Duration.ofSeconds(10));
  }

  @Test
  void sessaoPausadaNaoTemTrabalhoAberto() {
    SessaoFoco pausada =
        SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID())
            .pausar(T0.plusSeconds(5), UUID.randomUUID());

    assertThat(pausada.duracaoTrabalhadaEntre(T0, T0.plusSeconds(100), T0.plusSeconds(100)))
        .isEqualTo(Duration.ofSeconds(5));
  }

  @Property(tries = 120)
  void particionarAJanelaPreservaADuracaoTotal(
      @ForAll("blocos") List<Integer> trabalhosMs, @ForAll("blocos") List<Integer> pausasMs) {
    int n = Math.min(trabalhosMs.size(), pausasMs.size());
    Instant cursor = T0;
    SessaoFoco sessao = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID());
    for (int i = 0; i < n; i++) {
      cursor = cursor.plusMillis(trabalhosMs.get(i));
      if (i < n - 1) {
        sessao = sessao.pausar(cursor, UUID.randomUUID());
        cursor = cursor.plusMillis(pausasMs.get(i));
        sessao = sessao.retomar(cursor, UUID.randomUUID());
      }
    }
    SessaoFoco encerrada = sessao.encerrar(cursor);
    Instant fimJanela = T0.plus(Duration.ofHours(6));
    Instant meio = T0.plus(Duration.ofHours(3));

    Duration total = encerrada.duracaoTrabalhadaEntre(T0, fimJanela, fimJanela.plusSeconds(1));
    Duration parte1 = encerrada.duracaoTrabalhadaEntre(T0, meio, fimJanela.plusSeconds(1));
    Duration parte2 = encerrada.duracaoTrabalhadaEntre(meio, fimJanela, fimJanela.plusSeconds(1));

    assertThat(total).isGreaterThanOrEqualTo(Duration.ZERO).isEqualTo(parte1.plus(parte2));
    assertThat(encerrada.status()).isEqualTo(StatusSessao.ENCERRADA);
  }

  @Provide
  Arbitrary<List<Integer>> blocos() {
    return Arbitraries.integers().between(0, 300_000).list().ofMinSize(1).ofMaxSize(5);
  }
}
