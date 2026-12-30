package dev.jnta.orbe.today.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Tempo de foco trabalhado observado em um dia local. */
public record RegistroFocoDiario(LocalDate dia, long duracaoMs) {

  public RegistroFocoDiario {
    Objects.requireNonNull(dia, "dia");
    if (duracaoMs < 0) {
      throw new IllegalArgumentException("A duração de foco diária não pode ser negativa.");
    }
  }
}
