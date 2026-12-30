package dev.jnta.orbe.study.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Visão pura de uma sessão de estudo realizada (tempo vindo do servidor de foco/tasks). */
public record SessaoRealizada(
    UUID sessaoFocoId,
    Instant iniciadaEm,
    Instant encerradaEm,
    long duracaoTrabalhadaMs,
    DecisaoConclusao decisaoConclusao,
    @Nullable Dificuldade dificuldade) {

  public SessaoRealizada {
    Objects.requireNonNull(sessaoFocoId, "sessaoFocoId");
    Objects.requireNonNull(iniciadaEm, "iniciadaEm");
    Objects.requireNonNull(encerradaEm, "encerradaEm");
    Objects.requireNonNull(decisaoConclusao, "decisaoConclusao");
    if (encerradaEm.isBefore(iniciadaEm)) {
      throw new IllegalArgumentException("O encerramento não pode ser anterior ao início.");
    }
    if (duracaoTrabalhadaMs < 0) {
      throw new IllegalArgumentException("A duração trabalhada não pode ser negativa.");
    }
  }
}
