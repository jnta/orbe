package dev.jnta.orbe.tasks;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Projeção pública de uma sessão de foco de {@code tasks} para outros módulos. */
public record FocoResumo(
    UUID id,
    UUID tarefaId,
    String tarefaTitulo,
    String status,
    Instant iniciadaEm,
    @Nullable Instant encerradaEm,
    long duracaoTrabalhadaMs,
    long versao) {

  public FocoResumo {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(tarefaId, "tarefaId");
    Objects.requireNonNull(tarefaTitulo, "tarefaTitulo");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(iniciadaEm, "iniciadaEm");
    if (duracaoTrabalhadaMs < 0) {
      throw new IllegalArgumentException("A duração trabalhada não pode ser negativa.");
    }
  }

  public boolean encerrada() {
    return "encerrada".equals(status);
  }
}
