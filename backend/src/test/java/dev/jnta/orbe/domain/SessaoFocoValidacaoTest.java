package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.domain.IntervaloSessao;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusSessao;
import dev.jnta.orbe.tasks.domain.TipoIntervalo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class SessaoFocoValidacaoTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");
  private static final UUID SESSAO = UUID.fromString("22222222-2222-2222-2222-222222222222");
  private static final UUID TAREFA = UUID.fromString("11111111-1111-1111-1111-111111111111");

  private static IntervaloSessao trabalho(Instant inicio, @Nullable Instant fim) {
    return new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, inicio, fim);
  }

  private static IntervaloSessao pausa(Instant inicio, @Nullable Instant fim) {
    return new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.PAUSA, inicio, fim);
  }

  private static SessaoFoco sessao(
      StatusSessao status,
      @Nullable Instant encerradaEm,
      List<IntervaloSessao> intervalos,
      long versao) {
    return new SessaoFoco(SESSAO, TAREFA, status, T0, encerradaEm, intervalos, versao);
  }

  @Test
  void rejeitaVersaoNegativa() {
    assertThatThrownBy(() -> sessao(StatusSessao.ATIVA, null, List.of(trabalho(T0, null)), -1))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaEncerradaSemEncerradaEm() {
    assertThatThrownBy(
            () -> sessao(StatusSessao.ENCERRADA, null, List.of(trabalho(T0, T0.plusSeconds(1))), 1))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaEmAndamentoComEncerradaEm() {
    assertThatThrownBy(
            () -> sessao(StatusSessao.ATIVA, T0.plusSeconds(1), List.of(trabalho(T0, null)), 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaListaDeIntervalosVazia() {
    assertThatThrownBy(() -> sessao(StatusSessao.ATIVA, null, List.of(), 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaIntervaloAbertoQueNaoSejaOUltimo() {
    List<IntervaloSessao> intervalos =
        List.of(
            trabalho(T0, T0.plusSeconds(1)),
            pausa(T0.plusSeconds(1), T0.plusSeconds(2)),
            new IntervaloSessao(UUID.randomUUID(), TipoIntervalo.TRABALHO, T0.plusSeconds(2), null),
            trabalho(T0.plusSeconds(3), T0.plusSeconds(4)));
    assertThatThrownBy(() -> sessao(StatusSessao.ATIVA, null, intervalos, 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaPrimeiroIntervaloQueNaoComecaComASessao() {
    assertThatThrownBy(
            () -> sessao(StatusSessao.ATIVA, null, List.of(trabalho(T0.plusSeconds(1), null)), 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaSessaoQueComecaComPausa() {
    assertThatThrownBy(() -> sessao(StatusSessao.ATIVA, null, List.of(pausa(T0, null)), 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaIntervalosDoMesmoTipo() {
    List<IntervaloSessao> intervalos =
        List.of(trabalho(T0, T0.plusSeconds(1)), trabalho(T0.plusSeconds(1), null));
    assertThatThrownBy(() -> sessao(StatusSessao.ATIVA, null, intervalos, 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaIntervalosSobrepostos() {
    List<IntervaloSessao> intervalos =
        List.of(trabalho(T0, T0.plusSeconds(10)), pausa(T0.plusSeconds(5), null));
    assertThatThrownBy(() -> sessao(StatusSessao.PAUSADA, null, intervalos, 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaAtivaQueNaoTerminaComTrabalhoAberto() {
    assertThatThrownBy(() ->
            sessao(
                StatusSessao.ATIVA,
                null,
                List.of(trabalho(T0, T0.plusSeconds(1)), pausa(T0.plusSeconds(1), null)),
                0))
        .isInstanceOf(ErroDeDominio.class);
    assertThatThrownBy(
            () -> sessao(StatusSessao.ATIVA, null, List.of(trabalho(T0, T0.plusSeconds(1))), 0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaPausadaQueNaoTerminaComPausaAberta() {
    assertThatThrownBy(() -> sessao(StatusSessao.PAUSADA, null, List.of(trabalho(T0, null)), 0))
        .isInstanceOf(ErroDeDominio.class);
    assertThatThrownBy(() ->
            sessao(
                StatusSessao.PAUSADA,
                null,
                List.of(
                    trabalho(T0, T0.plusSeconds(1)), pausa(T0.plusSeconds(1), T0.plusSeconds(2))),
                0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void rejeitaEncerradaComIntervaloAberto() {
    assertThatThrownBy(
            () -> sessao(StatusSessao.ENCERRADA, T0.plusSeconds(1), List.of(trabalho(T0, null)), 1))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void estadosAbertosEFechadosSaoCoerentes() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID());
    SessaoFoco pausada = ativa.pausar(T0.plusSeconds(1), UUID.randomUUID());
    SessaoFoco encerrada = ativa.encerrar(T0.plusSeconds(2));

    assertThat(ativa.aberta()).isTrue();
    assertThat(pausada.aberta()).isTrue();
    assertThat(encerrada.aberta()).isFalse();
  }

  @Test
  void pausarERetomarNoMesmoInstanteSaoValidos() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID());
    SessaoFoco pausada = ativa.pausar(T0, UUID.randomUUID());
    SessaoFoco retomada = pausada.retomar(T0, UUID.randomUUID());

    assertThat(pausada.duracaoTrabalhada(T0)).isZero();
    assertThat(retomada.status()).isEqualTo(StatusSessao.ATIVA);
  }

  @Test
  void retomarAntesDoInicioDaPausaEDominioInvalido() {
    SessaoFoco pausada =
        SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID())
            .pausar(T0.plusSeconds(10), UUID.randomUUID());

    assertThatThrownBy(() -> pausada.retomar(T0.plusSeconds(9), UUID.randomUUID()))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void encerrarAntesDoInicioDoIntervaloAbertoEDominioInvalido() {
    SessaoFoco ativa = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID());

    assertThatThrownBy(() -> ativa.encerrar(T0.minusSeconds(1))).isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void encerrarNoInstanteDoInicioZeraDuracao() {
    SessaoFoco encerrada = SessaoFoco.iniciar(SESSAO, TAREFA, T0, UUID.randomUUID()).encerrar(T0);

    assertThat(encerrada.duracaoTrabalhada(T0)).isZero();
    assertThat(encerrada.intervalos().getLast().fimEm()).isEqualTo(T0);
  }
}
