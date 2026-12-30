package dev.jnta.orbe.study.application;

import dev.jnta.orbe.study.domain.ItemEstudo;
import dev.jnta.orbe.study.domain.SessaoRealizada;
import dev.jnta.orbe.study.domain.StatusItemEstudo;
import java.util.List;
import java.util.Objects;

/** Item de estudo com status efetivo (considerando o foco aberto) e sessões realizadas. */
public record EstudoDetalhado(
    ItemEstudo item,
    StatusItemEstudo statusEfetivo,
    List<SessaoRealizada> sessoes,
    int totalSessoes,
    long totalDuracaoMs) {

  public EstudoDetalhado {
    Objects.requireNonNull(item, "item");
    Objects.requireNonNull(statusEfetivo, "statusEfetivo");
    sessoes = List.copyOf(Objects.requireNonNull(sessoes, "sessoes"));
    if (totalSessoes < 0 || totalDuracaoMs < 0) {
      throw new IllegalArgumentException("Totais de estudo não podem ser negativos.");
    }
  }
}
