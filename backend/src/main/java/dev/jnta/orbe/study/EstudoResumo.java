package dev.jnta.orbe.study;

import java.util.Objects;
import java.util.UUID;

/** Projeção pública mínima de um item de estudo para outros módulos (ex.: {@code capture}). */
public record EstudoResumo(UUID id, String titulo) {

  public EstudoResumo {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(titulo, "titulo");
  }
}
