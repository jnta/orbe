package dev.jnta.orbe.study.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Regras puras da fila de estudos: ordenação, movimentação adjacente, agregação e revisão. */
public final class FilaDeEstudos {

  /** Uma sessão curta demais não é registrada; evita somar “0 min” como se fosse estudo. */
  public static final long DURACAO_MINIMA_REGISTRO_MS = 60_000L;

  private static final Comparator<ItemEstudo> ORDEM_NA_FILA =
      Comparator.comparingInt(ItemEstudo::posicao)
          .thenComparing(ItemEstudo::criadoEm)
          .thenComparing(ItemEstudo::id);

  private FilaDeEstudos() {}

  /** Itens ativos (não removidos), em ordem estável de fila. */
  public static List<ItemEstudo> ordenar(Collection<ItemEstudo> itens) {
    Objects.requireNonNull(itens, "itens");
    return itens.stream().filter(item -> !item.removido()).sorted(ORDEM_NA_FILA).toList();
  }

  public static Optional<ItemEstudo> primeiroAtivo(Collection<ItemEstudo> itens) {
    return ordenar(itens).stream().filter(item -> !item.concluido()).findFirst();
  }

  /**
   * Move o item uma posição para cima/baixo e normaliza as posições de 0 a n-1. Itens que não
   * mudaram de posição mantêm a versão; apenas os alterados recebem {@code atualizadoEm} e versão
   * incrementada.
   */
  public static List<ItemEstudo> mover(
      List<ItemEstudo> itensOrdenados, UUID itemId, DirecaoMovimento direcao, Instant agora) {
    Objects.requireNonNull(itensOrdenados, "itensOrdenados");
    Objects.requireNonNull(itemId, "itemId");
    Objects.requireNonNull(direcao, "direcao");
    Objects.requireNonNull(agora, "agora");
    if (itensOrdenados.stream().anyMatch(ItemEstudo::removido)) {
      throw new IllegalArgumentException("A lista de movimento deve conter apenas itens ativos.");
    }
    int indice = -1;
    for (int i = 0; i < itensOrdenados.size(); i++) {
      if (itensOrdenados.get(i).id().equals(itemId)) {
        indice = i;
        break;
      }
    }
    if (indice < 0) {
      throw ErroDeDominio.naoEncontrado("Item de estudo não encontrado.");
    }
    int destino = direcao == DirecaoMovimento.CIMA ? indice - 1 : indice + 1;
    if (destino < 0) {
      throw ErroDeDominio.conflito("O item já está no início da fila.");
    }
    if (destino >= itensOrdenados.size()) {
      throw ErroDeDominio.conflito("O item já está no fim da fila.");
    }
    List<ItemEstudo> reordenados = new ArrayList<>(itensOrdenados);
    ItemEstudo movido = reordenados.remove(indice);
    reordenados.add(destino, movido);
    List<ItemEstudo> resultado = new ArrayList<>(reordenados.size());
    for (int posicao = 0; posicao < reordenados.size(); posicao++) {
      ItemEstudo item = reordenados.get(posicao);
      resultado.add(item.posicao() == posicao ? item : item.moverPara(posicao, agora));
    }
    return List.copyOf(resultado);
  }

  public static ResumoDeEstudo resumir(Collection<SessaoRealizada> sessoes) {
    Objects.requireNonNull(sessoes, "sessoes");
    long totalMs = 0;
    for (SessaoRealizada sessao : sessoes) {
      totalMs = Math.addExact(totalMs, sessao.duracaoTrabalhadaMs());
    }
    return new ResumoDeEstudo(sessoes.size(), totalMs);
  }

  public static long totalDuracaoMs(Collection<SessaoRealizada> sessoes) {
    return resumir(sessoes).totalDuracaoMs();
  }

  public static boolean revisaoAtrasada(@Nullable LocalDate proximaRevisao, LocalDate hoje) {
    Objects.requireNonNull(hoje, "hoje");
    return proximaRevisao != null && proximaRevisao.isBefore(hoje);
  }

  public static void validarDuracaoParaEncerramento(long duracaoTrabalhadaMs) {
    if (duracaoTrabalhadaMs < DURACAO_MINIMA_REGISTRO_MS) {
      throw ErroDeDominio.validacao(
          "A sessão precisa de pelo menos 1 minuto estudado para ser registrada.");
    }
  }
}
