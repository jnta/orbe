package dev.jnta.orbe.tasks;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Projeção pública da próxima tarefa aberta (tarefa aberta mais antiga por criação). */
public record TarefaAbertaResumo(UUID id, String titulo, Instant criadaEm) {

  public TarefaAbertaResumo {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(titulo, "titulo");
    Objects.requireNonNull(criadaEm, "criadaEm");
  }
}
