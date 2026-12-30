package dev.jnta.orbe.study;

import java.time.LocalDate;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Dados de entrada da API pública para criar um item de estudo (e sua tarefa compartilhada). */
public record NovoItemDeEstudo(
    String titulo,
    @Nullable Integer estimativaMinutos,
    @Nullable String referenciaUrl,
    @Nullable LocalDate proximaRevisao) {

  public NovoItemDeEstudo {
    Objects.requireNonNull(titulo, "titulo");
  }
}
