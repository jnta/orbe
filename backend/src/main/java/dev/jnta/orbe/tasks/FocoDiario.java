package dev.jnta.orbe.tasks;

import java.time.LocalDate;
import java.util.Objects;

/** Projeção pública de um dia local com tempo de foco trabalhado observado (> 0). */
public record FocoDiario(LocalDate dia, long duracaoMs) {

  public FocoDiario {
    Objects.requireNonNull(dia, "dia");
    if (duracaoMs <= 0) {
      throw new IllegalArgumentException("Um registro de foco diário deve ter duração positiva.");
    }
  }
}
