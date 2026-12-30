package dev.jnta.orbe.study.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

class FilaDeEstudosTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");

  private static ItemEstudo item(String titulo, int posicao, Instant criadoEm) {
    return ItemEstudo.criar(
        UUID.randomUUID(), UUID.randomUUID(), titulo, null, null, null, posicao, criadoEm);
  }

  private static ItemEstudo item(String titulo, int posicao) {
    return item(titulo, posicao, T0.plusSeconds(posicao));
  }

  @Test
  void ordenarFiltraRemovidosEOrdenaPorPosicaoCriacaoEId() {
    ItemEstudo removido = item("Removido", 0).remover(T0.plusSeconds(1));
    ItemEstudo terceiro = item("Terceiro", 2, T0);
    ItemEstudo primeiro = item("Primeiro", 1, T0.plusSeconds(5));
    ItemEstudo segundo = item("Segundo", 1, T0.plusSeconds(2));

    List<ItemEstudo> ordenados =
        FilaDeEstudos.ordenar(List.of(terceiro, removido, primeiro, segundo));

    assertThat(ordenados).containsExactly(segundo, primeiro, terceiro);
  }

  @Test
  void primeiroAtivoIgnoraConcluidosERemovidos() {
    ItemEstudo removido = item("Removido", 0).remover(T0);
    ItemEstudo concluido = item("Concluído", 1).concluir(T0);
    ItemEstudo ativo = item("Ativo", 2);

    assertThat(FilaDeEstudos.primeiroAtivo(List.of(removido, concluido, ativo))).contains(ativo);
    assertThat(FilaDeEstudos.primeiroAtivo(List.of(removido, concluido))).isEmpty();
  }

  @Test
  void moverParaCimaEBaixoNormalizaPosicoesEPreservaVersaoDosIntocados() {
    ItemEstudo a = item("A", 0);
    ItemEstudo b = item("B", 1);
    ItemEstudo c = item("C", 2);
    List<ItemEstudo> fila = List.of(a, b, c);

    List<ItemEstudo> paraCima =
        FilaDeEstudos.mover(fila, b.id(), DirecaoMovimento.CIMA, T0.plusSeconds(10));
    assertThat(paraCima).extracting(ItemEstudo::titulo).containsExactly("B", "A", "C");
    assertThat(paraCima).extracting(ItemEstudo::posicao).containsExactly(0, 1, 2);
    assertThat(paraCima.get(0).versao()).isEqualTo(b.versao() + 1);
    assertThat(paraCima.get(1).versao()).isEqualTo(a.versao() + 1);
    assertThat(paraCima.get(2).versao()).isEqualTo(c.versao());

    List<ItemEstudo> paraBaixo =
        FilaDeEstudos.mover(paraCima, b.id(), DirecaoMovimento.BAIXO, T0.plusSeconds(20));
    assertThat(paraBaixo).extracting(ItemEstudo::titulo).containsExactly("A", "B", "C");
    assertThat(paraBaixo.get(0).versao()).isEqualTo(paraCima.get(1).versao() + 1);
    assertThat(paraBaixo.get(1).versao()).isEqualTo(paraCima.get(0).versao() + 1);
    assertThat(paraBaixo.get(2).versao()).isEqualTo(c.versao());
  }

  @Test
  void moverNosExtremosOuItemInexistenteGeraConflitoOuNaoEncontrado() {
    List<ItemEstudo> fila = List.of(item("A", 0), item("B", 1));

    assertThatThrownBy(() ->
            FilaDeEstudos.mover(fila, fila.get(0).id(), DirecaoMovimento.CIMA, T0.plusSeconds(1)))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
    assertThatThrownBy(() ->
            FilaDeEstudos.mover(fila, fila.get(1).id(), DirecaoMovimento.BAIXO, T0.plusSeconds(1)))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
    assertThatThrownBy(() ->
            FilaDeEstudos.mover(fila, UUID.randomUUID(), DirecaoMovimento.CIMA, T0.plusSeconds(1)))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.NAO_ENCONTRADO));
    assertThatThrownBy(() ->
            FilaDeEstudos.mover(
                List.of(fila.get(0).remover(T0)), fila.get(0).id(), DirecaoMovimento.CIMA, T0))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void resumirSomaDuasSessoesDeVinteMinutosComoQuarentaMinutos() {
    Instant inicio1 = T0;
    Instant inicio2 = T0.plusSeconds(3600);
    SessaoRealizada s1 =
        new SessaoRealizada(
            UUID.randomUUID(),
            inicio1,
            inicio1.plusSeconds(1200),
            20 * 60_000L,
            DecisaoConclusao.NAO_INFORMAR,
            null);
    SessaoRealizada s2 =
        new SessaoRealizada(
            UUID.randomUUID(),
            inicio2,
            inicio2.plusSeconds(1200),
            20 * 60_000L,
            DecisaoConclusao.CONTINUA,
            Dificuldade.TRANQUILA);

    ResumoDeEstudo resumo = FilaDeEstudos.resumir(List.of(s1, s2));

    assertThat(resumo.totalSessoes()).isEqualTo(2);
    assertThat(resumo.totalDuracaoMs()).isEqualTo(40 * 60_000L);
    assertThat(FilaDeEstudos.resumir(List.of()).totalDuracaoMs()).isZero();
    assertThat(FilaDeEstudos.totalDuracaoMs(List.of(s1))).isEqualTo(20 * 60_000L);
  }

  @Test
  void revisaoAtrasadaComparaComHojeEAceitaAusencia() {
    LocalDate hoje = LocalDate.parse("2026-12-30");

    assertThat(FilaDeEstudos.revisaoAtrasada(null, hoje)).isFalse();
    assertThat(FilaDeEstudos.revisaoAtrasada(hoje, hoje)).isFalse();
    assertThat(FilaDeEstudos.revisaoAtrasada(hoje.plusDays(1), hoje)).isFalse();
    assertThat(FilaDeEstudos.revisaoAtrasada(hoje.minusDays(1), hoje)).isTrue();
  }

  @Test
  void duracaoMinimaDeEncerramentoEhUmMinuto() {
    assertThat(FilaDeEstudos.DURACAO_MINIMA_REGISTRO_MS).isEqualTo(60_000L);
    FilaDeEstudos.validarDuracaoParaEncerramento(60_000L);
    assertThatThrownBy(() -> FilaDeEstudos.validarDuracaoParaEncerramento(59_999L))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
  }

  @Test
  void sessaoRealizadaEresumoRejeitamValoresInvalidos() {
    Instant fim = T0.plusSeconds(10);
    assertThatThrownBy(() ->
            new SessaoRealizada(UUID.randomUUID(), fim, T0, 0, DecisaoConclusao.NAO_INFORMAR, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() ->
            new SessaoRealizada(
                UUID.randomUUID(), T0, fim, -1, DecisaoConclusao.NAO_INFORMAR, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new ResumoDeEstudo(-1, 0))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new ResumoDeEstudo(0, -1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Provide
  Arbitrary<List<Integer>> duracoes() {
    return Arbitraries.integers().between(0, 3_600_000).list().ofMaxSize(25);
  }

  @Property
  void somaDasSessoesIndependeDaOrdemENuncaEhNegativa(@ForAll("duracoes") List<Integer> duracoes) {
    List<SessaoRealizada> sessoes = new ArrayList<>();
    Instant cursor = T0;
    for (int i = 0; i < duracoes.size(); i++) {
      long duracao = duracoes.get(i);
      sessoes.add(
          new SessaoRealizada(
              UUID.randomUUID(),
              cursor,
              cursor.plusMillis(duracao),
              duracao,
              DecisaoConclusao.NAO_INFORMAR,
              null));
      cursor = cursor.plusMillis(duracao + 1);
    }
    long esperado = duracoes.stream().mapToLong(Integer::longValue).sum();
    List<SessaoRealizada> invertidas = new ArrayList<>(sessoes);
    java.util.Collections.reverse(invertidas);

    assertThat(FilaDeEstudos.resumir(sessoes).totalSessoes()).isEqualTo(duracoes.size());
    assertThat(FilaDeEstudos.resumir(sessoes).totalDuracaoMs()).isEqualTo(esperado);
    assertThat(FilaDeEstudos.resumir(invertidas).totalDuracaoMs()).isEqualTo(esperado);
  }

  @Property
  void moverAdjacentePreservaItensEPosicoesContiguas(@ForAll("listaTamanho") int tamanho) {
    int quantidade = Math.max(1, Math.min(tamanho, 8));
    List<ItemEstudo> fila =
        IntStream.range(0, quantidade)
            .mapToObj(indice -> item("Item " + indice, indice, T0.plusSeconds(indice)))
            .toList();
    if (quantidade == 1) {
      assertThatThrownBy(() ->
              FilaDeEstudos.mover(
                  fila, fila.getFirst().id(), DirecaoMovimento.CIMA, T0.plusSeconds(100)))
          .isInstanceOf(ErroDeDominio.class);
      return;
    }
    ItemEstudo escolhido = fila.get(quantidade / 2);
    DirecaoMovimento direcao = quantidade % 2 == 0 ? DirecaoMovimento.CIMA : DirecaoMovimento.BAIXO;
    List<ItemEstudo> movida =
        FilaDeEstudos.mover(fila, escolhido.id(), direcao, T0.plusSeconds(100));

    assertThat(movida)
        .extracting(ItemEstudo::id)
        .containsExactlyInAnyOrderElementsOf(fila.stream().map(ItemEstudo::id).toList());
    for (int indice = 0; indice < movida.size(); indice++) {
      assertThat(movida.get(indice).posicao()).isEqualTo(indice);
    }
  }

  @Provide
  Arbitrary<Integer> listaTamanho() {
    return Arbitraries.integers().between(1, 8);
  }
}
