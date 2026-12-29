package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.domain.IntervaloSessao;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusSessao;
import dev.jnta.orbe.tasks.domain.TipoIntervalo;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

class SessaoFocoTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");
  private static final UUID TAREFA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID SESSAO_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

  @Test
  void cicloComPausaDescontaPausaEDuracaoEQuedaSomaDosTrabalhos() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID());
    Instant tPausa = T0.plusSeconds(10);
    SessaoFoco pausada = ativa.pausar(tPausa, UUID.randomUUID());
    Instant tRetomada = tPausa.plusSeconds(30);
    SessaoFoco retomada = pausada.retomar(tRetomada, UUID.randomUUID());
    Instant tFim = tRetomada.plusSeconds(20);
    SessaoFoco encerrada = retomada.encerrar(tFim);

    assertThat(encerrada.status()).isEqualTo(StatusSessao.ENCERRADA);
    assertThat(encerrada.encerradaEm()).isEqualTo(tFim);
    assertThat(encerrada.duracaoTrabalhada(tFim.plusSeconds(999)))
        .isEqualTo(Duration.ofSeconds(30));
    assertThat(encerrada.intervalos())
        .extracting(IntervaloSessao::tipo)
        .containsExactly(TipoIntervalo.TRABALHO, TipoIntervalo.PAUSA, TipoIntervalo.TRABALHO);
    assertThat(encerrada.intervalos())
        .allSatisfy(intervalo -> assertThat(intervalo.aberto()).isFalse());
    assertThat(encerrada.versao()).isEqualTo(3);
    assertThat(encerrada.tarefaId()).isEqualTo(TAREFA_ID);
  }

  @Test
  void duracaoDurantePausaFicaConstanteENaoContaTempoDePausa() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID());
    Instant tPausa = T0.plusSeconds(10);
    SessaoFoco pausada = ativa.pausar(tPausa, UUID.randomUUID());

    assertThat(pausada.duracaoTrabalhada(tPausa.plusSeconds(300)))
        .isEqualTo(Duration.ofSeconds(10));
    assertThat(pausada.duracaoTrabalhada(tPausa.plusSeconds(3600)))
        .isEqualTo(Duration.ofSeconds(10));
  }

  @Test
  void encerrarPausadaFechaAPausaSemContarComoTrabalho() {
    SessaoFoco pausada =
        SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID())
            .pausar(T0.plusSeconds(15), UUID.randomUUID());

    Instant tFim = T0.plusSeconds(120);
    SessaoFoco encerrada = pausada.encerrar(tFim);

    assertThat(encerrada.status()).isEqualTo(StatusSessao.ENCERRADA);
    assertThat(encerrada.duracaoTrabalhada(tFim)).isEqualTo(Duration.ofSeconds(15));
    assertThat(encerrada.intervalos().getLast().fimEm()).isEqualTo(tFim);
  }

  @Test
  void encerrarEIdempotente() {
    SessaoFoco encerrada =
        SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID()).encerrar(T0.plusSeconds(5));

    SessaoFoco deNovo = encerrada.encerrar(T0.plusSeconds(500));

    assertThat(deNovo).isSameAs(encerrada);
    assertThat(deNovo.versao()).isEqualTo(1);
    assertThat(deNovo.duracaoTrabalhada(T0.plusSeconds(500))).isEqualTo(Duration.ofSeconds(5));
  }

  @Test
  void transicoesInvalidasSaoConflitoDeEstado() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID());
    SessaoFoco pausada = ativa.pausar(T0.plusSeconds(1), UUID.randomUUID());
    SessaoFoco encerrada = ativa.encerrar(T0.plusSeconds(1));

    assertThatThrownBy(() -> pausada.pausar(T0.plusSeconds(2), UUID.randomUUID()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
    assertThatThrownBy(() -> ativa.retomar(T0.plusSeconds(2), UUID.randomUUID()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
    assertThatThrownBy(() -> encerrada.pausar(T0.plusSeconds(2), UUID.randomUUID()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
    assertThatThrownBy(() -> encerrada.retomar(T0.plusSeconds(2), UUID.randomUUID()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
  }

  @Test
  void instanteAnteriorNaoGeraDuracaoNegativaNemPausaInvalida() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID());

    assertThat(ativa.duracaoTrabalhada(T0.minusSeconds(60))).isEqualTo(Duration.ZERO);
    assertThatThrownBy(() -> ativa.pausar(T0.minusSeconds(1), UUID.randomUUID()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
  }

  @Test
  void intervaloDePausaNaoContribuiComDuracao() {
    IntervaloSessao pausa =
        new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.PAUSA, T0, T0.plusSeconds(50));

    assertThat(pausa.duracaoTrabalho(T0.plusSeconds(100))).isEqualTo(Duration.ZERO);
  }

  @Property(tries = 200)
  void somaDosIntervalosDeTrabalhoIgnoraPausas(
      @ForAll("blocos") java.util.List<Integer> trabalhosMs,
      @ForAll("blocos") java.util.List<Integer> pausasMs) {
    int n = Math.min(trabalhosMs.size(), pausasMs.size());
    Instant cursor = T0;
    SessaoFoco sessao = SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID());
    long esperadoMs = 0;
    for (int i = 0; i < n; i++) {
      long trabalho = trabalhosMs.get(i);
      cursor = cursor.plusMillis(trabalho);
      esperadoMs += trabalho;
      if (i == n - 1) {
        assertThat(sessao.duracaoTrabalhada(cursor).toMillis()).isEqualTo(esperadoMs);
      }
      Instant inicioPausa = cursor;
      sessao = sessao.pausar(inicioPausa, UUID.randomUUID());
      cursor = cursor.plusMillis(pausasMs.get(i));
      assertThat(sessao.duracaoTrabalhada(cursor).toMillis())
          .as("pausa não altera o tempo trabalhado")
          .isEqualTo(esperadoMs);
      if (i < n - 1) {
        sessao = sessao.retomar(cursor, UUID.randomUUID());
      }
    }
    SessaoFoco encerrada = sessao.encerrar(cursor);
    assertThat(encerrada.duracaoTrabalhada(cursor).toMillis()).isEqualTo(esperadoMs);
    assertThat(encerrada.status()).isEqualTo(StatusSessao.ENCERRADA);
  }

  @Property(tries = 200)
  void duracaoEMonotonicaNoTempo(
      @ForAll("blocos") java.util.List<Integer> trabalhosMs,
      @ForAll("blocos") java.util.List<Integer> pausasMs) {
    int n = Math.min(trabalhosMs.size(), pausasMs.size());
    Instant cursor = T0;
    SessaoFoco sessao = SessaoFoco.iniciar(SESSAO_ID, TAREFA_ID, T0, UUID.randomUUID());
    Duration anterior = Duration.ZERO;
    for (int i = 0; i < n; i++) {
      cursor = cursor.plusMillis(trabalhosMs.get(i));
      Duration atual = sessao.duracaoTrabalhada(cursor);
      assertThat(atual).isGreaterThanOrEqualTo(anterior);
      anterior = atual;
      sessao = sessao.pausar(cursor, UUID.randomUUID());
      cursor = cursor.plusMillis(pausasMs.get(i));
      Duration naPausa = sessao.duracaoTrabalhada(cursor);
      assertThat(naPausa).isEqualTo(anterior);
      if (i < n - 1) {
        sessao = sessao.retomar(cursor, UUID.randomUUID());
      }
    }
    SessaoFoco encerrada = sessao.encerrar(cursor);
    assertThat(encerrada.duracaoTrabalhada(cursor)).isGreaterThanOrEqualTo(anterior);
  }

  @Provide
  Arbitrary<java.util.List<Integer>> blocos() {
    return Arbitraries.integers().between(0, 300_000).list().ofMinSize(1).ofMaxSize(8);
  }
}
