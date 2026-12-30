package dev.jnta.orbe.tasks;

import java.util.Objects;
import java.util.UUID;

/** Projeção pública mínima de uma tarefa (id e título) para outros módulos. */
public record TarefaResumo(UUID id, String titulo) {

  public TarefaResumo {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(titulo, "titulo");
  }
}
