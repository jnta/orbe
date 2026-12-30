package dev.jnta.orbe.study;

import java.util.Objects;
import java.util.UUID;

/** Identidade pública do item de estudo criado e da tarefa compartilhada associada. */
public record ItemEstudoCriado(UUID id, UUID tarefaId, String titulo) {

  public ItemEstudoCriado {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(tarefaId, "tarefaId");
    Objects.requireNonNull(titulo, "titulo");
  }
}
