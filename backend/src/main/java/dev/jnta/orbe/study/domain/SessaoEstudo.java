package dev.jnta.orbe.study.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Metadados de revisão de uma sessão de estudo, ligados por {@code sessaoFocoId} à sessão de foco
 * de {@code tasks}. A duração e os horários continuam sendo calculados/exibidos a partir de {@code
 * tasks}; nada de intervalo é duplicado aqui.
 */
public record SessaoEstudo(
    UUID id,
    UUID itemId,
    UUID sessaoFocoId,
    DecisaoConclusao decisaoConclusao,
    @Nullable Dificuldade dificuldade,
    Instant criadaEm) {

  public SessaoEstudo {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(itemId, "itemId");
    Objects.requireNonNull(sessaoFocoId, "sessaoFocoId");
    Objects.requireNonNull(decisaoConclusao, "decisaoConclusao");
    Objects.requireNonNull(criadaEm, "criadaEm");
  }
}
