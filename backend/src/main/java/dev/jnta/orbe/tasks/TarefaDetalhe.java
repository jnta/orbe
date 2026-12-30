package dev.jnta.orbe.tasks;

import java.util.Objects;
import java.util.UUID;

/** Projeção pública do estado atual de uma tarefa para outros módulos. */
public record TarefaDetalhe(UUID id, String titulo, String status) {

  public TarefaDetalhe {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(titulo, "titulo");
    Objects.requireNonNull(status, "status");
  }

  public boolean concluida() {
    return "concluida".equals(status);
  }
}
