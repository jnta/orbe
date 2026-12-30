package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.domain.StatusTarefa;
import dev.jnta.orbe.tasks.domain.Tarefa;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TarefaTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");

  @Test
  void criarAbreTarefaComVersaoZeroETituloNormalizado() {
    Tarefa tarefa = Tarefa.criar(UUID.randomUUID(), "  Estudar arquitetura  ", T0);

    assertThat(tarefa.status()).isEqualTo(StatusTarefa.ABERTA);
    assertThat(tarefa.titulo()).isEqualTo("Estudar arquitetura");
    assertThat(tarefa.criadaEm()).isEqualTo(T0);
    assertThat(tarefa.atualizadaEm()).isEqualTo(T0);
    assertThat(tarefa.versao()).isZero();
    assertThat(tarefa.aberta()).isTrue();
  }

  @Test
  void tituloVazioOuLongoDemaisEDominioInvalido() {
    assertThatThrownBy(() -> Tarefa.criar(UUID.randomUUID(), "   ", T0))
        .isInstanceOf(ErroDeDominio.class)
        .satisfies(erro ->
            assertThat(((ErroDeDominio) erro).motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() -> Tarefa.criar(UUID.randomUUID(), "a".repeat(201), T0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void tituloNoLimiteMaximoEValido() {
    Tarefa tarefa = Tarefa.criar(UUID.randomUUID(), "a".repeat(200), T0);

    assertThat(tarefa.titulo()).hasSize(200);
  }

  @Test
  void versaoNegativaEDominioInvalido() {
    assertThatThrownBy(
            () -> new Tarefa(UUID.randomUUID(), "Tarefa", StatusTarefa.ABERTA, T0, T0, -1))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void concluirMudaStatusEIncrementaVersao() {
    Tarefa aberta = Tarefa.criar(UUID.randomUUID(), "Escrever testes", T0);

    Instant t1 = T0.plusSeconds(60);
    Tarefa concluida = aberta.concluir(t1);

    assertThat(concluida.status()).isEqualTo(StatusTarefa.CONCLUIDA);
    assertThat(concluida.atualizadaEm()).isEqualTo(t1);
    assertThat(concluida.criadaEm()).isEqualTo(T0);
    assertThat(concluida.versao()).isEqualTo(1);
    assertThat(concluida.aberta()).isFalse();
  }

  @Test
  void reabrirVoltaParaAbertaEIncrementaVersaoUmaVez() {
    Tarefa concluida = Tarefa.criar(UUID.randomUUID(), "Reabrir", T0).concluir(T0.plusSeconds(10));
    Instant t1 = T0.plusSeconds(20);
    Tarefa reaberta = concluida.reabrir(t1);

    assertThat(reaberta.status()).isEqualTo(StatusTarefa.ABERTA);
    assertThat(reaberta.atualizadaEm()).isEqualTo(t1);
    assertThat(reaberta.versao()).isEqualTo(2);
    assertThat(reaberta.aberta()).isTrue();
    assertThat(reaberta.reabrir(T0.plusSeconds(30))).isSameAs(reaberta);
  }

  @Test
  void concluirDuasVezesEIdempotenteENaoAvancaVersao() {
    Tarefa concluida =
        Tarefa.criar(UUID.randomUUID(), "Fechar ciclo", T0).concluir(T0.plusSeconds(10));

    Tarefa deNovo = concluida.concluir(T0.plusSeconds(99));

    assertThat(deNovo).isSameAs(concluida);
    assertThat(deNovo.versao()).isEqualTo(1);
    assertThat(deNovo.atualizadaEm()).isEqualTo(T0.plusSeconds(10));
  }
}
